package com.xyz.booking.service;

import com.xyz.booking.entity.Show;

public interface DiscountStrategy {
    double apply(double totalAmount, int ticketCount, Show show);
}