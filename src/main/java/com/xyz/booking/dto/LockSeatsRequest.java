package com.xyz.booking.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class LockSeatsRequest {

    @NotNull(message = "showId is required")
    private Long showId;

    @NotEmpty(message = "seatIds must not be empty")
    private List<Long> seatIds;
}