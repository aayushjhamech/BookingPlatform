package com.xyz.booking.repository;

import com.xyz.booking.entity.Seat;
import com.xyz.booking.entity.SeatStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.show.id = :showId and s.id in :seatIds")
    List<Seat> findSeatsForUpdate(@Param("showId") Long showId, @Param("seatIds") List<Long> seatIds);

    @Query("""
           select s from Seat s
           where s.status = :status
             and s.lockedUntil is not null
             and s.lockedUntil < :now
           """)
    List<Seat> findExpiredLockedSeats(@Param("status") SeatStatus status, @Param("now") LocalDateTime now);
}