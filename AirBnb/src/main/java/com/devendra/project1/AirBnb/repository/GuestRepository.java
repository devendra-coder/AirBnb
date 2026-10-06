package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuestRepository extends JpaRepository<Guest, Long> {
}