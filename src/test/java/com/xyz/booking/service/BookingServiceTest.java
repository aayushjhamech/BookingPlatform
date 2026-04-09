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
import com.xyz.booking.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BookingServiceTest {

    @Mock
    private ShowRepository showRepository;

    @Mock
    private SeatRepository seatRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private DiscountStrategyFactory discountStrategyFactory;

    @InjectMocks
    private BookingService bookingService;

    private AutoCloseable mocks;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);

        UserPrincipal principal = new UserPrincipal(101L, "customer1", "ROLE_CUSTOMER");
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void lockSeats_shouldLockAvailableSeatsAndCreatePendingBooking() {
        Long showId = 1L;
        List<Long> seatIds = List.of(11L, 12L, 13L);

        LockSeatsRequest request = new LockSeatsRequest();
        request.setShowId(showId);
        request.setSeatIds(seatIds);

        Show show = new Show();
        show.setId(showId);

        Seat seat1 = createSeat(11L, "A1", show, SeatStatus.AVAILABLE, null, new BigDecimal("200.00"));
        Seat seat2 = createSeat(12L, "A2", show, SeatStatus.AVAILABLE, null, new BigDecimal("200.00"));
        Seat seat3 = createSeat(13L, "A3", show, SeatStatus.AVAILABLE, null, new BigDecimal("200.00"));

        when(showRepository.findById(showId)).thenReturn(Optional.of(show));
        when(seatRepository.findSeatsForUpdate(showId, seatIds)).thenReturn(List.of(seat1, seat2, seat3));
        when(discountStrategyFactory.applyDiscounts(600.00, 3, show)).thenReturn(500.00);

        when(bookingRepository.findByBookingReference(anyString())).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(999L);
            return booking;
        });

        BookingResponse result = bookingService.lockSeats(request);

        assertNotNull(result);
        assertEquals(999L, result.getBookingId());
        assertEquals(BookingStatus.PENDING_PAYMENT, result.getBookingStatus());
        assertEquals(PaymentStatus.PENDING, result.getPaymentStatus());
        assertEquals(new BigDecimal("600.00"), result.getTotalAmount());
        assertEquals(new BigDecimal("500.00"), result.getDiscountedAmount());
        assertEquals(List.of("A1", "A2", "A3"), result.getSeatNumbers());

        assertEquals(SeatStatus.LOCKED, seat1.getStatus());
        assertEquals(SeatStatus.LOCKED, seat2.getStatus());
        assertEquals(SeatStatus.LOCKED, seat3.getStatus());
        assertNotNull(seat1.getLockedUntil());

        verify(seatRepository).saveAll(anyList());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void lockSeats_shouldThrowWhenSeatAlreadyBooked() {
        Long showId = 1L;
        List<Long> seatIds = List.of(11L);

        LockSeatsRequest request = new LockSeatsRequest();
        request.setShowId(showId);
        request.setSeatIds(seatIds);

        Show show = new Show();
        show.setId(showId);

        Seat seat = createSeat(11L, "A1", show, SeatStatus.BOOKED, null, new BigDecimal("200.00"));

        when(showRepository.findById(showId)).thenReturn(Optional.of(show));
        when(seatRepository.findSeatsForUpdate(showId, seatIds)).thenReturn(List.of(seat));

        assertThrows(SeatUnavailableException.class, () -> bookingService.lockSeats(request));

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void confirmPayment_shouldConfirmBookingAndBookSeats() {
        Long bookingId = 10L;
        Long showId = 1L;

        Booking booking = createPendingBooking(bookingId, showId, List.of(
                createBookingSeat(11L, "A1"),
                createBookingSeat(12L, "A2")
        ));

        Show show = new Show();
        show.setId(showId);

        Seat seat1 = createSeat(11L, "A1", show, SeatStatus.LOCKED,
                LocalDateTime.now().plusMinutes(10), new BigDecimal("250.00"));
        Seat seat2 = createSeat(12L, "A2", show, SeatStatus.LOCKED,
                LocalDateTime.now().plusMinutes(10), new BigDecimal("250.00"));

        ConfirmPaymentRequest request = new ConfirmPaymentRequest();
        request.setPaymentSuccess(true);
        request.setPaymentReference("PAY-001");
        request.setIdempotencyKey("IDEMP-001");

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.findByPaymentIdempotencyKey("IDEMP-001")).thenReturn(Optional.empty());
        when(bookingRepository.existsByPaymentReference("PAY-001")).thenReturn(false);
        when(seatRepository.findSeatsForUpdate(showId, List.of(11L, 12L))).thenReturn(List.of(seat1, seat2));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse result = bookingService.confirmPayment(bookingId, request);

        assertEquals(BookingStatus.CONFIRMED, result.getBookingStatus());
        assertEquals(PaymentStatus.SUCCESS, result.getPaymentStatus());
        assertEquals("PAY-001", result.getPaymentReference());

        assertEquals(SeatStatus.BOOKED, seat1.getStatus());
        assertEquals(SeatStatus.BOOKED, seat2.getStatus());
        assertNull(seat1.getLockedUntil());
        assertNull(seat2.getLockedUntil());

        verify(seatRepository).saveAll(anyList());
        verify(bookingRepository).save(booking);
    }

    @Test
    void confirmPayment_shouldBeIdempotentWhenSameKeyAlreadyUsedForSameBooking() {
        Long bookingId = 10L;
        Booking booking = createPendingBooking(bookingId, 1L, List.of(
                createBookingSeat(11L, "A1")
        ));
        booking.setPaymentIdempotencyKey("IDEMP-001");
        booking.setPaymentReference("PAY-001");
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.SUCCESS);

        ConfirmPaymentRequest request = new ConfirmPaymentRequest();
        request.setPaymentSuccess(true);
        request.setPaymentReference("PAY-001");
        request.setIdempotencyKey("IDEMP-001");

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.findByPaymentIdempotencyKey("IDEMP-001")).thenReturn(Optional.of(booking));

        BookingResponse result = bookingService.confirmPayment(bookingId, request);

        assertEquals(BookingStatus.CONFIRMED, result.getBookingStatus());
        assertEquals(PaymentStatus.SUCCESS, result.getPaymentStatus());

        verify(seatRepository, never()).saveAll(anyList());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void confirmPayment_shouldReleaseSeatsWhenPaymentFails() {
        Long bookingId = 10L;
        Long showId = 1L;

        Booking booking = createPendingBooking(bookingId, showId, List.of(
                createBookingSeat(11L, "A1"),
                createBookingSeat(12L, "A2")
        ));

        Show show = new Show();
        show.setId(showId);

        Seat seat1 = createSeat(11L, "A1", show, SeatStatus.LOCKED,
                LocalDateTime.now().plusMinutes(10), new BigDecimal("250.00"));
        Seat seat2 = createSeat(12L, "A2", show, SeatStatus.LOCKED,
                LocalDateTime.now().plusMinutes(10), new BigDecimal("250.00"));

        ConfirmPaymentRequest request = new ConfirmPaymentRequest();
        request.setPaymentSuccess(false);
        request.setPaymentReference("PAY-FAIL-001");
        request.setIdempotencyKey("IDEMP-FAIL-001");

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(bookingRepository.findByPaymentIdempotencyKey("IDEMP-FAIL-001")).thenReturn(Optional.empty());
        when(bookingRepository.existsByPaymentReference("PAY-FAIL-001")).thenReturn(false);
        when(seatRepository.findSeatsForUpdate(showId, List.of(11L, 12L))).thenReturn(List.of(seat1, seat2));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse result = bookingService.confirmPayment(bookingId, request);

        assertEquals(BookingStatus.FAILED, result.getBookingStatus());
        assertEquals(PaymentStatus.FAILED, result.getPaymentStatus());

        assertEquals(SeatStatus.AVAILABLE, seat1.getStatus());
        assertEquals(SeatStatus.AVAILABLE, seat2.getStatus());
        assertNull(seat1.getLockedUntil());
        assertNull(seat2.getLockedUntil());
    }

    @Test
    void cancelBooking_shouldRefundWhenConfirmedBookingCancelled() {
        Long bookingId = 50L;
        Long showId = 1L;

        Booking booking = createPendingBooking(bookingId, showId, List.of(
                createBookingSeat(11L, "A1")
        ));
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.SUCCESS);

        Show show = new Show();
        show.setId(showId);

        Seat seat = createSeat(11L, "A1", show, SeatStatus.BOOKED, null, new BigDecimal("300.00"));

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(seatRepository.findSeatsForUpdate(showId, List.of(11L))).thenReturn(List.of(seat));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse result = bookingService.cancelBooking(bookingId);

        assertEquals(BookingStatus.CANCELLED, result.getBookingStatus());
        assertEquals(PaymentStatus.REFUNDED, result.getPaymentStatus());
        assertEquals(SeatStatus.AVAILABLE, seat.getStatus());
    }

    private Seat createSeat(Long id,
                            String seatNumber,
                            Show show,
                            SeatStatus status,
                            LocalDateTime lockedUntil,
                            BigDecimal price) {
        Seat seat = new Seat();
        seat.setId(id);
        seat.setSeatNumber(seatNumber);
        seat.setShow(show);
        seat.setStatus(status);
        seat.setLockedUntil(lockedUntil);
        seat.setPrice(price);
        return seat;
    }

    private Booking createPendingBooking(Long bookingId, Long showId, List<BookingSeat> bookingSeats) {
        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setUserId(101L);
        booking.setShowId(showId);
        booking.setBookingReference("BKG-TEST-" + bookingId);
        booking.setTotalAmount(new BigDecimal("500.00"));
        booking.setDiscountedAmount(new BigDecimal("450.00"));
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setPaymentStatus(PaymentStatus.PENDING);
        booking.setBookingSeats(bookingSeats);

        for (BookingSeat bookingSeat : bookingSeats) {
            bookingSeat.setBooking(booking);
        }

        return booking;
    }

    private BookingSeat createBookingSeat(Long seatId, String seatNumber) {
        BookingSeat bookingSeat = new BookingSeat();
        bookingSeat.setSeatId(seatId);
        bookingSeat.setSeatNumber(seatNumber);
        return bookingSeat;
    }
}