package com.example.eldra.data.model;

import java.util.List;

public class MedicationWithDetails {


    // depuis Medicaments
    public final String medicamentId;
    public final String nom;
    public final String imageURL;
    public final String dosage;

    // depuis MedicamentPatient
    public final int stock;
    public final List<String> heuresDePrise;

    public MedicationWithDetails(String medicamentId,String name,String imageURL,String dosage,int stock,List<String> heuresDePrise){
        this.medicamentId=medicamentId;
        this.nom=name;
        this.imageURL=imageURL;
        this.dosage=dosage;
        this.stock=stock;
        this.heuresDePrise=heuresDePrise;
    }

}
