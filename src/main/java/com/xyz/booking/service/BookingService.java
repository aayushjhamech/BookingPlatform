package com.xyz.booking.service;

import com.xyz.booking.dto.BookingResponse;
import com.xyz.booking.dto.ConfirmPaymentRequest;
import com.xyz.booking.dto.LockSeatsRequest;
import com.xyz.booking.entity.*;
import com.xyz.booking.exception.InvalidBookingException;
import com.xyz.booking.exception.SeatUnavailableException;
import com.xyz.booking.repository.BookingRepository;
import com.xyz.booking.repository.SeatRepository;
import com.xyz.booking.repository.ShowRepository;
import com.xyz.booking.security.SecurityUtils;
import com.xyz.booking.util.BookingReferenceGenerator;
import jakarta.transaction.Transactional;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {

    private static final int LOCK_MINUTES = 15;

    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final DiscountStrategyFactory discountStrategyFactory;
    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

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
    public BookingResponse lockSeats(LockSeatsRequest request) {
        if (request.getSeatIds() == null || request.getSeatIds().isEmpty()) {
            throw new InvalidBookingException("At least one seat must be selected");
        }

        log.info("locking seats for showId={} seatCount={}", request.getShowId(), request.getSeatIds().size());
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

        BigDecimal totalAmount = seats.stream()
                .map(Seat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discountedAmount = BigDecimal.valueOf(
                discountStrategyFactory.applyDiscounts(
                        totalAmount.doubleValue(),
                        seats.size(),
                        show
                )
        ).setScale(2, java.math.RoundingMode.HALF_UP);

        Booking booking = new Booking();
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new InvalidBookingException("Authenticated user not found");
        }
        booking.setUserId(currentUserId);
        booking.setShowId(request.getShowId());
        booking.setBookingReference(generateUniqueBookingReference());
        booking.setTotalAmount(totalAmount.setScale(2, java.math.RoundingMode.HALF_UP));
        booking.setDiscountedAmount(discountedAmount);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setPaymentStatus(PaymentStatus.PENDING);

        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.LOCKED);
            seat.setLockedUntil(now.plusMinutes(LOCK_MINUTES));

            BookingSeat bookingSeat = new BookingSeat();
            bookingSeat.setSeatId(seat.getId());
            bookingSeat.setSeatNumber(seat.getSeatNumber());
            booking.addBookingSeat(bookingSeat);
        }

        seatRepository.saveAll(seats);
        Booking saved = bookingRepository.save(booking);

        return toDto(saved);
    }

    @Transactional
    public BookingResponse confirmPayment(Long bookingId, ConfirmPaymentRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found for id: " + bookingId));

        Booking existingByIdempotency = bookingRepository
                .findByPaymentIdempotencyKey(request.getIdempotencyKey())
                .orElse(null);

        if (existingByIdempotency != null) {
            if (!existingByIdempotency.getId().equals(bookingId)) {
                throw new InvalidBookingException("Idempotency key already used for another booking");
            }
            return toDto(existingByIdempotency);
        }

        if (booking.getStatus() == BookingStatus.CONFIRMED
                && request.getPaymentReference().equals(booking.getPaymentReference())) {
            return toDto(booking);
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidBookingException("Booking is not in pending payment state");
        }

        if (bookingRepository.existsByPaymentReference(request.getPaymentReference())) {
            throw new InvalidBookingException("Duplicate paymentReference received");
        }

        List<Long> seatIds = booking.getBookingSeats().stream()
                .map(BookingSeat::getSeatId)
                .toList();

        List<Seat> seats = seatRepository.findSeatsForUpdate(booking.getShowId(), seatIds);

        if (!request.isPaymentSuccess()) {
            releaseSeats(seats);
            booking.setStatus(BookingStatus.FAILED);
            booking.setPaymentStatus(PaymentStatus.FAILED);
            booking.setPaymentReference(request.getPaymentReference());
            booking.setPaymentIdempotencyKey(request.getIdempotencyKey());
            return toDto(bookingRepository.save(booking));
        }

        LocalDateTime now = LocalDateTime.now();

        for (Seat seat : seats) {
            if (seat.getStatus() != SeatStatus.LOCKED
                    || seat.getLockedUntil() == null
                    || seat.getLockedUntil().isBefore(now)) {
                throw new SeatUnavailableException("Seat lock expired or seat not locked correctly: " + seat.getSeatNumber());
            }
        }

        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.BOOKED);
            seat.setLockedUntil(null);
        }

        seatRepository.saveAll(seats);

        log.info("confirming payment for bookingId={} paymentReference={}", bookingId, request.getPaymentReference());
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.SUCCESS);
        booking.setPaymentReference(request.getPaymentReference());
        booking.setPaymentIdempotencyKey(request.getIdempotencyKey());

        return toDto(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found for id: " + bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return toDto(booking);
        }

        List<Long> seatIds = booking.getBookingSeats().stream()
                .map(BookingSeat::getSeatId)
                .toList();

        List<Seat> seats = seatRepository.findSeatsForUpdate(booking.getShowId(), seatIds);
        releaseSeats(seats);

        booking.setStatus(BookingStatus.CANCELLED);

        if (booking.getPaymentStatus() == PaymentStatus.SUCCESS) {
            booking.setPaymentStatus(PaymentStatus.REFUNDED);
        }

        return toDto(bookingRepository.save(booking));
    }

    private void releaseSeats(List<Seat> seats) {
        for (Seat seat : seats) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setLockedUntil(null);
        }
        seatRepository.saveAll(seats);
    }

    private BookingResponse toDto(Booking booking) {
        return BookingResponse.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .bookingStatus(booking.getStatus())
                .paymentStatus(booking.getPaymentStatus())
                .paymentReference(booking.getPaymentReference())
                .totalAmount(booking.getTotalAmount())
                .discountedAmount(booking.getDiscountedAmount())
                .seatNumbers(
                        booking.getBookingSeats()
                                .stream()
                                .map(BookingSeat::getSeatNumber)
                                .toList()
                )
                .build();
    }

    private String generateUniqueBookingReference() {
        String ref;
        do {
            ref = BookingReferenceGenerator.generate();
        } while (bookingRepository.findByBookingReference(ref).isPresent());
        return ref;
    }
}