package com.example.demo.model;

public class Tenant {
    private final String id;
    private String name;
    private String phone;
    private String email;
    private String workplace;

    public Tenant(String id, String name, String phone, String email, String workplace) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Tenant ID cannot be empty");
        }
        this.id = id;
        updateInfo(name, phone, email, workplace);
    }

    @Override
    public String toString() {
        return "Tenant " + id;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getWorkplace() {
        return workplace;
    }

    public void updateInfo(String name, String phone, String email, String workplace) {
        if (isEmpty(name) || isEmpty(phone) || isEmpty(email) || isEmpty(workplace)) {
            throw new IllegalArgumentException("Tenant information cannot be empty");
        }
        this.name = name.trim();
        this.phone = phone.trim();
        this.email = email.trim();
        this.workplace = workplace.trim();
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Tenant)) return false;
        Tenant other = (Tenant) obj;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
