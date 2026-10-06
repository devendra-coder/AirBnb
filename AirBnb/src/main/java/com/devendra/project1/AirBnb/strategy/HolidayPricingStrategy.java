package com.devendra.project1.AirBnb.strategy;

import com.devendra.project1.AirBnb.entity.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@RequiredArgsConstructor
public class HolidayPricingStrategy implements PricingStrategy{

    private final PricingStrategy wrapped;
    private final HolidayService holidayService;

    @Override
    public BigDecimal calculatePrice(Inventory inventory) {

        // First get the price calculated by the previous strategy/decorator
        BigDecimal price = wrapped.calculatePrice(inventory);

        // Get holiday multiplier for this particular inventory date
        BigDecimal multiplier =
                holidayService.getMultiplier(inventory.getDate());

        // Apply holiday multiplier
        return price.multiply(multiplier);
    }
}
