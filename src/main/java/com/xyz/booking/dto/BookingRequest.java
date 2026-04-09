package com.xyz.booking.dto;

import lombok.Builder;
import lombok.Data;
import lombok.NonNull;

import java.util.List;

@Data
@Builder
public class BookingRequest {

    @NonNull
    private Long userId;
    @NonNull
    private Long showId;
    @NonNull
    private List<Long> seatIds;
}