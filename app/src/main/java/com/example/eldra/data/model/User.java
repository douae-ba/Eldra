package com.example.eldra.data.model;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.google.firebase.firestore.Exclude;

@Entity(tableName = "users")
public class User {

    // Clé Primaire : L'ID unique fourni par Firebase Authentication
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "userId")
    public String userId;

    @ColumnInfo(name = "firstName")
    public String firstName;

    @ColumnInfo(name = "lastName")
    public String lastName;

    @ColumnInfo(name = "email")
    public String email;

    // Rôle : "CARE_RECIPIENT" ou "SUPERVISOR" (votre version)
    // Peut aussi être "ROLE_PATIENT" ou "ROLE_AIDANT" (version amie)
    @ColumnInfo(name = "role")
    public String role;

    @Exclude  // Ne pas sauvegarder le password dans Firestore
    @ColumnInfo(name = "password")
    public String password;

    // Champs géolocalisation (Peuvent être null si pas encore définis)
    public Double derniereLatitude;
    public Double derniereLongitude;
    public Long derniereLocalisationMiseAJour;

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEURS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Constructeur vide requis par Room et Firebase
     */
    public User() {}

    /**
     * Constructeur complet
     */
    public User(String userId, String firstName, String lastName, String email, String role, String password) {
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = role;
        this.password = password;
    }

    // ═══════════════════════════════════════════════════════════════
    // GETTERS ET SETTERS
    // ═══════════════════════════════════════════════════════════════

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    /**
     * Retourne le nom complet formaté
     * Utilisé dans PeopleCareActivity
     */
    public String getName() {
        if (firstName != null && lastName != null) {
            return firstName + " " + lastName;
        } else if (firstName != null) {
            return firstName;
        } else if (lastName != null) {
            return lastName;
        } else {
            return email != null ? email.split("@")[0] : "Utilisateur";
        }
    }

    /**
     * Permet de définir le nom complet (split en firstName et lastName)
     */
    public void setName(String name) {
        if (name != null && name.contains(" ")) {
            String[] parts = name.split(" ", 2);
            this.firstName = parts[0];
            this.lastName = parts[1];
        } else {
            this.firstName = name;
            this.lastName = "";
        }
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}