package com.example.eldra.data.model;

public class MedicationBilan {
    private String medicamentId;
    private String medicamentNom;
    private int totalPrisesAttendues;  // Nombre total de prises prévues
    private int prisesPrises;          // Nombre de prises effectuées
    private double compliancePercentage; // Pourcentage de compliance

    public MedicationBilan() {
        // Constructeur vide requis pour Firebase
    }

    public MedicationBilan(String medicamentId, String medicamentNom, int totalPrisesAttendues, int prisesPrises) {
        this.medicamentId = medicamentId;
        this.medicamentNom = medicamentNom;
        this.totalPrisesAttendues = totalPrisesAttendues;
        this.prisesPrises = prisesPrises;
        this.compliancePercentage = calculateCompliance();
    }

    private double calculateCompliance() {
        if (totalPrisesAttendues == 0) {
            return 0.0;
        }
        return (prisesPrises * 100.0) / totalPrisesAttendues;
    }

    // Getters et Setters
    public String getMedicamentId() {
        return medicamentId;
    }

    public void setMedicamentId(String medicamentId) {
        this.medicamentId = medicamentId;
    }

    public String getMedicamentNom() {
        return medicamentNom;
    }

    public void setMedicamentNom(String medicamentNom) {
        this.medicamentNom = medicamentNom;
    }

    public int getTotalPrisesAttendues() {
        return totalPrisesAttendues;
    }

    public void setTotalPrisesAttendues(int totalPrisesAttendues) {
        this.totalPrisesAttendues = totalPrisesAttendues;
        this.compliancePercentage = calculateCompliance();
    }

    public int getPrisesPrises() {
        return prisesPrises;
    }

    public void setPrisesPrises(int prisesPrises) {
        this.prisesPrises = prisesPrises;
        this.compliancePercentage = calculateCompliance();
    }

    public double getCompliancePercentage() {
        return compliancePercentage;
    }

    public String getComplianceColor() {
        if (compliancePercentage >= 75) {
            return "#71adb2"; // primary_teal (bon)
        } else if (compliancePercentage >= 50) {
            return "#FFA726"; // orange (moyen)
        } else {
            return "#EF5350"; // rouge (mauvais)
        }
    }
}