package com.example.demo.repository;

import java.util.*;

public interface PropertyRepository {
    List<Map<String, Object>> all(Section section);

    Map<String, Object> find(Section section, String id);

    void save(Section section, Map<String, String> data, boolean edit);

    void lockForUpdate();

    void delete(Section section, String id);
}
