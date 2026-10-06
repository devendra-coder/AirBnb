package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
}
