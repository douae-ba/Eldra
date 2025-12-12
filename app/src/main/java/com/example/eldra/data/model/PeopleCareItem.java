package com.example.eldra.data.model;

public class PeopleCareItem {

    public final String userId;
    public final String name;
    public final String role;
    public final String relationship; // nomRelation
    public final String status;       // statut

    public PeopleCareItem(String userId, String name, String role, String relationship, String status) {
        this.userId = userId;
        this.name = name;
        this.role = role;
        this.relationship = relationship;
        this.status = status;
    }
}
