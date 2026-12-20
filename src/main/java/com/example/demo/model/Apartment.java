package com.example.demo.model;

public class Apartment {

    private int id;
    private String buildingId;
    private int apartmentNumber;
    private int floor;
    private double area;
    private double monthlyRent;
    private boolean occupied;

    public Apartment() {}

    public Apartment(
            int id,
            String buildingId,
            int apartmentNumber,
            int floor,
            double area,
            double monthlyRent,
            boolean occupied) {
        this.id = id;
        this.buildingId = buildingId;
        this.apartmentNumber = apartmentNumber;
        this.floor = floor;
        this.area = area;
        this.monthlyRent = monthlyRent;
        this.occupied = occupied;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public void setBuildingId(String buildingId) {
        this.buildingId = buildingId;
    }

    public int getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartmentNumber(int apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }

    public int getFloor() {
        return floor;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    public double getArea() {
        return area;
    }

    public void setArea(double area) {
        this.area = area;
    }

    public double getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(double monthlyRent) {
        this.monthlyRent = monthlyRent;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public void setOccupied(boolean occupied) {
        this.occupied = occupied;
    }
}
