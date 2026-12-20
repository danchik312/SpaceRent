package com.example.demo.model;

import java.math.BigDecimal;

public class RentCalculator {
    public static BigDecimal total(BigDecimal rent, int months) {
        return rent.multiply(BigDecimal.valueOf(months));
    }

    public double calculateTotalRent(RentalContract contract) {
        if (contract == null) return 0;
        return contract.getMonthlyRent() * contract.getMonths();
    }
}
