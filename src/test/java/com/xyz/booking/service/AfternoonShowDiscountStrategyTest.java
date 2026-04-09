package com.xyz.booking.service;

import com.xyz.booking.entity.Show;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AfternoonShowDiscountStrategyTest {

    private final AfternoonShowDiscountStrategy strategy = new AfternoonShowDiscountStrategy();

    @Test
    void shouldApplyTwentyPercentDiscountForAfternoonShow() {
        Show show = new Show();
        show.setShowTime(LocalDateTime.of(2026, 3, 25, 14, 0));

        double result = strategy.apply(1000.0, 4, show);

        assertEquals(800.0, result);
    }

    @Test
    void shouldNotApplyForMorningOrNightShow() {
        Show show = new Show();
        show.setShowTime(LocalDateTime.of(2026, 3, 25, 19, 0));

        double result = strategy.apply(1000.0, 4, show);

        assertEquals(1000.0, result);
    }
}