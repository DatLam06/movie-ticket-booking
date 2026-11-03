package com.example.movieticketbooking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//TV5 - Tuần 02

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionUser {
    private Integer id;
    private String fullName;
    private String email;
    private String roleName;
}