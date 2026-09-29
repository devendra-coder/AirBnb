package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HotelRepository extends JpaRepository<Hotel, Long> {
}
