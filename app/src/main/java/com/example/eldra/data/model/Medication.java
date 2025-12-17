package com.example.eldra.data.model;

import java.util.List;

/**
 * Modèle représentant un médicament complet avec toutes ses informations
 * Combine les données de Medicaments + medicament_patient
 */
public class Medication {

    // ═══════════════════════════════════════════════════════════════
    // CHAMPS PROVENANT DE LA COLLECTION "Medicaments"
    // ═══════════════════════════════════════════════════════════════

    private String medicamentId;        // Ex: "1"
    private String nom;                 // Ex: "Doliprane"
    private String description;         // Ex: "Antidouleur et antipyrétique"
    private String dosage;             // Ex: "500 mg"
    private String imageUrl;           // Ex: "https://via.placeholder.com/150"

    // ═══════════════════════════════════════════════════════════════
    // CHAMPS PROVENANT DE LA COLLECTION "medicament_patient"
    // ═══════════════════════════════════════════════════════════════

    private String medicamentPatientId; // ID du document dans medicament_patient
    private String patientId;          // Ex: "UID_001"
    private List<String> heuresDePrise; // Ex: ["08:00", "20:00"]
    private int stock;                 // Ex: 30 (nombre de comprimés)

    // ═══════════════════════════════════════════════════════════════
    // CHAMPS CALCULÉS (générés automatiquement)
    // ═══════════════════════════════════════════════════════════════

    private String frequence;          // Ex: "2 fois par jour"
    private int joursRestants;         // Calculé à partir du stock

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEURS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Constructeur vide requis pour Firebase
     * Firebase a besoin d'un constructeur vide pour désérialiser les données
     */
    public Medication() {
        // Vide intentionnellement
    }

    /**
     * Constructeur complet pour créer un médicament
     */
    public Medication(String medicamentId, String nom, String description, String dosage,
                      String imageUrl, String patientId, List<String> heuresDePrise, int stock) {
        this.medicamentId = medicamentId;
        this.nom = nom;
        this.description = description;
        this.dosage = dosage;
        this.imageUrl = imageUrl;
        this.patientId = patientId;
        this.heuresDePrise = heuresDePrise;
        this.stock = stock;

        // Calculer automatiquement la fréquence et les jours restants
        calculerFrequence();
        calculerJoursRestants();
    }

    // ═══════════════════════════════════════════════════════════════
    // GETTERS ET SETTERS
    // ═══════════════════════════════════════════════════════════════

    public String getMedicamentId() {
        return medicamentId;
    }

    public void setMedicamentId(String medicamentId) {
        this.medicamentId = medicamentId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getMedicamentPatientId() {
        return medicamentPatientId;
    }

    public void setMedicamentPatientId(String medicamentPatientId) {
        this.medicamentPatientId = medicamentPatientId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public List<String> getHeuresDePrise() {
        return heuresDePrise;
    }

    public void setHeuresDePrise(List<String> heuresDePrise) {
        this.heuresDePrise = heuresDePrise;
        // Recalculer la fréquence si les heures changent
        calculerFrequence();
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
        // Recalculer les jours restants si le stock change
        calculerJoursRestants();
    }

    public String getFrequence() {
        return frequence;
    }

    public int getJoursRestants() {
        return joursRestants;
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODES UTILITAIRES
    // ═══════════════════════════════════════════════════════════════

    /**
     * Calculer la fréquence de prise en texte lisible
     * Ex: ["08:00", "20:00"] → "2 fois par jour"
     */
    private void calculerFrequence() {
        if (heuresDePrise == null || heuresDePrise.isEmpty()) {
            frequence = "Non défini";
            return;
        }

        int foisParJour = heuresDePrise.size();

        switch (foisParJour) {
            case 1:
                frequence = "1 fois par jour";
                break;
            case 2:
                frequence = "2 fois par jour";
                break;
            case 3:
                frequence = "3 fois par jour";
                break;
            default:
                frequence = foisParJour + " fois par jour";
                break;
        }
    }

    /**
     * Calculer le nombre de jours restants
     * Formule : stock / nombre de prises par jour
     * Ex: 30 comprimés / 2 prises par jour = 15 jours
     */
    private void calculerJoursRestants() {
        if (heuresDePrise == null || heuresDePrise.isEmpty() || stock <= 0) {
            joursRestants = 0;
            return;
        }

        int prisesParJour = heuresDePrise.size();
        joursRestants = stock / prisesParJour;
    }

    /**
     * Vérifie si le stock est faible (moins de 3 jours)
     * Utilisé pour afficher un avertissement en rouge
     */
    public boolean isStockFaible() {
        return joursRestants < 3;
    }

    /**
     * Obtenir le texte formaté du stock pour l'affichage
     * Ex: "Stock : 30 comprimés (15 jours restants)"
     */
    public String getStockFormate() {
        return "Stock : " + stock + " comprimés (" + joursRestants + " jours restants)";
    }

    /**
     * Obtenir les heures de prise formatées pour l'affichage
     * Ex: ["08:00", "20:00"] → "08:00, 20:00"
     */
    public String getHeuresFormatees() {
        if (heuresDePrise == null || heuresDePrise.isEmpty()) {
            return "";
        }
        return String.join(", ", heuresDePrise);
    }
}