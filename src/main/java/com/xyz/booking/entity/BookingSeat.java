package com.xyz.booking.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "booking_seats")
@Data
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long seatId;

    private String seatNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;
}