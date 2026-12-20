package com.example.demo.controller;

import com.example.demo.model.Apartment;
import com.example.demo.service.ApartmentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/apartments")
public class ApartmentController {

    private final ApartmentService service;

    public ApartmentController(ApartmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<Apartment> getAllApartments() {
        return service.getAllApartments();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Apartment> getApartmentById(@PathVariable int id) {

        Apartment apartment = service.getApartmentById(id);

        if (apartment == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(apartment);
    }

    @PostMapping
    public ResponseEntity<Apartment> addApartment(@RequestBody Apartment apartment) {

        if (service.getApartmentById(apartment.getId()) != null) {
            return ResponseEntity.status(409).build();
        }

        service.addApartment(apartment);
        return ResponseEntity.status(201).body(apartment);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateApartment(
            @PathVariable int id, @RequestBody Apartment apartment) {

        if (!service.updateApartment(id, apartment)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApartment(@PathVariable int id) {

        if (!service.deleteApartment(id)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }
}
