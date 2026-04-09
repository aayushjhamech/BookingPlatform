package com.xyz.booking.service;

import com.xyz.booking.dto.BookingRequest;
import com.xyz.booking.dto.BookingResponse;
import com.xyz.booking.dto.ConfirmPaymentRequest;
import com.xyz.booking.dto.LockSeatsRequest;
import com.xyz.booking.entity.*;
import com.xyz.booking.exception.InvalidBookingException;
import com.xyz.booking.exception.SeatUnavailableException;
import com.xyz.booking.repository.BookingRepository;
import com.xyz.booking.repository.SeatRepository;
import com.xyz.booking.repository.ShowRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {

    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final DiscountStrategyFactory discountStrategyFactory;
    private static final int LOCK_MINUTES = 15;

    public BookingService(ShowRepository showRepository,
                          SeatRepository seatRepository,
                          BookingRepository bookingRepository,
                          DiscountStrategyFactory discountStrategyFactory) {
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.bookingRepository = bookingRepository;
        this.discountStrategyFactory = discountStrategyFactory;
    }

    @Transactional
    public Booking lockSeats(LockSeatsRequest request) {
        if (request.getSeatIds() == null || request.getSeatIds().isEmpty()) {
            throw new InvalidBookingException("At least one seat must be selected");
        }

        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found for id: " + request.getShowId()));

        List<Seat> seats = seatRepository.findSeatsForUpdate(request.getShowId(), request.getSeatIds());
        if (seats.size() != request.getSeatIds().size()) {
            throw new InvalidBookingException("Some seats are invalid for this show");
        }

        LocalDateTime now = LocalDateTime.now();
        for (Seat seat : seats) {
            boolean lockedExpired = seat.getStatus() == SeatStatus.LOCKED
                    && seat.getLockedUntil() != null
                    && seat.getLockedUntil().isBefore(now);

            if (lockedExpired) {
                seat.setStatus(SeatStatus.AVAILABLE);
                seat.setLockedUntil(null);
            }

            if (seat.getStatus() != SeatStatus.AVAILABLE) {
                throw new SeatUnavailableException("Seat already booked or unavailable: " + seat.getSeatNumber());
            }
        }

        double totalAmount = seats.stream().mapToDouble(Seat::getPrice).sum();
        double finalAmount = discountStrategyFactory.applyDiscounts(totalAmount, seats.size(), show);

        Booking booking = new Booking();
        booking.setUserId(request.getUserId());
        booking.setShowId(request.getShowId());
        booking.setTotalAmount(totalAmount);
        booking.setDiscountedAmount(finalAmount);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setCreatedAt(now);

        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.LOCKED);
            seat.setLockedUntil(now.plusMinutes(LOCK_MINUTES));

            BookingSeat bookingSeat = new BookingSeat();
            bookingSeat.setSeatId(seat.getId());
            bookingSeat.setSeatNumber(seat.getSeatNumber());
            booking.addBookingSeat(bookingSeat);
        }

        seatRepository.saveAll(seats);
        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking confirmPayment(Long bookingId, ConfirmPaymentRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found for id: " + bookingId));

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidBookingException("Booking is not in pending payment state");
        }

        List<Long> seatIds = booking.getBookingSeats().stream().map(BookingSeat::getSeatId).toList();
        List<Seat> seats = seatRepository.findSeatsForUpdate(booking.getShowId(), seatIds);

        if (!request.isPaymentSuccess()) {
            for (Seat seat : seats) {
                seat.setStatus(SeatStatus.AVAILABLE);
                seat.setLockedUntil(null);
            }
            seatRepository.saveAll(seats);
            booking.setStatus(BookingStatus.FAILED);
            booking.setPaymentReference(request.getPaymentReference());
            return bookingRepository.save(booking);
        }

        for (Seat seat : seats) {
            if (seat.getStatus() != SeatStatus.LOCKED) {
                throw new SeatUnavailableException("Seat is not locked correctly: " + seat.getSeatNumber());
            }
            seat.setStatus(SeatStatus.BOOKED);
            seat.setLockedUntil(null);
        }

        seatRepository.saveAll(seats);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentReference(request.getPaymentReference());
        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found for id: " + bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return booking;
        }

        List<Long> seatIds = booking.getBookingSeats().stream().map(BookingSeat::getSeatId).toList();
        List<Seat> seats = seatRepository.findSeatsForUpdate(booking.getShowId(), seatIds);

        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setLockedUntil(null);
        }

        seatRepository.saveAll(seats);
        booking.setStatus(BookingStatus.CANCELLED);
        return bookingRepository.save(booking);
    }
}