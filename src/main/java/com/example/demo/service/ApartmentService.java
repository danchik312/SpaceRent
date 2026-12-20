package com.example.demo.service;

import com.example.demo.model.Apartment;
import com.example.demo.repository.*;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ApartmentService {
    private final PropertyRepository repo;
    private final BuildingService service;

    public ApartmentService(PropertyRepository repo, BuildingService service) {
        this.repo = repo;
        this.service = service;
    }

    public List<Apartment> getAllApartments() {
        List<Apartment> apartments = new ArrayList<>();
        for (Map<String, Object> row : repo.all(Section.spaces)) {
            int id = (int) row.get("id");
            apartments.add(
                    new Apartment(
                            id,
                            (String) row.get("building"),
                            (int) row.get("unit"),
                            (int) row.get("level_no"),
                            (double) row.get("area"),
                            ((Number) row.get("rent")).doubleValue(),
                            service.occupied(id)));
        }
        return apartments;
    }

    public Apartment getApartmentById(int id) {
        for (Apartment apartment : getAllApartments()) {
            if (apartment.getId() == id) return apartment;
        }
        return null;
    }

    private void save(int id, Apartment a, boolean edit) {
        Map<String, String> data = new HashMap<String, String>();
        data.put("id", "" + id);
        data.put("building", a.getBuildingId());
        data.put("unit", "" + a.getApartmentNumber());
        data.put("area", "" + a.getArea());
        data.put("level_no", "" + a.getFloor());
        data.put("rent", "" + a.getMonthlyRent());
        service.save(Section.spaces, data, edit);
    }

    public void addApartment(Apartment a) {
        save(a.getId(), a, false);
    }

    public boolean updateApartment(int id, Apartment a) {
        if (getApartmentById(id) == null) return false;
        save(id, a, true);
        return true;
    }

    public boolean deleteApartment(int id) {
        if (getApartmentById(id) == null) return false;
        repo.delete(Section.spaces, "" + id);
        return true;
    }
}
