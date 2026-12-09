package com.trading.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponse {

    private String userId;
    private String email;
    private String password;
    private String firstName;
    private String lastName;
    private BigDecimal walletBalance;
    private LocalDateTime createdAt;

    private String accessToken;
    private String refreshToken;
    private String tokenType = "Bearer";

}
