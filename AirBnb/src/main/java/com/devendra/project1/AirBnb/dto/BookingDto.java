package com.devendra.project1.AirBnb.dto;

import com.devendra.project1.AirBnb.entity.Guest;
import com.devendra.project1.AirBnb.entity.Hotel;
import com.devendra.project1.AirBnb.entity.Room;
import com.devendra.project1.AirBnb.entity.User;
import com.devendra.project1.AirBnb.entity.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Data
public class BookingDto {
    private Long id;

    //private Hotel hotel;

    //private Room room;

    //private User user;

    private Integer roomsCount;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private BookingStatus bookingStatus;

    private Set<GuestDto> guest;

    private BigDecimal amount;
}
