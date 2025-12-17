package com.example.eldra.util;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "EldraSession";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USER_ROLE = "userRole";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";

    private SharedPreferences prefs;
    private SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    /**
     * Sauvegarder la session utilisateur après connexion
     */
    public void createLoginSession(String userId, String role, String userName) {
        editor.putString(KEY_USER_ID, userId);
        editor.putString(KEY_USER_ROLE, role);
        editor.putString(KEY_USER_NAME, userName);
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.apply();
    }

    /**
     * Vérifier si l'utilisateur est connecté
     */
    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    /**
     * Obtenir le rôle de l'utilisateur
     * @return "ROLE_AIDANT" ou "ROLE_PATIENT"
     */
    public String getUserRole() {
        return prefs.getString(KEY_USER_ROLE, "");
    }

    /**
     * Obtenir l'ID de l'utilisateur
     */
    public String getUserId() {
        return prefs.getString(KEY_USER_ID, "");
    }

    /**
     * Obtenir le nom complet de l'utilisateur
     */
    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    /**
     * Vérifier si l'utilisateur est un aidant (superviseur)
     */
    public boolean isSupervisor() {
        return "SUPERVISOR".equals(getUserRole());
    }

    /**
     * Vérifier si l'utilisateur est un patient (supervisé)
     */
    public boolean isSupervised() {
        return "CARE_RECIPIENT".equals(getUserRole());
    }

    /**
     * Déconnexion - Effacer toutes les données de session
     */
    public void logout() {
        editor.clear();
        editor.apply();
    }
}