package com.xyz.booking.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class LockSeatsRequest {
    private Long userId;
    private Long showId;
    private List<Long> seatIds;

}