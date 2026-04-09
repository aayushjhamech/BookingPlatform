package com.xyz.booking.repository;

import com.xyz.booking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByPaymentIdempotencyKey(String paymentIdempotencyKey);

    Optional<Booking> findByPaymentReference(String paymentReference);

    Optional<Booking> findByBookingReference(String bookingReference);

    boolean existsByPaymentReference(String paymentReference);
}