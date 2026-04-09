package com.xyz.booking.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ApiErrorResponse {
    private String code;
    private String message;
    private LocalDateTime timestamp;
    private List<String> details;
}