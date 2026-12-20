package com.example.demo.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class JdbcPropertyRepository implements PropertyRepository {
    private final JdbcTemplate db;
    private final NamedParameterJdbcTemplate named;

    public JdbcPropertyRepository(JdbcTemplate db) {
        this.db = db;
        named = new NamedParameterJdbcTemplate(db);
    }

    public List<Map<String, Object>> all(Section section) {
        return db.queryForList("select * from " + section + " order by id");
    }

    public Map<String, Object> find(Section section, String id) {
        return db.queryForMap("select * from " + section + " where id=?", id);
    }

    // Keys like :tenant refer to fields in the form. Values are bound by Spring.
    public void save(Section section, Map<String, String> data, boolean edit) {
        if (edit) update(section, data);
        else insert(section, data);
    }

    private void insert(Section section, Map<String, String> data) {
        switch (section) {
            case buildings:
                named.update(
                        """
INSERT INTO buildings (id, kind, address, floors, area, built, capacity, details)
VALUES (:id, :kind, :address, :floors, :area, :built, :capacity, :details)
""",
                        data);
                break;
            case spaces:
                named.update(
                        """
INSERT INTO spaces (id, building, unit, level_no, area, rent)
VALUES (:id, :building, :unit, :level_no, :area, :rent)
""",
                        data);
                break;
            case tenants:
                named.update(
                        """
INSERT INTO tenants (id, name, phone, email, workplace)
VALUES (:id, :name, :phone, :email, :workplace)
""",
                        data);
                break;
            case managers:
                named.update(
                        """
INSERT INTO managers (id, name)
VALUES (:id, :name)
""",
                        data);
                break;
            case requests:
                named.update(
                        """
INSERT INTO requests (id, tenant, passport, space, manager, started, purpose, months, rent, status)
VALUES (:id, :tenant, :passport, :space, :manager, :started, :purpose, :months, :rent, :status)
""",
                        data);
                break;
            case contracts:
                named.update(
                        """
INSERT INTO contracts (id, tenant, passport, space, started, months, rent)
VALUES (:id, :tenant, :passport, :space, :started, :months, :rent)
""",
                        data);
                break;
        }
    }

    private void update(Section section, Map<String, String> data) {
        switch (section) {
            case buildings:
                named.update(
                        """
UPDATE buildings SET
kind = :kind, address = :address, floors = :floors, area = :area, built = :built, capacity = :capacity, details = :details
WHERE id = :id
""",
                        data);
                break;
            case spaces:
                named.update(
                        """
UPDATE spaces SET
building = :building, unit = :unit, level_no = :level_no, area = :area, rent = :rent
WHERE id = :id
""",
                        data);
                break;
            case tenants:
                named.update(
                        """
UPDATE tenants SET
name = :name, phone = :phone, email = :email, workplace = :workplace
WHERE id = :id
""",
                        data);
                break;
            case managers:
                named.update(
                        """
UPDATE managers SET
name = :name
WHERE id = :id
""",
                        data);
                break;
            case requests:
                named.update(
                        """
UPDATE requests SET
tenant = :tenant, passport = :passport, space = :space, manager = :manager, started = :started, purpose = :purpose, months = :months, rent = :rent, status = :status
WHERE id = :id
""",
                        data);
                break;
            case contracts:
                named.update(
                        """
UPDATE contracts SET
tenant = :tenant, passport = :passport, space = :space, started = :started, months = :months, rent = :rent
WHERE id = :id
""",
                        data);
                break;
        }
    }

    public void lockForUpdate() {
        db.queryForObject("select id from setup where id=1 for update", Integer.class);
    }

    public void delete(Section section, String id) {
        db.update("delete from " + section + " where id=?", id);
    }
}
