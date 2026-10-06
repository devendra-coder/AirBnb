package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.dto.HotelDto;
import com.devendra.project1.AirBnb.dto.HotelPriceDto;
import com.devendra.project1.AirBnb.dto.HotelSearchRequest;
import com.devendra.project1.AirBnb.entity.Room;
import org.springframework.data.domain.Page;

public interface InventoryService {

    void initializeRoomForAYear(Room room);

    void deleteAllInventories(Room room);

    Page<HotelPriceDto> searchHotels(HotelSearchRequest hotelSearchRequest);
}
