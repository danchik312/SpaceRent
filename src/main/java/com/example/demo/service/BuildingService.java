package com.example.demo.service;

import static com.example.demo.repository.Section.*;

import com.example.demo.model.*;
import com.example.demo.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class BuildingService {
    private final PropertyRepository repo;

    public static final int MAX_MONTHS = 60;
    private final java.security.SecureRandom random = new java.security.SecureRandom();
    private final StaffService staff;

    public BuildingService(PropertyRepository repo, StaffService staff) {
        this.repo = repo;
        this.staff = staff;
    }

    // Add the fields needed by the list and catalog templates.
    public List<Map<String, Object>> listRows(Section section, String login, boolean admin) {
        List<Map<String, Object>> rows;
        if (section == requests) rows = inbox(login, admin);
        else rows = repo.all(section);
        for (Map<String, Object> row : rows) {
            if (section == buildings) {
                row.put("purpose", building(row).getBuildingPurpose());
                int free = freeCount(row.get("id").toString());
                row.put("free", free);
            }
            if (section == spaces) {
                Map<String, Object> b = repo.find(buildings, row.get("building").toString());
                row.put("kind", b.get("kind"));
                row.put("address", b.get("address"));
                row.put("status", occupied((int) row.get("id")) ? "Occupied" : "Available");
            }
            if (section == contracts) {
                row.put("status", status(row));
                row.put("until", end(row));
            }
            if (section == contracts || section == requests) {
                BigDecimal rent = (BigDecimal) row.get("rent");
                int months = number(row, "months");
                row.put("total", RentCalculator.total(rent, months));
                row.put("name", repo.find(tenants, row.get("tenant").toString()).get("name"));
            }
        }
        return rows;
    }

    public List<Map<String, Object>> inbox(String login, boolean admin) {
        List<Map<String, Object>> visible = new ArrayList<>();
        for (Map<String, Object> request : repo.all(requests)) {
            if (admin || login.equals(request.get("manager"))) visible.add(request);
        }
        return visible;
    }

    public int pending(String login, boolean admin) {
        int count = 0;
        for (Map<String, Object> request : inbox(login, admin)) {
            if ("Pending".equals(request.get("status"))) count++;
        }
        return count;
    }

    // Both the decision and the contract are saved in the same transaction.
    @Transactional
    public void decide(String id, String status, String login, boolean admin) {
        repo.lockForUpdate();
        Map<String, Object> request = repo.find(requests, id);
        if (!admin && !login.equals(request.get("manager")))
            throw new org.springframework.security.access.AccessDeniedException("Not your request");
        if (!"Pending".equals(request.get("status")))
            throw new RentalException("Request already processed.");
        if (!"Approved".equals(status) && !"Rejected".equals(status))
            throw new RentalException("Invalid decision.");
        Map<String, String> data = new HashMap<>();
        for (String field : requests.fields)
            data.put(field, Objects.toString(request.get(field), ""));
        data.put("status", status);
        save(requests, data, true);
    }

    public int activeCount() {
        int count = 0;
        for (Map<String, Object> deal : repo.all(contracts)) {
            if ("Active".equals(status(deal))) count++;
        }
        return count;
    }

    public int freeCount(String buildingId) {
        int count = 0;
        for (Map<String, Object> unit : repo.all(spaces)) {
            if (buildingId.equals(unit.get("building")) && !occupied(number(unit, "id"))) count++;
        }
        return count;
    }

    public static class RentalException extends IllegalArgumentException {
        public RentalException(String message) {
            super(message);
        }
    }

    private int number(Map<String, ?> row, String field) {
        return Integer.parseInt(row.get(field).toString());
    }

    public Building building(Map<String, ?> row) {
        String id = row.get("id").toString();
        String address = row.get("address").toString();
        String details = row.get("details").toString();
        int floors = number(row, "floors"),
                built = number(row, "built"),
                capacity = number(row, "capacity");
        double area = Double.parseDouble(row.get("area").toString());
        List<Map<String, Object>> units = new ArrayList<>();
        for (Map<String, Object> unit : repo.all(spaces)) {
            if (id.equals(unit.get("building"))) units.add(unit);
        }
        if (units.size() > capacity)
            throw new RentalException("Capacity is below the existing space count.");
        int used = 0;
        for (Map<String, Object> unit : units) {
            checkSize(unit, floors, area);
            if (occupied(number(unit, "id"))) used++;
        }
        return switch (row.get("kind").toString()) {
            case "Residential" ->
                    new ResidentialBuilding(
                            id,
                            address,
                            floors,
                            area,
                            built,
                            used > 0,
                            capacity,
                            details.equalsIgnoreCase("Parking"),
                            used);
            case "Commercial" ->
                    new CommercialBuilding(
                            id, address, floors, area, built, used > 0, details, capacity, used);
            default ->
                    new SchoolBuilding(
                            id, address, floors, area, built, used > 0, capacity, details);
        };
    }

    private void checkSize(Map<String, ?> unit, int floors, double area) {
        if (number(unit, "level_no") > floors
                || Double.parseDouble(unit.get("area").toString()) > area)
            throw new RentalException("A space exceeds the building floor count or area.");
    }

    public LocalDate end(Map<String, ?> row) {
        return LocalDate.parse(row.get("started").toString()).plusMonths(number(row, "months"));
    }

    public String status(Map<String, ?> row) {
        LocalDate today = LocalDate.now();
        if (today.isBefore(LocalDate.parse(row.get("started").toString()))) return "Upcoming";
        return today.isBefore(end(row)) ? "Active" : "Ended";
    }

    public boolean occupied(int space) {
        for (Map<String, Object> contract : repo.all(contracts)) {
            if (number(contract, "space") == space && "Active".equals(status(contract)))
                return true;
        }
        return false;
    }

    // End dates are exclusive, so a new rental may start on the previous end date.
    private void checkDates(Map<String, String> data) {
        if (number(data, "months") < 1 || number(data, "months") > MAX_MONTHS)
            throw new RentalException("Choose a term of 1–" + MAX_MONTHS + " months.");
        LocalDate start = LocalDate.parse(data.get("started"));
        for (Map<String, Object> other : repo.all(contracts)) {
            if (other.get("id").equals(data.get("id"))
                    || number(other, "space") != number(data, "space")) continue;
            LocalDate otherStart = LocalDate.parse(other.get("started").toString());
            if (start.isBefore(end(other)) && otherStart.isBefore(end(data)))
                throw new RentalException("This space already has a contract during that period.");
        }
    }

    @Transactional
    public void save(Section section, Map<String, String> data, boolean edit) {
        repo.lockForUpdate();
        for (String field : section.fields) {
            if (data.getOrDefault(field, "").isBlank())
                throw new RentalException("Fill in every field.");
            data.put(field, data.get(field).trim());
        }
        String id = data.get("id");
        if (!id.matches("[A-Za-z0-9_-]{1,20}"))
            throw new RentalException("Use letters, digits, _ or - for ID.");
        if (edit) repo.find(section, id);
        if (section == requests || section == contracts) {
            String passport = data.get("passport");
            if (!passport.matches("[A-Za-z0-9-]{4,24}") || !passport.matches(".*[0-9].*"))
                throw new RentalException(
                        "Enter a passport ID with 4–24 letters, digits or hyphens and at least one"
                                + " digit.");
        }
        switch (section) {
            case buildings -> building(data);
            case spaces -> {
                Map<String, Object> b = repo.find(buildings, data.get("building"));
                checkSize(data, number(b, "floors"), ((Number) b.get("area")).doubleValue());
                int count = 0;
                for (Map<String, Object> space : repo.all(spaces)) {
                    if (space.get("building").equals(b.get("id"))
                            && number(space, "id") != number(data, "id")) count++;
                }
                if (count >= number(b, "capacity"))
                    throw new RentalException("Building capacity reached.");
            }
            case tenants ->
                    new Tenant(
                            id,
                            data.get("name"),
                            data.get("phone"),
                            data.get("email"),
                            data.get("workplace"));
            case managers -> new Manager(id, data.get("name"));
            case contracts -> checkDates(data);
            case requests -> {
                if (!staff.enabled(data.get("manager")))
                    throw new RentalException("Choose a manager with a login.");
                processRequest(data, edit);
                Map<String, Object> unit = repo.find(spaces, data.get("space"));
                new RentalRequest(
                        id,
                        data.get("tenant"),
                        unit.get("building").toString(),
                        number(unit, "unit"),
                        number(data, "months"),
                        Double.parseDouble(data.get("rent")));
            }
        }
        repo.save(section, data, edit);
    }

    public String customerId() {
        String id;
        do {
            id = "id" + (1000000 + random.nextInt(9000000));
        } while (exists(tenants, id));
        return id;
    }

    private boolean exists(Section section, String id) {
        for (Map<String, Object> row : repo.all(section)) {
            if (id.equals(row.get("id"))) return true;
        }
        return false;
    }

    @Transactional
    public String apply(String customer, Map<String, String> form) {
        repo.lockForUpdate();
        if (customer == null || exists(tenants, customer))
            throw new RentalException("Open a fresh application form.");
        if (!form.getOrDefault("email", "").matches("[^@ ]+@[^@ ]+[.][^@ ]+")
                || !form.getOrDefault("phone", "").matches("[+0-9 ()-]{7,30}"))
            throw new RentalException("Check your phone and email.");
        Map<String, Object> unit = repo.find(spaces, form.get("space"));
        // One form creates two linked rows. Use separate maps so their IDs never get mixed.
        Map<String, String> tenant = new HashMap<>(form);
        tenant.put("id", customer);
        save(tenants, tenant, false);
        String randomPart = UUID.randomUUID().toString().replace("-", "");
        String code = "SR" + randomPart.substring(0, 18).toUpperCase(Locale.ROOT);
        form.put("id", code);
        form.put("tenant", customer);
        form.put("manager", staff.nextManager());
        form.put("status", "Pending");
        form.put("rent", unit.get("rent").toString());
        save(requests, form, false);
        return code;
    }

    public String track(String code) {
        String key = code.trim().toUpperCase(Locale.ROOT);
        if (!key.matches("SR[A-F0-9]{18}")) return "Not found";
        for (Map<String, Object> row : repo.all(requests)) {
            if (key.equals(row.get("id"))) return row.get("status").toString();
        }
        return "Not found";
    }

    private void processRequest(Map<String, String> data, boolean edit) {
        String id = data.get("id");
        if (edit && "Approved".equals(repo.find(requests, id).get("status")))
            throw new RentalException(
                    "Approved applications are locked. Manage the contract separately.");
        if (List.of("Pending", "Approved").contains(data.get("status"))) {
            if (LocalDate.parse(data.get("started")).isBefore(LocalDate.now())
                    || number(data, "months") > MAX_MONTHS)
                throw new RentalException(
                        "Choose today or later and a term of 1–" + MAX_MONTHS + " months.");
            Map<String, String> contract = new HashMap<>(data);
            contract.put("id", "C" + UUID.randomUUID().toString().substring(0, 18));
            checkDates(contract);
            // The date check above already validated this contract.
            if ("Approved".equals(data.get("status"))) repo.save(contracts, contract, false);
        }
    }
}
