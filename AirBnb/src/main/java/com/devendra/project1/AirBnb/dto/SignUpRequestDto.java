package com.devendra.project1.AirBnb.dto;

import lombok.Data;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;

@Data
public class SignUpRequestDto {
    private String email;
    private String password;
    private String name;
}
