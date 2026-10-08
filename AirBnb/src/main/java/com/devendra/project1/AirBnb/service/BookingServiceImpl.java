package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.dto.BookingDto;
import com.devendra.project1.AirBnb.dto.BookingRequest;
import com.devendra.project1.AirBnb.dto.GuestDto;
import com.devendra.project1.AirBnb.entity.*;
import com.devendra.project1.AirBnb.entity.enums.BookingStatus;
import com.devendra.project1.AirBnb.exception.ResourceNotFoundException;
import com.devendra.project1.AirBnb.exception.UnAuthorisedException;
import com.devendra.project1.AirBnb.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.boot.model.internal.GeneratorStrategies;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.print.Book;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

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

    @Override
    @Transactional
    public BookingDto initialiseBooking(BookingRequest bookingRequest) {

        log.info("Initializing booking for hotel: {}, room: {}, date {}-{}", bookingRequest.getHotelId(),
                bookingRequest.getRoomId(), bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());

        Hotel hotel = hotelRepository.findById(bookingRequest.getHotelId()).orElseThrow(() ->
                new ResourceNotFoundException("Hotel not found with id: "+ bookingRequest.getHotelId()));

        Room room = roomRepository.findById(bookingRequest.getRoomId()).orElseThrow(() ->
                new ResourceNotFoundException("Room not found with id: "+ bookingRequest.getRoomId()));

        List<Inventory> inventoryList = inventoryRepository.findAndLockAvailableInventory(room.getId(),
                bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate(), bookingRequest.getRoomsCount());

        long daysCount = ChronoUnit.DAYS.between(bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate())+1;
        if(inventoryList.size() != daysCount){
            throw new IllegalStateException("Room is not available");
        }

        // Reserve the rooms
        for(Inventory inventory: inventoryList){
            inventory.setReservedCount(inventory.getReservedCount() + bookingRequest.getRoomsCount());
        }

        inventoryRepository.saveAll(inventoryList);

        // create the booking

        // TODO: calculate dynamic amount

        Booking booking = Booking.builder()
                .bookingStatus(BookingStatus.RESERVED)
                .hotel(hotel)
                .room(room)
                .checkInDate(bookingRequest.getCheckInDate())
                .checkOutDate(bookingRequest.getCheckOutDate())
                .user(getCurrentUser())
                .roomsCount((bookingRequest.getRoomsCount()))
                .amount(BigDecimal.TEN)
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

       if(user.equals(booking.getUser())){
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

    public boolean hasBookingExpired(Booking booking){
        return booking.getCreatedAt().plusMinutes(10).isBefore(LocalDateTime.now());
    }

    public User getCurrentUser(){
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
