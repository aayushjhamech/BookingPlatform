package com.xyz.booking.integration;

import com.xyz.booking.dto.BookingResultDto;
import com.xyz.booking.dto.LockSeatsRequest;
import com.xyz.booking.entity.*;
import com.xyz.booking.repository.BookingRepository;
import com.xyz.booking.repository.SeatRepository;
import com.xyz.booking.repository.ShowRepository;
import com.xyz.booking.security.UserPrincipal;
import com.xyz.booking.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class BookingConcurrencyIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("booking_test_db")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.flyway.enabled", () -> true);
        registry.add("app.security.jwt.secret", () -> "ThisIsATestSecretKeyForJwtMustBe32CharsOrMore12345");
        registry.add("app.security.jwt.expiration-ms", () -> "3600000");
    }

    @Autowired
    private BookingService bookingService;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private BookingRepository bookingRepository;

    private Show show;
    private Seat seat1;
    private Seat seat2;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        seatRepository.deleteAll();
        showRepository.deleteAll();

        show = new Show();
        show.setMovieTitle("Interstellar");
        show.setTheatreName("PVR Test");
        show.setCity("Bangalore");
        show.setShowDate(LocalDate.now().plusDays(1));
        show.setShowTime(LocalTime.of(18, 30));
        show = showRepository.save(show);

        seat1 = new Seat();
        seat1.setSeatNumber("A1");
        seat1.setPrice(new BigDecimal("250.00"));
        seat1.setStatus(SeatStatus.AVAILABLE);
        seat1.setShow(show);

        seat2 = new Seat();
        seat2.setSeatNumber("A2");
        seat2.setPrice(new BigDecimal("250.00"));
        seat2.setStatus(SeatStatus.AVAILABLE);
        seat2.setShow(show);

        List<Seat> seats = seatRepository.saveAll(List.of(seat1, seat2));
        seat1 = seats.get(0);
        seat2 = seats.get(1);
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void onlyOneConcurrentRequestShouldLockSameSeatsSuccessfully() throws Exception {
        ExecutorService executorService = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        Callable<BookingResultDto> task1 = () -> {
            setAuthentication(101L, "customer1");
            readyLatch.countDown();
            startLatch.await();

            try {
                LockSeatsRequest request = new LockSeatsRequest();
                request.setShowId(show.getId());
                request.setSeatIds(List.of(seat1.getId(), seat2.getId()));

                BookingResultDto result = bookingService.lockSeats(request);
                successCount.incrementAndGet();
                return result;
            } catch (Exception ex) {
                failureCount.incrementAndGet();
                throw ex;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };

        Callable<BookingResultDto> task2 = () -> {
            setAuthentication(102L, "customer2");
            readyLatch.countDown();
            startLatch.await();

            try {
                LockSeatsRequest request = new LockSeatsRequest();
                request.setShowId(show.getId());
                request.setSeatIds(List.of(seat1.getId(), seat2.getId()));

                BookingResultDto result = bookingService.lockSeats(request);
                successCount.incrementAndGet();
                return result;
            } catch (Exception ex) {
                failureCount.incrementAndGet();
                throw ex;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };

        Future<BookingResultDto> future1 = executorService.submit(task1);
        Future<BookingResultDto> future2 = executorService.submit(task2);

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown();

        int completed = 0;
        BookingResultDto successResult = null;

        for (Future<BookingResultDto> future : List.of(future1, future2)) {
            try {
                BookingResultDto result = future.get(10, TimeUnit.SECONDS);
                if (result != null) {
                    successResult = result;
                }
                completed++;
            } catch (ExecutionException ex) {
                completed++;
            }
        }

        executorService.shutdownNow();

        assertEquals(2, completed);
        assertEquals(1, successCount.get());
        assertEquals(1, failureCount.get());
        assertNotNull(successResult);
        assertEquals(BookingStatus.PENDING_PAYMENT, successResult.getBookingStatus());

        List<Seat> updatedSeats = seatRepository.findAll();
        assertTrue(updatedSeats.stream().allMatch(seat -> seat.getStatus() == SeatStatus.LOCKED));
        assertEquals(1, bookingRepository.findAll().size());
    }

    private void setAuthentication(Long userId, String username) {
        UserPrincipal principal = new UserPrincipal(userId, username, "ROLE_CUSTOMER");
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}