package com.xyz.booking.service;

import com.xyz.booking.entity.Show;
import org.springframework.stereotype.Component;

@Component
public class ThirdTicketDiscountStrategy implements DiscountStrategy {

    @Override
    public double apply(double totalAmount, int ticketCount, Show show) {
        if (ticketCount < 3) {
            return totalAmount;
        }

        double averageTicketPrice = totalAmount / ticketCount;
        double discount = averageTicketPrice * 0.5;
        return totalAmount - discount;
    }
}