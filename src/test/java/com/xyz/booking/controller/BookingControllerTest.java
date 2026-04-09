package com.xyz.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xyz.booking.dto.BookingResponse;
import com.xyz.booking.dto.ConfirmPaymentRequest;
import com.xyz.booking.dto.LockSeatsRequest;
import com.xyz.booking.entity.BookingStatus;
import com.xyz.booking.entity.PaymentStatus;
import com.xyz.booking.exception.GlobalExceptionHandler;
import com.xyz.booking.security.JwtAuthenticationFilter;
import com.xyz.booking.security.JwtService;
import com.xyz.booking.security.SecurityConfig;
import com.xyz.booking.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = BookingController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class
)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.security.jwt.secret=ThisIsATestSecretKeyForJwtMustBe32CharsOrMore12345",
        "app.security.jwt.expiration-ms=3600000"
})
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private BookingService bookingService;

    private String customerToken;

    @BeforeEach
    void setUp() {
        customerToken = jwtService.generateToken(101L, "customer1", "ROLE_CUSTOMER");
    }

    @Test
    void lockSeats_shouldReturnUnauthorizedWithoutToken() throws Exception {
        LockSeatsRequest request = new LockSeatsRequest();
        request.setShowId(1L);
        request.setSeatIds(List.of(11L, 12L));

        mockMvc.perform(post("/api/bookings/lock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lockSeats_shouldReturnBadRequestWhenSeatIdsMissing() throws Exception {
        LockSeatsRequest request = new LockSeatsRequest();
        request.setShowId(1L);

        mockMvc.perform(post("/api/bookings/lock")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void lockSeats_shouldReturnBookingResultForAuthenticatedCustomer() throws Exception {
        LockSeatsRequest request = new LockSeatsRequest();
        request.setShowId(1L);
        request.setSeatIds(List.of(11L, 12L, 13L));

        BookingResponse response = BookingResponse.builder()
                .bookingId(1001L)
                .bookingReference("BKG-20260410-ABCD1234")
                .bookingStatus(BookingStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)
                .totalAmount(new BigDecimal("600.00"))
                .discountedAmount(new BigDecimal("500.00"))
                .seatNumbers(List.of("A1", "A2", "A3"))
                .build();

        when(bookingService.lockSeats(any(LockSeatsRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/bookings/lock")
                        .header("Authorization", "Bearer " + customerToken)
                        .header("X-Correlation-Id", "corr-booking-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(jsonPath("$.bookingId").value(1001L))
                .andExpect(jsonPath("$.bookingReference").value("BKG-20260410-ABCD1234"))
                .andExpect(jsonPath("$.bookingStatus").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.seatNumbers[0]").value("A1"));
    }

    @Test
    void confirmPayment_shouldReturnUpdatedBooking() throws Exception {
        ConfirmPaymentRequest request = new ConfirmPaymentRequest();
        request.setPaymentSuccess(true);
        request.setPaymentReference("PAY-001");
        request.setIdempotencyKey("IDEMP-001");

        BookingResponse response = BookingResponse.builder()
                .bookingId(1001L)
                .bookingReference("BKG-20260410-ABCD1234")
                .bookingStatus(BookingStatus.CONFIRMED)
                .paymentStatus(PaymentStatus.SUCCESS)
                .paymentReference("PAY-001")
                .totalAmount(new BigDecimal("600.00"))
                .discountedAmount(new BigDecimal("500.00"))
                .seatNumbers(List.of("A1", "A2", "A3"))
                .build();

        when(bookingService.confirmPayment(eq(1001L), any(ConfirmPaymentRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/bookings/1001/confirm-payment")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.paymentReference").value("PAY-001"));
    }

    @Test
    void cancelBooking_shouldReturnCancelledBooking() throws Exception {
        BookingResponse response = BookingResponse.builder()
                .bookingId(1001L)
                .bookingReference("BKG-20260410-ABCD1234")
                .bookingStatus(BookingStatus.CANCELLED)
                .paymentStatus(PaymentStatus.REFUNDED)
                .seatNumbers(List.of("A1"))
                .build();

        when(bookingService.cancelBooking(1001L)).thenReturn(response);

        mockMvc.perform(post("/api/bookings/1001/cancel")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));
    }
}