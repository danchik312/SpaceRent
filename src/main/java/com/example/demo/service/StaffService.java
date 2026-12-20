package com.example.demo.service;

import com.example.demo.repository.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class StaffService implements UserDetailsService, ApplicationRunner {
    private final JdbcTemplate db;
    private final PropertyRepository repo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String adminHash;
    private final String initialPassword;

    public StaffService(
            JdbcTemplate db,
            PropertyRepository repo,
            @Value("${app.admin-password}") String password,
            @Value("${app.initial-password}") String initialPassword) {
        this.db = db;
        this.repo = repo;
        this.adminHash = hash(password);
        this.initialPassword = initialPassword;
    }

    private String hash(String password) {
        return "{bcrypt}" + encoder.encode(password);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (db.queryForObject("select count(*) from routing", Integer.class) == 0) {
            db.update("insert into routing values(1,'')");
            if (db.queryForObject("select count(*) from managers where id = ?", Integer.class, "M1")
                    > 0)
                db.update("insert into staff_login values(?,?)", "M1", hash(initialPassword));
        }
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        if ("admin".equals(login))
            return User.withUsername(login).password(adminHash).roles("ADMIN").build();
        String id = "manager".equals(login) ? "M1" : login;
        List<String> matches =
                db.queryForList(
                        "select password_hash from staff_login where manager_id=?",
                        String.class,
                        id);
        if (matches.isEmpty()) throw new UsernameNotFoundException("Unknown login");
        String password = matches.getFirst();
        return User.withUsername(id).password(password).roles("MANAGER").build();
    }

    public boolean enabled(String id) {
        return db.queryForObject(
                        "select count(*) from staff_login where manager_id=?", Integer.class, id)
                > 0;
    }

    @Transactional
    public void save(Map<String, String> data, boolean edit) {
        String id = data.getOrDefault("id", "").trim();
        String name = data.getOrDefault("name", "").trim();
        String password = data.getOrDefault("password", "");
        if (!id.matches("[A-Za-z0-9_-]{1,20}")
                || "admin".equalsIgnoreCase(id)
                || "manager".equalsIgnoreCase(id)
                || name.isEmpty()
                || name.length() > 100)
            throw new BuildingService.RentalException(
                    "Enter a name and a unique login. Admin and manager are reserved.");
        if (!edit || !enabled(id) || !password.isEmpty()) {
            if (password.isBlank()
                    || password.length() < 8
                    || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
                throw new BuildingService.RentalException(
                        "Enter a password of at least 8 characters and at most 72 bytes.");
        }
        repo.lockForUpdate();
        repo.save(Section.managers, Map.of("id", id, "name", name), edit);
        if (!password.isEmpty())
            db.update("merge into staff_login key(manager_id) values (?,?)", id, hash(password));
    }

    // Called inside the rental transaction. The cursor survives application restarts.
    public String nextManager() {
        List<String> ids =
                db.queryForList(
                        "select manager_id from staff_login order by manager_id", String.class);
        if (ids.isEmpty()) throw new BuildingService.RentalException("No manager available.");
        String last =
                db.queryForObject(
                        "select last_manager from routing where id=1 for update", String.class);
        // Start again with the first login if the last manager was at the end.
        String next = ids.getFirst();
        for (String id : ids) {
            if (id.compareTo(last) > 0) {
                next = id;
                break;
            }
        }
        db.update("update routing set last_manager=? where id=1", next);
        return next;
    }

    @Transactional
    public void remove(String id) {
        repo.lockForUpdate();
        if (enabled(id)
                && db.queryForObject("select count(*) from staff_login", Integer.class) <= 1)
            throw new BuildingService.RentalException(
                    "Create another manager before removing the last account.");
        repo.delete(Section.managers, id);
    }
}
