package com.xyz.booking.dto;

import lombok.Data;

import java.util.List;

@Data
public class UpdateSeatInventoryRequest {
    private List<SeatInventoryItem> seats;

    @Data
    public static class SeatInventoryItem {
        private Long seatId;
        private Double price;
    }
}