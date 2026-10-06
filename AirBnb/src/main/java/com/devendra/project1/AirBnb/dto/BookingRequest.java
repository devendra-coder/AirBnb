package com.devendra.project1.AirBnb.dto;

import lombok.Data;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;

@Data
public class BookingRequest {
    private Long hotelId;
    private Long roomId;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private Integer roomsCount;
}
