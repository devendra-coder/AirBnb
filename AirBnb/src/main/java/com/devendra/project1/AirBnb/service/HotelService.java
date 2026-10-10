package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.dto.HotelDto;
import com.devendra.project1.AirBnb.dto.HotelInfoDto;
import com.devendra.project1.AirBnb.entity.Hotel;
import lombok.Data;

import java.util.List;

public interface HotelService {

    HotelDto createNewHotel(HotelDto hotelDto);

    HotelDto getHotelById(Long id);

    HotelDto updateHotelById(Long id, HotelDto hotelDto);

    void deleteHotelById(Long id);

    void activateHotel(Long hotelId);

    HotelInfoDto getHotelInfoById(Long hotelId);

    List<HotelDto> getAllHotels();
}
