package com.xyz.booking.service;

import com.xyz.booking.entity.Show;
import org.springframework.stereotype.Component;

@Component
public class DiscountStrategyFactory {

    private final ThirdTicketDiscountStrategy thirdTicketDiscountStrategy;
    private final AfternoonShowDiscountStrategy afternoonShowDiscountStrategy;

    public DiscountStrategyFactory(ThirdTicketDiscountStrategy thirdTicketDiscountStrategy,
                                   AfternoonShowDiscountStrategy afternoonShowDiscountStrategy) {
        this.thirdTicketDiscountStrategy = thirdTicketDiscountStrategy;
        this.afternoonShowDiscountStrategy = afternoonShowDiscountStrategy;
    }

    public double applyDiscounts(double totalAmount, int ticketCount, Show show) {
        double discounted = totalAmount;
        discounted = thirdTicketDiscountStrategy.apply(discounted, ticketCount, show);
        discounted = afternoonShowDiscountStrategy.apply(discounted, ticketCount, show);
        return discounted;
    }
}