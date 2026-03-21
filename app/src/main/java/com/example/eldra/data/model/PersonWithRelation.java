package com.example.eldra.data.model;

/**
 * Classe qui représente une personne supervisée avec sa relation
 * Combine les données de User + RelationSoin
 */
public class PersonWithRelation {

    // Informations de la personne
    public String userId;
    public String firstName;
    public String lastName;
    public String email;

    // Informations de la relation
    public String relationId;
    public String nomRelation;
    public String statut;

    // Flag spécial pour "Me"
    public boolean isMe;

    /**
     * Constructeur vide requis pour Firebase
     */
    public PersonWithRelation() {}

    /**
     * Constructeur complet
     */
    public PersonWithRelation(String userId, String firstName, String lastName,
                              String email, String relationId, String nomRelation,
                              String statut, boolean isMe) {
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.relationId = relationId;
        this.nomRelation = nomRelation;
        this.statut = statut;
        this.isMe = isMe;
    }

    /**
     * Obtenir le nom complet
     */
    public String getFullName() {
        if (firstName == null && lastName == null) {
            return "Utilisateur";
        }
        String first = firstName != null ? firstName : "";
        String last = lastName != null ? lastName : "";
        return (first + " " + last).trim();
    }

    /**
     * Vérifier si la relation est acceptée
     */
    public boolean isAccepted() {
        return "accepted".equalsIgnoreCase(statut);
    }

    /**
     * Vérifier si la relation est en attente
     */
    public boolean isPending() {
        return "pending".equalsIgnoreCase(statut);
    }
}