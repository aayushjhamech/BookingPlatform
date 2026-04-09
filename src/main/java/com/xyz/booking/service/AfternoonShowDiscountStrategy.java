package com.xyz.booking.service;

import com.xyz.booking.entity.Show;
import org.springframework.stereotype.Component;

@Component
public class AfternoonShowDiscountStrategy implements DiscountStrategy {

    @Override
    public double apply(double totalAmount, int ticketCount, Show show) {
        int hour = show.getShowTime().getHour();
        if (hour >= 12 && hour < 17) {
            return totalAmount * 0.85;
        }
        return totalAmount;
    }
}