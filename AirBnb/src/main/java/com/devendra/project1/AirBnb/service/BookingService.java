package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.dto.BookingDto;
import com.devendra.project1.AirBnb.dto.BookingRequest;
import com.devendra.project1.AirBnb.dto.GuestDto;
import com.devendra.project1.AirBnb.dto.HotelReportDto;
import com.stripe.model.Event;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface BookingService {

    BookingDto initialiseBooking(BookingRequest bookingRequest);

    BookingDto addGuests(Long bookingId, List<GuestDto> guestDtoList);

    String initiatePayments(Long bookingId);

    void capturePayment(Event event);

    void cancelBookings(Long bookingId);

    String  getBookingStatus(Long bookingId);

    List<BookingDto> getAllBookingsByHotelId(Long hotelId);

    HotelReportDto gethotelReport(Long hotelId, LocalDate startDate, LocalDate endDate);

    List<BookingDto> getMyBookings();
}
