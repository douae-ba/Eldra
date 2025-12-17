package com.example.eldra.util;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Worker qui vérifie périodiquement si des doses de médicaments ont été manquées
 * S'exécute en arrière-plan toutes les 15 minutes
 */
public class MedicationCheckWorker extends Worker {

    private static final String TAG = "MedicationCheckWorker";
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public MedicationCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "=== Début vérification doses manquées ===");

        try {
            // Vérifier les doses manquées
            verifierDosesManquees();

            Log.d(TAG, "=== Vérification terminée avec succès ===");
            return Result.success();

        } catch (Exception e) {
            Log.e(TAG, "Erreur lors de la vérification: " + e.getMessage(), e);
            return Result.retry(); // Réessayer en cas d'erreur
        }
    }

    /**
     * Vérifie toutes les doses qui auraient dû être prises il y a plus de 15 minutes
     */
    private void verifierDosesManquees() {
        CountDownLatch latch = new CountDownLatch(1);

        // Obtenir l'heure actuelle et l'heure il y a 15 minutes
        Calendar maintenant = Calendar.getInstance();
        Calendar il15MinutesDate = (Calendar) maintenant.clone();
        il15MinutesDate.add(Calendar.MINUTE, -15);

        // Format pour l'heure (ex: "08:00")
        SimpleDateFormat formatHeure = new SimpleDateFormat("HH:mm", Locale.FRANCE);
        String heureActuelle = formatHeure.format(maintenant.getTime());
        String heureIl15Min = formatHeure.format(il15MinutesDate.getTime());

        Log.d(TAG, "Vérification entre " + heureIl15Min + " et " + heureActuelle);

        // Récupérer tous les medicament_patient
        db.collection("medicament_patient")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Nombre de médicaments patients trouvés: " + queryDocumentSnapshots.size());

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        verifierMedicamentPatient(document, heureIl15Min, maintenant.getTime());
                    }

                    latch.countDown();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur récupération medicament_patient: " + e.getMessage());
                    latch.countDown();
                });

        try {
            latch.await(30, TimeUnit.SECONDS); // Attendre max 30 secondes
        } catch (InterruptedException e) {
            Log.e(TAG, "Interruption lors de l'attente: " + e.getMessage());
        }
    }

    /**
     * Vérifie un medicament_patient spécifique
     */
    private void verifierMedicamentPatient(DocumentSnapshot medicamentPatient,
                                           String heureVerification,
                                           Date dateMaintenant) {

        String patientId = medicamentPatient.getString("patientId");
        String medicamentId = medicamentPatient.getString("medicamentId");
        List<String> heuresDePrise = (List<String>) medicamentPatient.get("heuresDePrise");

        if (patientId == null || medicamentId == null || heuresDePrise == null) {
            return;
        }

        Log.d(TAG, "Vérification pour patient: " + patientId + ", médicament: " + medicamentId);

        // Pour chaque heure de prise prévue
        for (String heurePrevue : heuresDePrise) {
            // Vérifier si cette heure est dans la fenêtre de 15 minutes
            if (estDansIntervalle15Minutes(heurePrevue, heureVerification)) {
                Log.d(TAG, "Heure " + heurePrevue + " à vérifier");
                verifierPriseDanHistorique(patientId, medicamentId, heurePrevue, dateMaintenant);
            }
        }
    }

    /**
     * Vérifie si une heure est dans l'intervalle de 15 minutes avant maintenant
     */
    private boolean estDansIntervalle15Minutes(String heurePrevue, String heureDebut) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.FRANCE);
            Date dateHeurePrevue = sdf.parse(heurePrevue);
            Date dateHeureDebut = sdf.parse(heureDebut);

            if (dateHeurePrevue == null || dateHeureDebut == null) {
                return false;
            }

            Calendar calPrevue = Calendar.getInstance();
            calPrevue.setTime(dateHeurePrevue);

            Calendar calDebut = Calendar.getInstance();
            calDebut.setTime(dateHeureDebut);

            Calendar calFin = (Calendar) calDebut.clone();
            calFin.add(Calendar.MINUTE, 15);

            // Vérifier si l'heure prévue est entre debut et fin
            return !calPrevue.before(calDebut) && !calPrevue.after(calFin);

        } catch (Exception e) {
            Log.e(TAG, "Erreur parsing date: " + e.getMessage());
            return false;
        }
    }

    /**
     * Vérifie dans l'historique si la prise a été enregistrée
     */
    private void verifierPriseDanHistorique(String patientId, String medicamentId,
                                            String heurePrevue, Date dateMaintenant) {

        // Créer la date de début de journée
        Calendar debutJournee = Calendar.getInstance();
        debutJournee.setTime(dateMaintenant);
        debutJournee.set(Calendar.HOUR_OF_DAY, 0);
        debutJournee.set(Calendar.MINUTE, 0);
        debutJournee.set(Calendar.SECOND, 0);
        debutJournee.set(Calendar.MILLISECOND, 0);

        Log.d(TAG, "Recherche dans historique pour: patient=" + patientId +
                ", médicament=" + medicamentId + ", heure=" + heurePrevue);

        // Chercher dans historique_prise
        db.collection("historique_prise")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("medicamentId", medicamentId)
                .whereEqualTo("statut", "PRIS")
                .whereGreaterThanOrEqualTo("heureReelle", debutJournee.getTime())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boolean priseEffectuee = false;

                    // Vérifier si une prise correspond à l'heure prévue
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Date heureReelle = doc.getDate("heureReelle");
                        if (heureReelle != null && estProcheDeLHeurePrevue(heureReelle, heurePrevue)) {
                            priseEffectuee = true;
                            break;
                        }
                    }

                    if (!priseEffectuee) {
                        Log.d(TAG, "❌ DOSE MANQUÉE détectée !");
                        envoyerNotificationDoseManquee(patientId, medicamentId, heurePrevue);
                    } else {
                        Log.d(TAG, "✅ Dose prise");
                    }
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Erreur recherche historique: " + e.getMessage()));
    }

    /**
     * Vérifie si l'heure réelle est proche de l'heure prévue (±30 minutes)
     */
    private boolean estProcheDeLHeurePrevue(Date heureReelle, String heurePrevue) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.FRANCE);

            Calendar calReelle = Calendar.getInstance();
            calReelle.setTime(heureReelle);
            String heureReelleStr = sdf.format(heureReelle);

            Date datePrevue = sdf.parse(heurePrevue);
            if (datePrevue == null) return false;

            Calendar calPrevue = Calendar.getInstance();
            calPrevue.setTime(datePrevue);
            calPrevue.set(Calendar.YEAR, calReelle.get(Calendar.YEAR));
            calPrevue.set(Calendar.MONTH, calReelle.get(Calendar.MONTH));
            calPrevue.set(Calendar.DAY_OF_MONTH, calReelle.get(Calendar.DAY_OF_MONTH));

            long differenceMs = Math.abs(calReelle.getTimeInMillis() - calPrevue.getTimeInMillis());
            long differenceMinutes = TimeUnit.MILLISECONDS.toMinutes(differenceMs);

            return differenceMinutes <= 30; // Tolérance de 30 minutes

        } catch (Exception e) {
            Log.e(TAG, "Erreur comparaison heures: " + e.getMessage());
            return false;
        }
    }

    /**
     * Envoie la notification de dose manquée au(x) superviseur(s)
     */
    private void envoyerNotificationDoseManquee(String patientId, String medicamentId, String heurePrevue) {
        Log.d(TAG, "📨 Envoi notification pour dose manquée...");
        Log.d(TAG, "   patientId: " + patientId);
        Log.d(TAG, "   medicamentId: " + medicamentId);
        Log.d(TAG, "   heurePrevue: " + heurePrevue);

        // 1. Récupérer le nom du patient
        db.collection("users").document(patientId)
                .get()
                .addOnSuccessListener(patientDoc -> {
                    if (!patientDoc.exists()) {
                        Log.e(TAG, "❌ Patient introuvable: " + patientId);
                        return;
                    }

                    String patientPrenom = patientDoc.getString("firstName");
                    String patientNom = patientDoc.getString("lastName");
                    String patientNomComplet = patientPrenom + " " + patientNom;
                    Log.d(TAG, "✅ Patient trouvé: " + patientNomComplet);

                    // 2. Récupérer le médicament via medicament_patient
                    recupererNomMedicament(patientId, medicamentId, patientNomComplet, heurePrevue);
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "❌ Erreur récupération patient: " + e.getMessage()));
    }

    /**
     * Récupère le nom du médicament via la collection medicament_patient
     */
    private void recupererNomMedicament(String patientId, String medicamentId,
                                        String patientNomComplet, String heurePrevue) {
        Log.d(TAG, "🔍 Recherche du nom du médicament...");

        // Chercher le document medicament_patient correspondant
        db.collection("medicament_patient")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("medicamentId", medicamentId)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        Log.e(TAG, "❌ Aucun medicament_patient trouvé");
                        return;
                    }

                    DocumentSnapshot medPatDoc = querySnapshot.getDocuments().get(0);

                    // Récupérer la référence au médicament
                    com.google.firebase.firestore.DocumentReference medicamentRef =
                            medPatDoc.getDocumentReference("medicamentRef");

                    if (medicamentRef == null) {
                        Log.e(TAG, "❌ medicamentRef est null");
                        return;
                    }

                    Log.d(TAG, "✅ medicamentRef trouvée: " + medicamentRef.getPath());

                    // Récupérer le document Medicaments via la référence
                    medicamentRef.get()
                            .addOnSuccessListener(medicamentDoc -> {
                                if (!medicamentDoc.exists()) {
                                    Log.e(TAG, "❌ Document Medicaments introuvable");
                                    return;
                                }

                                String medicamentNom = medicamentDoc.getString("nom");
                                String dosage = medicamentDoc.getString("dosage");

                                if (medicamentNom == null) {
                                    medicamentNom = "Médicament inconnu";
                                }

                                Log.d(TAG, "✅ Médicament trouvé: " + medicamentNom + " (" + dosage + ")");

                                // 3. Trouver le(s) superviseur(s) du patient
                                trouverEtNotifierSuperviseurs(patientId, patientNomComplet,
                                        medicamentNom, heurePrevue);
                            })
                            .addOnFailureListener(e ->
                                    Log.e(TAG, "❌ Erreur récupération Medicaments: " + e.getMessage()));
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "❌ Erreur recherche medicament_patient: " + e.getMessage()));
    }

    /**
     * Trouve tous les superviseurs du patient et leur envoie la notification
     */
    private void trouverEtNotifierSuperviseurs(String patientId, String patientNom,
                                               String medicamentNom, String heurePrevue) {

        db.collection("relation_soin")
                .whereEqualTo("patientId", patientId)
                .whereEqualTo("statut", "accepted")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Relations trouvées: " + queryDocumentSnapshots.size());

                    for (QueryDocumentSnapshot relation : queryDocumentSnapshots) {
                        String superviseurId = relation.getString("aidantId");

                        if (superviseurId != null) {
                            // Récupérer le token FCM du superviseur
                            db.collection("users").document(superviseurId)
                                    .get()
                                    .addOnSuccessListener(superviseurDoc -> {
                                        String role = superviseurDoc.getString("role");
                                        String fcmToken = superviseurDoc.getString("fcmToken");

                                        // Vérifier que c'est bien un superviseur
                                        if ("SUPERVISOR".equals(role) && fcmToken != null && !fcmToken.isEmpty()) {
                                            Log.d(TAG, "Envoi notification à superviseur: " + superviseurId);

                                            // TODO: Ici on devrait envoyer la notification via FCM
                                            // Pour l'instant, on affiche une notification locale
                                            afficherNotificationLocale(patientNom, medicamentNom, heurePrevue);
                                        }
                                    });
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Erreur recherche relations: " + e.getMessage()));
    }

    /**
     * Affiche une notification locale (pour test)
     */
    private void afficherNotificationLocale(String patientNom, String medicamentNom, String heurePrevue) {
        // Utiliser le service de notification
        MyFirebaseMessagingService service = new MyFirebaseMessagingService();
        // Note: Cette méthode devrait être appelée différemment en production
        Log.d(TAG, "Notification devrait être affichée: " + patientNom + " - " + medicamentNom + " à " + heurePrevue);
    }
}