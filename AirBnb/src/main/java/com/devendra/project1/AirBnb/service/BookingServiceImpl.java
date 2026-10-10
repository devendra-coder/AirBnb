package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.dto.BookingDto;
import com.devendra.project1.AirBnb.dto.BookingRequest;
import com.devendra.project1.AirBnb.dto.GuestDto;
import com.devendra.project1.AirBnb.dto.HotelReportDto;
import com.devendra.project1.AirBnb.entity.*;
import com.devendra.project1.AirBnb.entity.enums.BookingStatus;
import com.devendra.project1.AirBnb.exception.ResourceNotFoundException;
import com.devendra.project1.AirBnb.exception.UnAuthorisedException;
import com.devendra.project1.AirBnb.repository.*;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.Refund;
import com.stripe.model.checkout.Session;
import com.stripe.param.RefundCreateParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.boot.model.internal.GeneratorStrategies;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.expression.AccessException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import org.springframework.security.access.AccessDeniedException;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.devendra.project1.AirBnb.util.AppUtils.getCurrentUser;

@Service
@Slf4j
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService{
    private final GuestRepository guestRepository;
    private final ModelMapper modelMapper;
    private final InventoryRepository inventoryRepository;

    private final BookingRepository bookingRepository;
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final CheckOutService checkOutService;
    private final ObjectMapper objectMapper;

    @Value("${frontend.url}")
    private String frontendUrl;

    @Override
    @Transactional
    public BookingDto initialiseBooking(BookingRequest bookingRequest) {

        LocalDate checkIn = bookingRequest.getCheckInDate();
        LocalDate checkOut = bookingRequest.getCheckOutDate();
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }

        log.info("Initializing booking for hotel: {}, room: {}, date {}-{}", bookingRequest.getHotelId(),
                bookingRequest.getRoomId(), bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());

        Hotel hotel = hotelRepository.findById(bookingRequest.getHotelId()).orElseThrow(() ->
                new ResourceNotFoundException("Hotel not found with id: "+ bookingRequest.getHotelId()));

        Room room = roomRepository.findById(bookingRequest.getRoomId()).orElseThrow(() ->
                new ResourceNotFoundException("Room not found with id: "+ bookingRequest.getRoomId()));

        List<Inventory> inventoryList = inventoryRepository.findAndLockAvailableInventory(room.getId(),
                bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate(), bookingRequest.getRoomsCount());

        long nights = ChronoUnit.DAYS.between(bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());
        if(inventoryList.size() != nights){
            throw new IllegalStateException("Room is not available");
        }

        // Reserve the rooms
        for(Inventory inventory: inventoryList){
            inventory.setReservedCount(inventory.getReservedCount() + bookingRequest.getRoomsCount());
        }

        inventoryRepository.saveAll(inventoryList);

        BigDecimal totalAmount = inventoryList.stream()
                .map(Inventory::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .multiply(BigDecimal.valueOf(bookingRequest.getRoomsCount()));

        Booking booking = Booking.builder()
                .bookingStatus(BookingStatus.RESERVED)
                .hotel(hotel)
                .room(room)
                .checkInDate(bookingRequest.getCheckInDate())
                .checkOutDate(bookingRequest.getCheckOutDate())
                .user(getCurrentUser())
                .roomsCount((bookingRequest.getRoomsCount()))
                .amount(totalAmount)
                .build();

        booking = bookingRepository.save(booking);
        return modelMapper.map(booking, BookingDto.class);
    }

    @Override
    @Transactional
    public BookingDto addGuests(Long bookingId, List<GuestDto> guestDtoList) {
        log.info("Adding guest for booking with id: {}", bookingId);

       Booking booking = bookingRepository.findById(bookingId).orElseThrow(() ->
                new ResourceNotFoundException("Booking not found with id: "+ bookingId));
       User user = getCurrentUser();

       if(!user.getId().equals(booking.getUser().getId())) {
           throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
       }

       if(hasBookingExpired(booking))
           throw new IllegalStateException("Booking has already expired");

       if(booking.getBookingStatus() != BookingStatus.RESERVED)
           throw new IllegalStateException("Booking is not under reserved state therefore cannot add guests");

       for(GuestDto guestDto: guestDtoList){
           Guest guest = modelMapper.map(guestDto, Guest.class);
           guest.setUser(getCurrentUser());
           guest = guestRepository.save(guest);
           booking.getGuest().add(guest);
       }

       booking.setBookingStatus(BookingStatus.GUESTS_ADDED);
       booking = bookingRepository.save(booking);
       return modelMapper.map(booking, BookingDto.class);
    }

    @Override
    @Transactional
    public String initiatePayments(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow(
                () -> new ResourceNotFoundException("Booking not found with id: "+ bookingId)
        );

        User user = getCurrentUser();

        if(!user.getId().equals(booking.getUser().getId())) {
            throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
        }
        if(hasBookingExpired(booking))
            throw new IllegalStateException("Booking has already expired");

        String sessionUrl = checkOutService.getCheckOutSession(booking, frontendUrl+"/payments/success", frontendUrl+"/payments/failure");
        booking.setBookingStatus(BookingStatus.PAYMENT_PENDING);
        bookingRepository.save(booking);

        return sessionUrl;
    }

    @Override
    @Transactional
    public void capturePayment(Event event) {
        log.info("Received Stripe event: {}", event.getType());

        if ("checkout.session.completed".equals(event.getType())) {

            try {

                String rawJson = event.getDataObjectDeserializer().getRawJson();

                JsonNode jsonNode = objectMapper.readTree(rawJson);

                String sessionId = jsonNode.get("id").asText();

                log.info("Stripe session ID: {}", sessionId);

                Booking booking =
                        bookingRepository.findByPaymentSessionId(sessionId)
                                .orElseThrow(() ->
                                        new ResourceNotFoundException(
                                                "Booking not found for session ID: " + sessionId
                                        ));

                log.info("Found booking ID: {}", booking.getId());
                log.info("Current booking status: {}", booking.getBookingStatus());

                if (booking.getBookingStatus() == BookingStatus.CONFIRMED) {
                    log.info("Booking {} already confirmed, ignoring duplicate webhook", booking.getId());
                    return;
                }

                booking.setBookingStatus(BookingStatus.CONFIRMED);
                bookingRepository.save(booking);

                log.info("Booking {} marked as CONFIRMED", booking.getId());


                // STEP 1
                log.info("Starting findAndLockReservedInventory...");

                inventoryRepository.findAndLockReservedInventory(
                        booking.getRoom().getId(),
                        booking.getCheckInDate(),
                        booking.getCheckOutDate(),
                        booking.getRoomsCount()
                );

                log.info("Reserved inventory locked for booking {}", booking.getId());


                // STEP 2
                log.info("Starting confirmedBooking...");

                int updatedRows = inventoryRepository.confirmedBooking(
                        booking.getRoom().getId(),
                        booking.getCheckInDate(),
                        booking.getCheckOutDate(),
                        booking.getRoomsCount()
                );
                log.info("Inventory rows updated: {}", updatedRows);

                log.info("Inventory confirmed for booking {}", booking.getId());

                log.info("Successfully confirmed the booking for Booking ID: {}",
                        booking.getId());

            } catch (Exception e) {

                log.error("ERROR WHILE PROCESSING PAYMENT WEBHOOK", e);

                throw e;
            }

        } else {
            log.warn("Unhandled event type: {}", event.getType());
        }
    }

    @Transactional
    @Override
    public void cancelBookings(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow(
                () -> new ResourceNotFoundException("Booking not found with id: "+ bookingId)
        );

        User user = getCurrentUser();

        if(!user.getId().equals(booking.getUser().getId())) {
            throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
        }
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED){
            throw new IllegalStateException("Only Confirmed bookings can be cancelled");
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        inventoryRepository.findAndLockBookedInventory(
                booking.getRoom().getId(),
                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getRoomsCount());

        int updatedRows = inventoryRepository.cancelBooking(
                booking.getRoom().getId(),
                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getRoomsCount());

        long expectedNights = ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate());
        if (updatedRows != expectedNights) {
            throw new IllegalStateException("Inventory release mismatch for booking " + booking.getId());
        }
        //handle refund
        try {
            Session session = Session.retrieve(booking.getPaymentSessionId());
            RefundCreateParams refundParams = RefundCreateParams.builder()
                    .setPaymentIntent(session.getPaymentIntent())
                    .build();

            Refund.create(refundParams);
        }
        catch (StripeException e){
            throw new RuntimeException(e);
        }
    }

    @Override
    public String getBookingStatus(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow(
                () -> new ResourceNotFoundException("Booking not found with id: "+ bookingId)
        );

        User user = getCurrentUser();

        if(!user.getId().equals(booking.getUser().getId())) {
            throw new UnAuthorisedException("Booking does not belong to this user with id: "+user.getId());
        }

        return booking.getBookingStatus().name();
    }

    @Override
    public List<BookingDto> getAllBookingsByHotelId(Long hotelId) {
        Hotel hotel = hotelRepository.findById(hotelId).orElseThrow(() -> new ResourceNotFoundException("Hotel not fount with ID: "+hotelId));
        User user = getCurrentUser();

        log.info("Getting all bookings for the hotel with ID: {}",hotelId);

        if (!user.equals(hotel.getOwner()))
            throw new AccessDeniedException("You are not the owner of the hotel with ID: "+hotelId);

        List<Booking> bookings = bookingRepository.findByHotel(hotel);

        return bookings.stream()
                .map((element) -> modelMapper.map(element, BookingDto.class))
                .collect(Collectors.toList());
    }

    @Override
    public HotelReportDto gethotelReport(Long hotelId, LocalDate startDate, LocalDate endDate) {
        Hotel hotel = hotelRepository.findById(hotelId).orElseThrow(() -> new ResourceNotFoundException("Hotel not fount with ID: "+hotelId));
        User user = getCurrentUser();

        log.info("Generating report for the hotel with ID: {}",hotelId);

        if (!user.equals(hotel.getOwner()))
            throw new AccessDeniedException("You are not the owner of the hotel with ID: "+hotelId);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        List<Booking> bookings = bookingRepository.findByHotelAndCreatedAtBetween(hotel, startDateTime, endDateTime);

        Long totalConfirmedBookings = bookings.stream()
                .filter(booking -> booking.getBookingStatus() == BookingStatus.CONFIRMED)
                .count();

        BigDecimal totalRevenueOfConfirmedBookings = bookings.stream()
                .filter(booking -> booking.getBookingStatus() == BookingStatus.CONFIRMED)
                .map(Booking::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal avgRevenue = totalConfirmedBookings == 0 ? BigDecimal.ZERO :
                totalRevenueOfConfirmedBookings.divide(BigDecimal.valueOf(totalConfirmedBookings), RoundingMode.HALF_UP);

        return new HotelReportDto(totalConfirmedBookings, totalRevenueOfConfirmedBookings, avgRevenue);
    }

    @Override
    public List<BookingDto> getMyBookings() {

        User user = getCurrentUser();

        return bookingRepository.findByUser(user)
                .stream()
                .map((element) -> modelMapper.map(element, BookingDto.class))
                .collect(Collectors.toList());
    }

    public boolean hasBookingExpired(Booking booking){
        return booking.getCreatedAt().plusMinutes(10).isBefore(LocalDateTime.now());
    }


}
