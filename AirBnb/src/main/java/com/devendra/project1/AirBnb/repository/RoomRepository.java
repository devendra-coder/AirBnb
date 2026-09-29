package com.devendra.project1.AirBnb.repository;

import com.devendra.project1.AirBnb.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
}
