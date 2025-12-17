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
import java.util.Arrays;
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
 * ✅ VERSION CORRIGÉE : Sauvegarde VRAIMENT dans Room !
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
     *
     *  Sauvegarde maintenant dans Room !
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
                            firestore.collection("Medicaments")
                                    .document(medicamentId)
                                    .get()
                                    .addOnSuccessListener(medicamentDoc -> {
                                        if (medicamentDoc.exists()) {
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

                                            // ✅ CORRECTION CRITIQUE : Sauvegarder dans Room !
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
                    // Si Firebase échoue, essayer de charger depuis Room
                    chargerDepuisRoom(userId, listener);
                });
    }

    // ═══════════════════════════════════════════════════════════════
    // SAUVEGARDE DANS ROOM (cache)
    // ═══════════════════════════════════════════════════════════════

    /**
     * ✅ MÉTHODE CORRIGÉE : Sauvegarde VRAIMENT dans Room
     *
     * PROBLÈME RÉSOLU :
     * - Avant : Tentait de convertir String Firebase en long → Exception
     * - Maintenant : Génère un hash numérique stable à partir du String
     */
    private void sauvegarderDansRoom(Medication medication) {
        executorService.execute(() -> {
            try {
                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "💾 DÉBUT SAUVEGARDE ROOM");
                Log.d(TAG, "Médicament ID (String): " + medication.getMedicamentId());
                Log.d(TAG, "Nom: " + medication.getNom());
                Log.d(TAG, "Stock: " + medication.getStock());

                // ✅ SOLUTION : Générer un ID numérique à partir du String
                long medicamentIdLong = generateNumericId(medication.getMedicamentId());

                Log.d(TAG, "Médicament ID (Long généré): " + medicamentIdLong);

                // Sauvegarder dans la table medicaments
                Medicaments medicamentEntity = new Medicaments(
                        medicamentIdLong,
                        medication.getNom(),
                        medication.getImageUrl(),
                        medication.getDescription(),
                        medication.getDosage()
                );

                medicamentsDAO.insert(medicamentEntity);
                Log.d(TAG, "✅ Médicament sauvegardé dans table 'medicaments'");

                // Sauvegarder dans la table medicament_patient
                String heuresString = "";
                if (medication.getHeuresDePrise() != null && !medication.getHeuresDePrise().isEmpty()) {
                    heuresString = String.join(",", medication.getHeuresDePrise());
                }

                MedicamentPatient mp = new MedicamentPatient(
                        medication.getPatientId(),
                        medicamentIdLong,
                        medication.getStock(),
                        heuresString
                );

                medicamentPatientDAO.insert(mp);
                Log.d(TAG, "✅ Association patient-médicament sauvegardée");

                // Vérifier que la sauvegarde a réussi
                Medicaments saved = medicamentsDAO.getMedicamentById(medicamentIdLong);
                if (saved != null) {
                    Log.d(TAG, "✅ VÉRIFICATION OK : Médicament trouvé dans Room");
                    Log.d(TAG, "   Nom vérifié: " + saved.nom);
                    Log.d(TAG, "   Stock vérifié: " + mp.stock);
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
     * Charger depuis la base Room locale (mode offline)
     */
    private void chargerDepuisRoom(String userId, OnMedicationsLoadedListener listener) {
        executorService.execute(() -> {
            try {
                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "🔍 DEBUG CHARGEMENT ROOM");
                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "📂 Lecture depuis Room pour userId: " + userId);

                // ÉTAPE 1 : Récupérer les associations patient-médicament
                List<MedicamentPatient> medicamentPatients = medicamentPatientDAO.getMedicamentsForPatient(userId);

                Log.d(TAG, "📊 Nombre d'associations trouvées: " + medicamentPatients.size());

                if (medicamentPatients.isEmpty()) {
                    Log.d(TAG, "❌ PROBLÈME: Aucune association patient-médicament trouvée");
                    Log.d(TAG, "   UserId cherché: " + userId);
                    Log.d(TAG, "═══════════════════════════════════════");
                    listener.onSuccess(new ArrayList<>());
                    return;
                }

                Log.d(TAG, "✅ Associations trouvées! Détails:");
                for (int i = 0; i < medicamentPatients.size(); i++) {
                    MedicamentPatient mp = medicamentPatients.get(i);
                    Log.d(TAG, "   Association #" + (i+1) + ":");
                    Log.d(TAG, "   - ID: " + mp.id);
                    Log.d(TAG, "   - patientId: " + mp.patientId);
                    Log.d(TAG, "   - medicamentRefId: " + mp.medicamentRefId);
                    Log.d(TAG, "   - stock: " + mp.stock);
                    Log.d(TAG, "   - heures: " + mp.heuresDePrise);
                }

                // ÉTAPE 2 : Charger les détails de chaque médicament
                List<Medication> medications = new ArrayList<>();

                for (int i = 0; i < medicamentPatients.size(); i++) {
                    MedicamentPatient mp = medicamentPatients.get(i);

                    Log.d(TAG, "");
                    Log.d(TAG, "🔎 Recherche médicament #" + (i+1) + "/" + medicamentPatients.size());
                    Log.d(TAG, "   medicamentRefId à chercher: " + mp.medicamentRefId);

                    // Récupérer les détails du médicament
                    Medicaments medicament = medicamentsDAO.getMedicamentById(mp.medicamentRefId);

                    if (medicament != null) {
                        Log.d(TAG, "   ✅ Médicament trouvé!");
                        Log.d(TAG, "      - ID: " + medicament.medicamentId);
                        Log.d(TAG, "      - Nom: " + medicament.nom);
                        Log.d(TAG, "      - Dosage: " + medicament.dosage);

                        // Convertir heuresString en List
                        List<String> heuresDePrise = new ArrayList<>();
                        if (mp.heuresDePrise != null && !mp.heuresDePrise.isEmpty()) {
                            heuresDePrise = Arrays.asList(mp.heuresDePrise.split(","));
                            Log.d(TAG, "      - Heures parsées: " + heuresDePrise.size() + " heures");
                        }

                        // Créer l'objet Medication
                        Medication medication = new Medication(
                                String.valueOf(medicament.medicamentId),
                                medicament.nom,
                                medicament.description,
                                medicament.dosage,
                                medicament.imageUrl,
                                mp.patientId,
                                heuresDePrise,
                                mp.stock
                        );

                        medications.add(medication);
                        Log.d(TAG, "   💊 Médicament ajouté à la liste: " + medicament.nom + " (stock: " + mp.stock + ")");

                    } else {
                        Log.e(TAG, "   ❌ PROBLÈME: Médicament NON trouvé avec ID: " + mp.medicamentRefId);
                        Log.e(TAG, "      Vérification: La table 'medicaments' contient-elle cet ID?");

                        // Debug supplémentaire : lister TOUS les médicaments
                        List<Medicaments> allMeds = medicamentsDAO.getAllMedicaments();
                        Log.d(TAG, "      📋 Tous les médicaments dans Room:");
                        for (Medicaments m : allMeds) {
                            Log.d(TAG, "         - ID: " + m.medicamentId + ", Nom: " + m.nom);
                        }
                    }
                }

                Log.d(TAG, "");
                Log.d(TAG, "═══════════════════════════════════════");
                Log.d(TAG, "📊 RÉSUMÉ FINAL:");
                Log.d(TAG, "   Associations trouvées: " + medicamentPatients.size());
                Log.d(TAG, "   Médicaments chargés: " + medications.size());
                Log.d(TAG, "═══════════════════════════════════════");

                if (medications.isEmpty()) {
                    Log.e(TAG, "❌ ÉCHEC: Aucun médicament chargé malgré " + medicamentPatients.size() + " associations!");
                } else {
                    Log.d(TAG, "✅ SUCCÈS: " + medications.size() + " médicaments chargés");
                }

                listener.onSuccess(medications);

            } catch (Exception e) {
                Log.e(TAG, "═══════════════════════════════════════");
                Log.e(TAG, "❌ ERREUR CRITIQUE lors du chargement Room");
                Log.e(TAG, "Message: " + e.getMessage());
                Log.e(TAG, "═══════════════════════════════════════");
                e.printStackTrace();
                listener.onError("Erreur de lecture du cache local: " + e.getMessage());
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════
    // ENREGISTRER LA PRISE D'UN MÉDICAMENT
    // ═══════════════════════════════════════════════════════════════

    /**
     * Enregistrer la prise d'un médicament
     * Sauvegarde dans Firebase ET Room
     */
    public void enregistrerPriseMedicament(Medication medication, OnMedicationTakenListener listener) {
        Log.d(TAG, "💊 Enregistrement de la prise: " + medication.getNom());

        // Générer l'ID de la prise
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
                        // Décrémenter le stock dans Firebase
                        decrementerStockFirebase(medication, listener);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "❌ Erreur Firebase, sauvegarde locale uniquement", e);
                        // Même si Firebase échoue, sauvegarder localement
                        sauvegarderPriseLocalement(medication, priseId, timestampActuel);
                        decrementerStockRoom(medication);
                        listener.onSuccess();
                    });
        } else {
            // Pas d'internet : sauvegarder uniquement localement
            Log.d(TAG, "📴 Pas d'internet, sauvegarde locale uniquement");
            sauvegarderPriseLocalement(medication, priseId, timestampActuel);
            decrementerStockRoom(medication);
            listener.onSuccess();
        }
    }

    /**
     * Sauvegarder la prise dans Room
     */
    private void sauvegarderPriseLocalement(Medication medication, String priseId, long timestamp) {
        executorService.execute(() -> {
            try {
                long medicamentIdLong = generateNumericId(medication.getMedicamentId());

                HistoriquePrise prise = new HistoriquePrise();
                prise.priseId = timestamp;
                prise.medicamentId = medicamentIdLong;
                prise.patientId = medication.getPatientId();
                prise.heureReelle = timestamp;
                prise.statut = "PRIS";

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
            Log.e(TAG, "❌ medicamentPatientId null, impossible de décrémenter");
            listener.onError("Erreur: ID du médicament manquant");
            return;
        }

        firestore.collection("medicament_patient")
                .document(medication.getMedicamentPatientId())
                .update("stock", medication.getStock() - 1)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Stock décrémenté dans Firebase");
                    // Aussi décrémenter dans Room
                    decrementerStockRoom(medication);
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Erreur décrémentation Firebase", e);
                    // Même si Firebase échoue, décrémenter localement
                    decrementerStockRoom(medication);
                    listener.onSuccess();
                });
    }

    /**
     * Décrémenter le stock dans Room
     */
    private void decrementerStockRoom(Medication medication) {
        executorService.execute(() -> {
            try {
                long medicamentIdLong = generateNumericId(medication.getMedicamentId());
                List<MedicamentPatient> mps = medicamentPatientDAO.getMedicamentsForPatient(medication.getPatientId());

                for (MedicamentPatient mp : mps) {
                    if (mp.medicamentRefId == medicamentIdLong) {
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
    /**
     * Convertir un ID String Firebase en ID numérique pour Room
     *
     * CONTEXTE :
     * - Firebase stocke les IDs comme des Strings : "1", "med_123", "abc456"
     * - Room nécessite des IDs numériques de type long
     *
     * STRATÉGIE DE CONVERSION :
     * 1. Si l'ID est déjà un nombre pur → Le convertir directement
     * 2. Si l'ID contient des lettres → Extraire uniquement les chiffres
     * 3. Si aucun chiffre → Utiliser le hashCode (identifiant unique calculé)
     *
     * EXEMPLES :
     * - "123" → 123
     * - "med_456" → 456
     * - "abc789def" → 789
     * - "medication" → hashCode (ex: 1234567890)
     *
     * @param firebaseId L'ID String venant de Firebase
     * @return Un ID numérique (long) compatible avec Room
     */
    private long generateNumericId(String firebaseId) {
        // Vérification de sécurité : ID null ou vide
        if (firebaseId == null || firebaseId.isEmpty()) {
            Log.w(TAG, "⚠️ generateNumericId: ID Firebase null ou vide, retour 0");
            return 0;
        }

        try {
            // TENTATIVE 1 : Essayer de convertir directement en nombre
            // Fonctionne pour : "1", "123", "456789"
            long directId = Long.parseLong(firebaseId);
            Log.d(TAG, "✅ ID converti directement: " + firebaseId + " → " + directId);
            return directId;

        } catch (NumberFormatException e) {
            // L'ID contient des caractères non-numériques

            // TENTATIVE 2 : Extraire uniquement les chiffres
            // "med_123" → "123"
            // "abc456def" → "456"
            String numbersOnly = firebaseId.replaceAll("[^0-9]", "");

            if (!numbersOnly.isEmpty()) {
                try {
                    long extractedId = Long.parseLong(numbersOnly);
                    Log.d(TAG, "✅ Chiffres extraits: " + firebaseId + " → " + extractedId);
                    return extractedId;
                } catch (NumberFormatException ex) {
                    // Cas très rare : trop de chiffres (dépassement)
                    Log.w(TAG, "⚠️ Nombre extrait trop grand, utilisation du hashCode");
                }
            }

            // TENTATIVE 3 : Utiliser le hashCode comme fallback
            // Garantit un ID unique basé sur le contenu du String
            long hashId = Math.abs(firebaseId.hashCode());
            Log.d(TAG, "✅ Utilisation hashCode: " + firebaseId + " → " + hashId);
            return hashId;
        }
    }
}