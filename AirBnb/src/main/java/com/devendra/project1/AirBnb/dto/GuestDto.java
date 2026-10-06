package com.devendra.project1.AirBnb.dto;

import com.devendra.project1.AirBnb.entity.User;
import com.devendra.project1.AirBnb.entity.enums.Gender;
import jakarta.persistence.*;
import lombok.Data;

@Data
public class GuestDto {

    private Long id;

    private User user;

    private String name;

    private Gender gender;

    private Integer age;
}
