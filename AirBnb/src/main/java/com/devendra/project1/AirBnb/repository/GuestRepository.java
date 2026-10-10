package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Guest;
import com.devendra.project1.AirBnb.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GuestRepository extends JpaRepository<Guest, Long> {
    List<Guest> findByUser(User user);
}