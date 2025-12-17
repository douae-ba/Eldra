package com.example.eldra.data.model;

import com.google.firebase.Timestamp;

public class NotificationDoseManquee {
    private String notificationId;
    private String supervisorId;
    private String patientId;
    private String patientNom;
    private String medicamentId;
    private String medicamentNom;
    private String heurePrevu;
    private Timestamp dateManquee;
    private boolean envoyee;
    private Timestamp dateEnvoi;

    public NotificationDoseManquee() {
        // Constructeur vide requis pour Firebase
    }

    public NotificationDoseManquee(String supervisorId, String patientId, String patientNom,
                                   String medicamentId, String medicamentNom, String heurePrevu) {
        this.notificationId = generateId();
        this.supervisorId = supervisorId;
        this.patientId = patientId;
        this.patientNom = patientNom;
        this.medicamentId = medicamentId;
        this.medicamentNom = medicamentNom;
        this.heurePrevu = heurePrevu;
        this.dateManquee = Timestamp.now();
        this.envoyee = false;
    }

    private String generateId() {
        return System.currentTimeMillis() + "_" + Math.random();
    }

    // Getters et Setters
    public String getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(String notificationId) {
        this.notificationId = notificationId;
    }

    public String getSupervisorId() {
        return supervisorId;
    }

    public void setSupervisorId(String supervisorId) {
        this.supervisorId = supervisorId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getPatientNom() {
        return patientNom;
    }

    public void setPatientNom(String patientNom) {
        this.patientNom = patientNom;
    }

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

    public String getHeurePrevu() {
        return heurePrevu;
    }

    public void setHeurePrevu(String heurePrevu) {
        this.heurePrevu = heurePrevu;
    }

    public Timestamp getDateManquee() {
        return dateManquee;
    }

    public void setDateManquee(Timestamp dateManquee) {
        this.dateManquee = dateManquee;
    }

    public boolean isEnvoyee() {
        return envoyee;
    }

    public void setEnvoyee(boolean envoyee) {
        this.envoyee = envoyee;
    }

    public Timestamp getDateEnvoi() {
        return dateEnvoi;
    }

    public void setDateEnvoi(Timestamp dateEnvoi) {
        this.dateEnvoi = dateEnvoi;
    }
}