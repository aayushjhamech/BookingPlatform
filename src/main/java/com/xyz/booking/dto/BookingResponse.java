package com.xyz.booking.dto;

import lombok.Builder;
import lombok.Data;
import lombok.Getter;

import java.util.List;

@Data
@Builder
public class BookingResponse {

    private Long bookingId;
    private Long userId;
    private Long showId;
    private List<String> seats;
    private Double totalAmount;
    private Double finalAmount;
    private String message;

    public BookingResponse(Long bookingId, Long userId, Long showId, List<String> seats,
                           Double totalAmount, Double finalAmount, String message) {
        this.bookingId = bookingId;
        this.userId = userId;
        this.showId = showId;
        this.seats = seats;
        this.totalAmount = totalAmount;
        this.finalAmount = finalAmount;
        this.message = message;
    }

}