package com.xyz.booking.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ConfirmPaymentRequest {
    private String paymentReference;
    private boolean paymentSuccess;
}