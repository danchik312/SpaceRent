package com.example.demo.model;

public interface Rentable {
    int getAvailableUnits();

    double calculatePotentialMonthlyRent(double rentPerUnit);
}
