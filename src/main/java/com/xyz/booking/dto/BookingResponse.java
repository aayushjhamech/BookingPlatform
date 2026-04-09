package com.xyz.booking.dto;

import com.xyz.booking.entity.BookingStatus;
import com.xyz.booking.entity.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class BookingResponse {
    private Long bookingId;
    private String bookingReference;
    private BookingStatus bookingStatus;
    private PaymentStatus paymentStatus;
    private String paymentReference;
    private BigDecimal totalAmount;
    private BigDecimal discountedAmount;
    private List<String> seatNumbers;
}