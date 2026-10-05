package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.entity.Room;

public interface InventoryService {

    void initializeRoomForAYear(Room room);

    void deleteAllInventories(Room room);
}
