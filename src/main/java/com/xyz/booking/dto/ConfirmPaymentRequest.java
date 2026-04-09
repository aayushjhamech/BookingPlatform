package com.xyz.booking.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ConfirmPaymentRequest {

    private boolean paymentSuccess;

    @NotBlank(message = "paymentReference is required")
    private String paymentReference;

    @NotBlank(message = "idempotencyKey is required")
    private String idempotencyKey;
}