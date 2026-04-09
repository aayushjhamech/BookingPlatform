package com.xyz.booking.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UpsertShowRequest {
    private String movieName;
    private String city;
    private LocalDateTime showTime;

}