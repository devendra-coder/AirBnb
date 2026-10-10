package com.devendra.project1.AirBnb.service;

import com.devendra.project1.AirBnb.dto.ProfileUpdateRequestDto;
import com.devendra.project1.AirBnb.dto.UserDto;
import com.devendra.project1.AirBnb.entity.User;

public interface UserService {

    User getUserById(Long id);

    void updateProfile(ProfileUpdateRequestDto profileUpdateRequestDto);

    UserDto getMyProfile();
}
