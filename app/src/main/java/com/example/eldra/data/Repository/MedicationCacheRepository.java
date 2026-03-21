package com.example.eldra.data.Repository;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

import com.example.eldra.data.AppDatabase;
import com.example.eldra.data.datasource.room.HistoriquePriseDAO;
import com.example.eldra.data.datasource.room.MedicamentPatientDAO;
import com.example.eldra.data.datasource.room.MedicamentsDAO;
import com.example.eldra.data.model.HistoriquePrise;
import com.example.eldra.data.model.Medication;
import com.example.eldra.data.model.MedicamentPatient;
import com.example.eldra.data.model.Medicaments;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository HYBRIDE Firebase + Room
 *
 * STRATÉGIE :
 * - Avec internet → Charge depuis Firebase + Sauvegarde dans Room (cache)
 * - Sans internet → Charge depuis Room (cache local)
 *
 * ✅ VERSION CORRIGÉE : Utilise String pour les IDs (compatible Firebase)
 */
public class MedicationCacheRepository {

    // ═══════════════════════════════════════════════════════════════
    // CONSTANTES
    // ═══════════════════════════════════════════════════════════════

    private static final String TAG = "MedicationCacheRepo";

    // ═══════════════════════════════════════════════════════════════
    // COMPOSANTS
    // ═══════════════════════════════════════════════════════════════

    private final Context context;
    private final FirebaseFirestore firestore;

    // DAOs Room
    private final MedicamentsDAO medicamentsDAO;
    private final MedicamentPatientDAO medicamentPatientDAO;
    private final HistoriquePriseDAO historiquePriseDAO;

    // Thread pool pour les opérations Room (background)
    private final ExecutorService executorService;

    // ═══════════════════════════════════════════════════════════════
    // INTERFACES CALLBACK
    // ═══════════════════════════════════════════════════════════════

    public interface OnMedicationsLoadedListener {
        void onSuccess(List<Medication> medications);
        void onError(String error);
    }

    public interface OnMedicationTakenListener {
        void onSuccess();
        void onError(String error);
    }

    // ═══════════════════════════════════════════════════════════════
    // CONSTRUCTEUR
    // ═══════════════════════════════════════════════════════════════

