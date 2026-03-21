package com.example.eldra.data.Repository;

/**
 * Interface callback générique pour les opérations asynchrones
 *
 * Utilisée par tous les Repository pour retourner les résultats
 * de manière asynchrone (Firebase + Room)
 */
public interface OnCompleteListener<T> {
    /**
     * Appelé quand l'opération réussit
     * @param result Le résultat de l'opération
     */
    void onSuccess(T result);

    /**
     * Appelé quand l'opération échoue
     * @param e L'exception qui s'est produite
     */
    void onFailure(Exception e);
}