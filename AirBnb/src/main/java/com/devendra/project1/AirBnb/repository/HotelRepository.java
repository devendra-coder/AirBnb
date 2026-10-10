package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Hotel;
import com.devendra.project1.AirBnb.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HotelRepository extends JpaRepository<Hotel, Long> {
    List<Hotel> findByOwner(User user);
}
