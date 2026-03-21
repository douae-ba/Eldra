package com.example.eldra.ui.viewmodel;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.eldra.data.Repository.OnCompleteListener;
import com.example.eldra.data.Repository.RelationSoinRepository;
import com.example.eldra.data.Repository.UserRepository;
import com.example.eldra.data.model.PersonWithRelation;  // ✅ CHANGÉ
import com.example.eldra.data.model.RelationSoin;
import com.example.eldra.data.model.User;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class PeopleCareViewModel extends AndroidViewModel {
    private final MutableLiveData<List<PersonWithRelation>> peopleLiveData = new MutableLiveData<>();  // ✅ CHANGÉ
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>();

    private final UserRepository userRepository;
    private final RelationSoinRepository relationSoinRepository;

    private String currentUserId;

    public PeopleCareViewModel(Application application) {
        super(application);
        this.userRepository = new UserRepository(application);
        this.relationSoinRepository = new RelationSoinRepository(application);
    }

    public void setCurrentUserId(String userId) {
        this.currentUserId = userId;
    }

    // ✅ Retourne une liste de PersonWithRelation
    public LiveData<List<PersonWithRelation>> getPeople() {  // ✅ CHANGÉ
        return peopleLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public LiveData<Boolean> isLoading() {
        return isLoadingLiveData;
    }

    // Charger les personnes dont l'utilisateur s'occupe
    public void loadPeopleForSupervisor() {
        if (currentUserId == null) {
            errorLiveData.setValue("Utilisateur non connecté");
            return;
        }

        isLoadingLiveData.setValue(true);

        relationSoinRepository.getSupervisedPeople(currentUserId)
                .get()
                .addOnCompleteListener(task -> {
                    isLoadingLiveData.setValue(false);

                    if (task.isSuccessful()) {
                        List<PersonWithRelation> people = new ArrayList<>();

                        // ✅ NOUVEAU : Ajouter l'utilisateur courant (Moi) EN PREMIER
                        userRepository.getUserById(currentUserId, new OnCompleteListener<User>() {
                            @Override
                            public void onSuccess(User currentUser) {
                                if (currentUser != null) {
                                    // Créer l'entrée "Moi"
                                    PersonWithRelation self = new PersonWithRelation();
                                    self.userId = currentUser.getUserId();
                                    self.firstName = currentUser.getFirstName();
                                    self.lastName = currentUser.getLastName();
                                    self.email = currentUser.getEmail();
                                    self.nomRelation = "Moi-même";
                                    self.statut = "accepted";
                                    self.isMe = true;  // ✅ Flag spécial

                                    // Ajouter "Moi" en première position
                                    people.add(0, self);
                                }

                                // ✅ Ajouter les personnes dont on s'occupe APRÈS "Moi"
                                for (QueryDocumentSnapshot doc : task.getResult()) {
                                    RelationSoin relation = doc.toObject(RelationSoin.class);
                                    relation.setId(doc.getId());

                                    userRepository.getUserById(relation.patientId, new OnCompleteListener<User>() {
                                        @Override
                                        public void onSuccess(User patient) {
                                            PersonWithRelation personWithRelation = new PersonWithRelation();

                                            if (patient != null) {
                                                personWithRelation.userId = patient.getUserId();
                                                personWithRelation.firstName = patient.getFirstName();
                                                personWithRelation.lastName = patient.getLastName();
                                                personWithRelation.email = patient.getEmail();
                                            } else {
                                                personWithRelation.userId = relation.patientId;
                                                personWithRelation.firstName = "Patient";
                                                personWithRelation.lastName = "Inconnu";
                                            }

                                            personWithRelation.nomRelation = relation.nomRelation;
                                            personWithRelation.statut = relation.statut;
                                            personWithRelation.relationId = relation.relationId;
                                            personWithRelation.isMe = false;  // ✅ Pas "Moi"

                                            people.add(personWithRelation);
                                            peopleLiveData.setValue(new ArrayList<>(people));
                                        }

                                        @Override
                                        public void onFailure(Exception e) {
                                            Log.e("PeopleCareViewModel", "Erreur chargement patient", e);
                                            errorLiveData.setValue("Erreur chargement patient: " + e.getMessage());
                                        }
                                    });
                                }

                                // Si aucune autre personne, afficher juste "Moi"
                                if (task.getResult().isEmpty()) {
                                    peopleLiveData.setValue(people);
                                }
                            }

                            @Override
                            public void onFailure(Exception e) {
                                errorLiveData.setValue("Erreur chargement utilisateur: " + e.getMessage());
                            }
                        });
                    } else {
                        if (task.getException() != null) {
                            errorLiveData.setValue("Erreur chargement: " + task.getException().getMessage());
                        } else {
                            errorLiveData.setValue("Erreur inconnue");
                        }
                    }
                });
    }

    // Ajouter une personne à superviser
    public void addPersonToSupervise(String patientIdentifier, String nomRelation, String aidantName) {
        if (currentUserId == null || aidantName == null) {
            errorLiveData.setValue("Données manquantes");
            return;
        }

        isLoadingLiveData.setValue(true);

        // ✅ Vérifier si c'est un email ou un ID
        if (patientIdentifier.contains("@")) {
            // C'est un email
            userRepository.getUserByEmail(patientIdentifier, new OnCompleteListener<User>() {
                @Override
                public void onSuccess(User patient) {
                    if (patient == null) {
                        // ❌ Utilisateur n'existe pas
                        isLoadingLiveData.setValue(false);
                        errorLiveData.setValue("Aucun utilisateur trouvé avec l'email : " + patientIdentifier);
                    } else {
                        // ✅ Utilisateur trouvé
                        createRelationSoin(patient, nomRelation);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    isLoadingLiveData.setValue(false);
                    errorLiveData.setValue("Erreur recherche utilisateur: " + e.getMessage());
                }
            });
        } else {
            // C'est un ID
            userRepository.getUserById(patientIdentifier, new OnCompleteListener<User>() {
                @Override
                public void onSuccess(User patient) {
                    if (patient == null) {
                        // ❌ Utilisateur n'existe pas
                        isLoadingLiveData.setValue(false);
                        errorLiveData.setValue("Aucun utilisateur trouvé avec l'ID : " + patientIdentifier);
                    } else {
                        // ✅ Utilisateur trouvé
                        createRelationSoin(patient, nomRelation);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    isLoadingLiveData.setValue(false);
                    errorLiveData.setValue("Erreur recherche utilisateur: " + e.getMessage());
                }
            });
        }
    }

    private void createRelationSoin(User patient, String nomRelation) {
        RelationSoin relation = new RelationSoin(
                currentUserId,
                patient.getUserId(),
                nomRelation
        );

        relationSoinRepository.createCareRequest(relation, new OnCompleteListener<String>() {
            @Override
            public void onSuccess(String relationId) {
                isLoadingLiveData.setValue(false);
                loadPeopleForSupervisor();
            }

            @Override
            public void onFailure(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Erreur création relation: " + e.getMessage());
            }
        });
    }

    public void acceptCareRequest(String relationId) {
        updateCareRequestStatus(relationId, "accepted");
    }

    public void rejectCareRequest(String relationId) {
        updateCareRequestStatus(relationId, "rejected");
    }

    private void updateCareRequestStatus(String relationId, String status) {
        isLoadingLiveData.setValue(true);

        relationSoinRepository.updateCareRequestStatus(relationId, status, new OnCompleteListener<Void>() {
            @Override
            public void onSuccess(Void result) {
                isLoadingLiveData.setValue(false);
                loadPeopleForSupervisor();
            }

            @Override
            public void onFailure(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Erreur mise à jour: " + e.getMessage());
            }
        });
    }
    // Supprimer plusieurs personnes
    public void deleteMultiplePeople(List<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            errorLiveData.setValue("Aucune personne à supprimer");
            return;
        }

        isLoadingLiveData.setValue(true);

        relationSoinRepository.deleteMultipleRelations(currentUserId, userIds, new OnCompleteListener<Void>() {
            @Override
            public void onSuccess(Void result) {
                isLoadingLiveData.setValue(false);
                loadPeopleForSupervisor();
                // Message de succès sera affiché par l'activité
            }

            @Override
            public void onFailure(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Erreur suppression: " + e.getMessage());
            }
        });
    }
}