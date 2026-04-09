package com.xyz.booking.service;

import com.xyz.booking.entity.Show;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThirdTicketDiscountStrategyTest {

    private final ThirdTicketDiscountStrategy strategy = new ThirdTicketDiscountStrategy();

    @Test
    void shouldApplyHalfDiscountOnThirdTicket() {
        Show show = new Show();
        double total = 900.0; // 3 tickets of 300 each

        double result = strategy.apply(total, 3, show);

        assertEquals(750.0, result);
    }

    @Test
    void shouldNotApplyWhenLessThanThreeTickets() {
        Show show = new Show();
        double result = strategy.apply(600.0, 2, show);

        assertEquals(600.0, result);
    }
}