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

/**
 * Base de données Room principale de l'application
 *
 * Contient toutes les tables (entities) et DAOs
 */
@Database(
        entities = {
                User.class,
                RelationSoin.class,
                Medicaments.class,
                MedicamentPatient.class,
                HistoriquePrise.class
        },
        version = 2,  // ✅ GARDER version 2 (vous avez changé de long à String)
        exportSchema = false
)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    // ═══════════════════════════════════════════════════════════════
    // EXECUTOR PARTAGÉ POUR OPÉRATIONS ASYNCHRONES
    // ═══════════════════════════════════════════════════════════════

    /**
     * Executor pour les opérations d'écriture en base de données
     *
     * UTILITÉ :
     * - Évite de bloquer le thread principal (UI)
     * - Thread pool partagé pour toutes les opérations DB
     * - Meilleure performance qu'un nouveau thread à chaque fois
     *
     * USAGE EXEMPLE :
     * AppDatabase.databaseWriteExecutor.execute(() -> {
     *     userDao().insert(user);
     * });
     */
    public static final Executor databaseWriteExecutor = Executors.newSingleThreadExecutor();

    // ═══════════════════════════════════════════════════════════════
    // DAOs (Data Access Objects)
    // ═══════════════════════════════════════════════════════════════

    public abstract UserDAO userDao();
    public abstract MedicamentsDAO medicamentDao();
    public abstract RelationSoinDAO relationSoinDao();
    public abstract MedicamentPatientDAO medicamentPatientDao();
    public abstract HistoriquePriseDAO historiquePriseDao();

    // ═══════════════════════════════════════════════════════════════
    // SINGLETON PATTERN
    // ═══════════════════════════════════════════════════════════════

    private static volatile AppDatabase INSTANCE;

    /**
     * Obtenir l'instance unique de la base de données
     *
     * PATTERN SINGLETON :
     * - Garantit qu'une seule instance existe
     * - Thread-safe (synchronized)
     * - Lazy initialization (créée seulement quand nécessaire)
     */
    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "eldra_database_local"
                            )
                            .fallbackToDestructiveMigration()  // ⚠️ Efface et recrée si structure change
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}