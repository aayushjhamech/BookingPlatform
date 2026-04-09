package com.xyz.booking.controller;

import com.xyz.booking.dto.BookingResponse;
import com.xyz.booking.dto.ConfirmPaymentRequest;
import com.xyz.booking.dto.LockSeatsRequest;
import com.xyz.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/lock")
    public ResponseEntity<BookingResponse> lockSeats(@Valid @RequestBody LockSeatsRequest request) {
        return ResponseEntity.ok(bookingService.lockSeats(request));
    }

    @PostMapping("/{bookingId}/confirm-payment")
    public ResponseEntity<BookingResponse> confirmPayment(
            @PathVariable Long bookingId,
            @Valid @RequestBody ConfirmPaymentRequest request
    ) {
        return ResponseEntity.ok(bookingService.confirmPayment(bookingId, request));
    }

    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long bookingId) {
        return ResponseEntity.ok(bookingService.cancelBooking(bookingId));
    }
}