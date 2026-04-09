package com.xyz.booking.security;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthenticatedUser {
    private Long userId;
    private String username;
    private String role;
}