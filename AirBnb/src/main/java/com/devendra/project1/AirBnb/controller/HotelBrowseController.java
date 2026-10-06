package com.devendra.project1.AirBnb.controller;

import com.devendra.project1.AirBnb.dto.HotelDto;
import com.devendra.project1.AirBnb.dto.HotelInfoDto;
import com.devendra.project1.AirBnb.dto.HotelPriceDto;
import com.devendra.project1.AirBnb.dto.HotelSearchRequest;
import com.devendra.project1.AirBnb.service.HotelService;
import com.devendra.project1.AirBnb.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/hotels")
@RequiredArgsConstructor
public class HotelBrowseController {

    private final InventoryService inventoryService;
    private final HotelService hotelService;

    @GetMapping("/search")
    public ResponseEntity<Page<HotelPriceDto>> searchHotels(@RequestBody HotelSearchRequest hotelSearchRequest){

        var page = inventoryService.searchHotels(hotelSearchRequest);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/{hotelId}/info")
    public ResponseEntity<HotelInfoDto> getHotelInfo(@PathVariable Long hotelId){
        return ResponseEntity.ok(hotelService.getHotelInfoById(hotelId));
    }
}
