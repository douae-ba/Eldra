package com.example.eldra.data.model;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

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

    // Rôle : "CARE_RECIPIENT" ou "SUPERVISOR"
    @ColumnInfo(name = "role")
    public String role;

    @ColumnInfo(name = "password")
    public String password;

    // Champs géolocalisation (Peuvent être null si pas encore définis)
    public Double derniereLatitude;
    public Double derniereLongitude;
    public Long derniereLocalisationMiseAJour;

    // Constructeur vide requis par Room
    public User() {}

    public User(String userId,String firstName, String lastName, String email, String role, String password){
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = role;
        this.password = password;
    }

}
