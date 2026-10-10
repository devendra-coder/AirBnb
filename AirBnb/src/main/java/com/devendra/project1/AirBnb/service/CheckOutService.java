package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.entity.Booking;

public interface CheckOutService {

    String getCheckOutSession(Booking booking, String successUrl, String failureUrl);
}
