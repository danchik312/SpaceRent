package com.example.demo.repository;

import java.util.List;


public enum Section {
    buildings("id kind address floors area built capacity details"),
    spaces("id building unit level_no area rent"),
    tenants("id name phone email workplace"),
    managers("id name"),
    requests("id tenant passport space manager started purpose months rent status"),
    contracts("id tenant passport space started months rent");

    public final List<String> fields;

    Section(String names) {
        fields = List.of(names.split(" "));
    }
}
