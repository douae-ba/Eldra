package com.example.eldra.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.example.eldra.data.datasource.room.HistoriquePriseDAO;
import com.example.eldra.data.datasource.room.MedicamentPatientDAO;
import com.example.eldra.data.datasource.room.MedicamentsDAO;
import com.example.eldra.data.datasource.room.RelationSoinDAO;
import com.example.eldra.data.datasource.room.UserDAO;
import com.example.eldra.data.model.HistoriquePrise;
import com.example.eldra.data.model.MedicamentPatient;
import com.example.eldra.data.model.Medicaments;
import com.example.eldra.data.model.RelationSoin;
import com.example.eldra.data.model.User;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

// 1. C'est ici qu'on "rassemble" toutes les classes créées précédemment
@Database(entities = {
        User.class,
        RelationSoin.class,
        Medicaments.class,
        MedicamentPatient.class,
        HistoriquePrise.class
},
        version = 1,
        exportSchema = false)
@TypeConverters({Converters.class})

public abstract class AppDatabase extends RoomDatabase {
    public static final Executor databaseWriteExecutor = Executors.newSingleThreadExecutor();


    // 2. On liste les DAOs (les accès aux tables)
    public abstract UserDAO userDao();
     public abstract MedicamentsDAO medicamentDao();
    public abstract RelationSoinDAO relationSoinDao();
    public abstract MedicamentPatientDAO medicamentPatientDao();
    public abstract HistoriquePriseDAO historiquePriseDao();



    // 3. LE SINGLETON (Pour empêcher d'ouvrir la base 2 fois en même temps)
    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "eldra_database_local") // Nom du fichier .db
                            .fallbackToDestructiveMigration() // Si on change la structure, on efface tout (bien pour le dev)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

}