    public MedicationCacheRepository(Context context) {
        this.context = context;
        this.firestore = FirebaseFirestore.getInstance();

        // Initialiser les DAOs Room
        AppDatabase db = AppDatabase.getDatabase(context);
        this.medicamentsDAO = db.medicamentDao();
        this.medicamentPatientDAO = db.medicamentPatientDao();
        this.historiquePriseDAO = db.historiquePriseDao();

        // Thread pool pour Room
        this.executorService = Executors.newSingleThreadExecutor();
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODE PRINCIPALE : CHARGER LES MÉDICAMENTS
    // ═══════════════════════════════════════════════════════════════

    /**
     * Charger les médicaments du jour pour un patient
     *
     * LOGIQUE :
     * 1. Vérifier la connexion internet
     * 2. Si internet → Charger depuis Firebase + Sauvegarder dans Room
     * 3. Si pas internet → Charger depuis Room
     *
     * @param userId ID de l'utilisateur
     * @param listener Callback pour retourner les résultats
     */
    public void getMedicamentsDuJourPourPatient(String userId, OnMedicationsLoadedListener listener) {
        Log.d(TAG, "📥 Chargement des médicaments pour: " + userId);

        // Vérifier la connexion internet
        if (isInternetAvailable()) {
            Log.d(TAG, "🌐 Internet disponible → Chargement depuis Firebase");
            chargerDepuisFirebaseEtCacher(userId, listener);
        } else {
            Log.d(TAG, "📴 Pas d'internet → Chargement depuis cache Room");
            chargerDepuisRoom(userId, listener);
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // CHARGEMENT DEPUIS FIREBASE (avec mise en cache)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Charger depuis Firebase et sauvegarder dans Room
     * ✅ Version String ID
     */
    private void chargerDepuisFirebaseEtCacher(String userId, OnMedicationsLoadedListener listener) {
        Log.d(TAG, "🔥 Requête Firebase pour patientId: " + userId);

        firestore.collection("medicament_patient")
                .whereEqualTo("patientId", userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    Log.d(TAG, "📦 Documents reçus de medicament_patient: " + querySnapshot.size());

                    if (querySnapshot.isEmpty()) {
                        Log.d(TAG, "📭 Aucun médicament trouvé dans Firebase");
                        listener.onSuccess(new ArrayList<>());
                        return;
                    }

                    List<Medication> medications = new ArrayList<>();
                    int totalDocs = querySnapshot.size();
                    final int[] processedCount = {0};

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String medicamentPatientId = doc.getId();
                        String patientId = doc.getString("patientId");
                        String medicamentId = doc.getString("medicamentId");
                        Long stockLong = doc.getLong("stock");
                        int stock = (stockLong != null) ? stockLong.intValue() : 0;
                        List<String> heuresDePrise = (List<String>) doc.get("heuresDePrise");

                        Log.d(TAG, "📄 Document trouvé: medicamentId=" + medicamentId + ", stock=" + stock);

                        if (medicamentId != null && !medicamentId.isEmpty()) {
                            // ✅ Recherche par whereEqualTo au lieu de document()
                            firestore.collection("Medicaments")
                                    .whereEqualTo("medicamentId", medicamentId)
                                    .limit(1)
                                    .get()
                                    .addOnSuccessListener(medSnapshot -> {
                                        if (!medSnapshot.isEmpty()) {
                                            DocumentSnapshot medicamentDoc = medSnapshot.getDocuments().get(0);

                                            String nom = medicamentDoc.getString("nom");
                                            String description = medicamentDoc.getString("description");
                                            String dosage = medicamentDoc.getString("dosage");
                                            String imageUrl = medicamentDoc.getString("imageUrl");

                                            Log.d(TAG, "💊 Détails médicament récupérés: " + nom);

                                            // Créer l'objet Medication
                                            Medication medication = new Medication(
                                                    medicamentId,
                                                    nom,
                                                    description,
                                                    dosage,
                                                    imageUrl,
                                                    patientId,
                                                    heuresDePrise,
                                                    stock
                                            );
                                            medication.setMedicamentPatientId(medicamentPatientId);

                                            medications.add(medication);

                                            // ✅ Sauvegarder dans Room
                                            sauvegarderDansRoom(medication);

                                        } else {
                                            Log.w(TAG, "⚠️ Médicament non trouvé avec ID: " + medicamentId);
                                        }

                                        processedCount[0]++;
                                        if (processedCount[0] == totalDocs) {
                                            Log.d(TAG, "✅ Tous les médicaments chargés: " + medications.size());
                                            listener.onSuccess(medications);
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "❌ Erreur chargement détails médicament: " + medicamentId, e);
                                        processedCount[0]++;
                                        if (processedCount[0] == totalDocs) {
                                            listener.onSuccess(medications);
                                        }
                                    });
                        } else {
                            Log.w(TAG, "⚠️ medicamentId null ou vide dans le document");
                            processedCount[0]++;
                            if (processedCount[0] == totalDocs) {
                                listener.onSuccess(medications);
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur Firebase, tentative de chargement depuis Room", e);
                    chargerDepuisRoom(userId, listener);
                });
    }

    // ═══════════════════════════════════════════════════════════════
    // SAUVEGARDE DANS ROOM (cache)
    // ═══════════════════════════════════════════════════════════════

    /**
     * ✅ VERSION STRING : Sauvegarde dans Room avec IDs String
     */
    private void sauvegarderDansRoom(Medication medication) {
        executorService.execute(() -> {
            try {
                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "💾 DÉBUT SAUVEGARDE ROOM");
                Log.d(TAG, "Médicament ID: " + medication.getMedicamentId());
                Log.d(TAG, "Nom: " + medication.getNom());
                Log.d(TAG, "Stock: " + medication.getStock());

                // ✅ Sauvegarder dans la table medicaments avec String ID
                Medicaments medicamentEntity = new Medicaments(
                        medication.getMedicamentId(),  // ✅ String directement
                        medication.getNom(),
                        medication.getImageUrl(),
                        medication.getDescription(),
                        medication.getDosage()
                );

                medicamentsDAO.insert(medicamentEntity);
                Log.d(TAG, "✅ Médicament sauvegardé dans table 'medicaments'");

                // ✅ Sauvegarder dans la table medicament_patient
                MedicamentPatient mp = new MedicamentPatient(
                        medication.getPatientId(),
                        medication.getMedicamentId(),  // ✅ String directement
                        medication.getStock(),
                        medication.getHeuresDePrise()  // ✅ List<String> directement
                );

                medicamentPatientDAO.insert(mp);
                Log.d(TAG, "✅ Association patient-médicament sauvegardée");

                // Vérifier que la sauvegarde a réussi
                Medicaments saved = medicamentsDAO.getMedicamentById(medication.getMedicamentId());
                if (saved != null) {
                    Log.d(TAG, "✅ VÉRIFICATION OK : Médicament trouvé dans Room");
                    Log.d(TAG, "   Nom vérifié: " + saved.getNom());
                } else {
                    Log.e(TAG, "❌ VÉRIFICATION ÉCHEC : Médicament non trouvé après sauvegarde");
                }

                Log.d(TAG, "💾 FIN SAUVEGARDE ROOM");
                Log.d(TAG, "═══════════════════════════════════════");

            } catch (Exception e) {
                Log.e(TAG, "❌ ERREUR SAUVEGARDE ROOM: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // CHARGEMENT DEPUIS ROOM (mode hors ligne)
    // ═══════════════════════════════════════════════════════════════

    /**
     * ✅ VERSION STRING : Charger depuis Room avec IDs String
     */
    private void chargerDepuisRoom(String userId, OnMedicationsLoadedListener listener) {
        executorService.execute(() -> {
            try {
                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "🔍 DEBUG CHARGEMENT ROOM");
                Log.d(TAG, "📂 Lecture depuis Room pour userId: " + userId);

                // ÉTAPE 1 : Récupérer les associations patient-médicament
                List<MedicamentPatient> medicamentPatients = medicamentPatientDAO.getMedicamentsForPatient(userId);

                Log.d(TAG, "📊 Nombre d'associations trouvées: " + medicamentPatients.size());

                if (medicamentPatients.isEmpty()) {
                    Log.d(TAG, "❌ Aucune association patient-médicament trouvée");
                    listener.onSuccess(new ArrayList<>());
                    return;
                }

                // ÉTAPE 2 : Charger les détails de chaque médicament
                List<Medication> medications = new ArrayList<>();

                for (MedicamentPatient mp : medicamentPatients) {
                    Log.d(TAG, "🔎 Recherche médicament: " + mp.medicamentId);

                    // ✅ Récupérer avec String ID
                    Medicaments medicament = medicamentsDAO.getMedicamentById(mp.medicamentId);

                    if (medicament != null) {
                        Log.d(TAG, "   ✅ Médicament trouvé: " + medicament.getNom());

                        // Créer l'objet Medication
                        Medication medication = new Medication(
                                medicament.getMedicamentId(),
                                medicament.getNom(),
                                medicament.getDescription(),
                                medicament.getDosage(),
                                medicament.getImageUrl(),
                                mp.patientId,
                                mp.heuresDePrise,  // ✅ Déjà List<String>
                                mp.stock
                        );

                        medications.add(medication);
                        Log.d(TAG, "   💊 Médicament ajouté: " + medicament.getNom() + " (stock: " + mp.stock + ")");

                    } else {
                        Log.e(TAG, "   ❌ Médicament NON trouvé avec ID: " + mp.medicamentId);
                    }
                }

                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "📊 RÉSUMÉ: " + medications.size() + " médicaments chargés");
                Log.d(TAG, "═══════════════════════════════════════");

                listener.onSuccess(medications);

            } catch (Exception e) {
                Log.e(TAG, "❌ ERREUR CRITIQUE lors du chargement Room", e);
                e.printStackTrace();
                listener.onError("Erreur de lecture du cache local: " + e.getMessage());
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // ENREGISTRER LA PRISE D'UN MÉDICAMENT
    // ═══════════════════════════════════════════════════════════════

    /**
     * ✅ VERSION STRING : Enregistrer la prise avec String ID
     */
    public void enregistrerPriseMedicament(Medication medication, OnMedicationTakenListener listener) {
        Log.d(TAG, "💊 Enregistrement de la prise: " + medication.getNom());

        String priseId = genererPriseId();
        long timestampActuel = System.currentTimeMillis();

        // Créer le document pour Firebase
        Map<String, Object> priseData = new HashMap<>();
        priseData.put("priseId", priseId);
        priseData.put("medicamentId", medication.getMedicamentId());
        priseData.put("patientId", medication.getPatientId());
        priseData.put("heureReelle", timestampActuel);
        priseData.put("statut", "PRIS");

        // Si internet disponible, sauvegarder dans Firebase
        if (isInternetAvailable()) {
            firestore.collection("historique_prise")
                    .document(priseId)
                    .set(priseData)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "✅ Prise enregistrée dans Firebase");
                        decrementerStockFirebase(medication, listener);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "❌ Erreur Firebase, sauvegarde locale uniquement", e);
                        sauvegarderPriseLocalement(medication, priseId, timestampActuel);
                        decrementerStockRoom(medication);
                        listener.onSuccess();
                    });
        } else {
            Log.d(TAG, "📴 Pas d'internet, sauvegarde locale uniquement");
            sauvegarderPriseLocalement(medication, priseId, timestampActuel);
            decrementerStockRoom(medication);
            listener.onSuccess();
        }
    }

    /**
     * ✅ VERSION STRING : Sauvegarder la prise dans Room
     */
    private void sauvegarderPriseLocalement(Medication medication, String priseId, long timestamp) {
        executorService.execute(() -> {
            try {
                HistoriquePrise prise = new HistoriquePrise(
                        medication.getMedicamentId(),  // ✅ String directement
                        medication.getPatientId(),
                        timestamp,
                        timestamp,
                        "PRIS"
                );

                historiquePriseDAO.insert(prise);
                Log.d(TAG, "💾 Prise sauvegardée dans Room");
            } catch (Exception e) {
                Log.e(TAG, "❌ Erreur sauvegarde prise Room", e);
            }
        });
    }

    /**
     * Décrémenter le stock dans Firebase
     */
    private void decrementerStockFirebase(Medication medication, OnMedicationTakenListener listener) {
        if (medication.getMedicamentPatientId() == null) {
            Log.e(TAG, "❌ medicamentPatientId null");
            listener.onError("Erreur: ID du médicament manquant");
            return;
        }

        firestore.collection("medicament_patient")
                .document(medication.getMedicamentPatientId())
                .update("stock", medication.getStock() - 1)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Stock décrémenté dans Firebase");
                    decrementerStockRoom(medication);
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur décrémentation Firebase", e);
                    decrementerStockRoom(medication);
                    listener.onSuccess();
                });
    }

    /**
     * ✅ VERSION STRING : Décrémenter le stock dans Room
     */
    private void decrementerStockRoom(Medication medication) {
        executorService.execute(() -> {
            try {
                List<MedicamentPatient> mps = medicamentPatientDAO.getMedicamentsForPatient(medication.getPatientId());

                for (MedicamentPatient mp : mps) {
                    if (mp.medicamentId.equals(medication.getMedicamentId())) {  // ✅ String comparison
                        mp.stock = mp.stock - 1;
                        medicamentPatientDAO.update(mp);
                        Log.d(TAG, "💾 Stock décrémenté dans Room: " + mp.stock);
                        break;
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "❌ Erreur décrémentation Room", e);
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // MÉTHODES UTILITAIRES
    // ═══════════════════════════════════════════════════════════════

    /**
     * Vérifier si internet est disponible
     */
    private boolean isInternetAvailable() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
        }
        return false;
    }

    /**
     * Générer un ID unique pour la prise
     */
    private String genererPriseId() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault());
        return "prise_" + sdf.format(new Date());
    }
}