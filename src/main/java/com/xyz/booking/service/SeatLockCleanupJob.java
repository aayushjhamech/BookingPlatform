package com.xyz.booking.service;

import com.xyz.booking.entity.Seat;
import com.xyz.booking.entity.SeatStatus;
import com.xyz.booking.repository.SeatRepository;
import jakarta.transaction.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class SeatLockCleanupJob {

    private final SeatRepository seatRepository;

    public SeatLockCleanupJob(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void releaseExpiredLocks() {
        List<Seat> expiredSeats = seatRepository.findExpiredLockedSeats(SeatStatus.LOCKED, LocalDateTime.now());

        for (Seat seat : expiredSeats) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seat.setLockedUntil(null);
        }

        if (!expiredSeats.isEmpty()) {
            seatRepository.saveAll(expiredSeats);
        }
    }
}