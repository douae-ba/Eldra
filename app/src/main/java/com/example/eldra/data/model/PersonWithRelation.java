package com.example.eldra.data.model;

/**
 * Classe qui représente une personne supervisée avec sa relation
 * Combine les données de User + RelationSoin
 */
public class PersonWithRelation {

    // Informations de la personne
    public String userId;           // ID de la personne supervisée
    public String firstName;        // Prénom
    public String lastName;         // Nom
    public String email;            // Email

    // Informations de la relation
    public String relationId;       // ID du document relation_soin dans Firebase
    public String nomRelation;      // Ex: "Mother", "Father", "Aunt"
    public String statut;           // "pending" ou "accepted"

    // Flag spécial pour "Me"
    public boolean isMe;            // true si c'est le superviseur lui-même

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
        return firstName + " " + lastName;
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