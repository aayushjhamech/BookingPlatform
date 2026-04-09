package com.xyz.booking.repository;

import com.xyz.booking.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowRepository extends JpaRepository<Show, Long> {

    @Query("""
           select s from Show s
           where lower(s.city) = lower(:city)
             and lower(s.movieName) = lower(:movieName)
             and s.showTime between :startOfDay and :endOfDay
           order by s.theatreName asc, s.showTime asc
           """)
    List<Show> findShowsByCityMovieAndDate(@Param("city") String city,
                                           @Param("movieName") String movieName,
                                           @Param("startOfDay") LocalDateTime startOfDay,
                                           @Param("endOfDay") LocalDateTime endOfDay);
}