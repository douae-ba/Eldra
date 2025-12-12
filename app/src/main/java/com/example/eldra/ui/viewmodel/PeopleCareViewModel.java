package com.example.eldra.ui.viewmodel;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.eldra.data.model.PeopleCareItem;
import com.example.eldra.data.model.RelationSoin;
import com.example.eldra.data.model.User;
import com.example.eldra.data.Repository.RelationSoinRepository;
import com.example.eldra.data.Repository.OnCompleteListener;
import com.example.eldra.data.Repository.UserRepository;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class PeopleCareViewModel extends AndroidViewModel {
    private final MutableLiveData<List<PeopleCareItem>> peopleLiveData = new MutableLiveData<>();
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

    // ⚠️ Correction : on retourne une liste de PeopleCareItem, pas User
    public LiveData<List<PeopleCareItem>> getPeople() {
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
                        List<PeopleCareItem> people = new ArrayList<>();

                        // Ajouter l'utilisateur courant (Moi)
                        userRepository.getUserById(currentUserId, new OnCompleteListener<User>() {
                            @Override
                            public void onSuccess(User currentUser) {
                                if (currentUser != null) {
                                    String displayName = currentUser.getName() != null
                                            ? currentUser.getName()
                                            : (currentUser.getFirstName() + " " + currentUser.getLastName()).trim();

                                    people.add(new PeopleCareItem(
                                            currentUser.getUserId(),
                                            displayName,
                                            "Moi-même",
                                            null,
                                            null
                                    ));
                                }

                                // Ajouter les personnes dont on s'occupe
                                for (QueryDocumentSnapshot doc : task.getResult()) {
                                    RelationSoin relation = doc.toObject(RelationSoin.class);
                                    relation.setId(doc.getId());

                                    userRepository.getUserById(relation.patientId, new OnCompleteListener<User>() {
                                        @Override
                                        public void onSuccess(User patient) {
                                            String displayName;
                                            String role;

                                            if (patient != null) {
                                                displayName = patient.getName() != null
                                                        ? patient.getName()
                                                        : (patient.getFirstName() + " " + patient.getLastName()).trim();
                                                role = patient.getRole();
                                            } else {
                                                displayName = "Patient";
                                                role = "ROLE_PATIENT";
                                            }

                                            people.add(new PeopleCareItem(
                                                    patient != null ? patient.getUserId() : relation.patientId,
                                                    displayName,
                                                    role,
                                                    relation.nomRelation,
                                                    relation.statut
                                            ));

                                            peopleLiveData.setValue(new ArrayList<>(people));
                                        }

                                        @Override
                                        public void onFailure(Exception e) {
                                            people.add(new PeopleCareItem(
                                                    relation.patientId,
                                                    "Patient",
                                                    "ROLE_PATIENT",
                                                    relation.nomRelation,
                                                    relation.statut
                                            ));
                                            peopleLiveData.setValue(new ArrayList<>(people));
                                        }
                                    });
                                }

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
    public void addPersonToSupervise(String patientEmail, String nomRelation, String aidantName) {
        if (currentUserId == null || aidantName == null) {
            errorLiveData.setValue("Données manquantes");
            return;
        }

        isLoadingLiveData.setValue(true);

        userRepository.getUserByEmail(patientEmail, new OnCompleteListener<User>() {
            @Override
            public void onSuccess(User patient) {
                if (patient == null) {
                    String patientName = patientEmail.contains("@")
                            ? patientEmail.split("@")[0]
                            : patientEmail;

                    patient = new User(
                            null,
                            patientName.split(" ")[0],
                            patientName.contains(" ") ? patientName.split(" ")[1] : "",
                            patientEmail,
                            "ROLE_PATIENT",
                            null
                    );

                    User finalPatient = patient;
                    userRepository.addUser(patient, new OnCompleteListener<String>() {
                        @Override
                        public void onSuccess(String patientId) {
                            finalPatient.setUserId(patientId);
                            createRelationSoin(finalPatient, nomRelation);
                        }

                        @Override
                        public void onFailure(Exception e) {
                            isLoadingLiveData.setValue(false);
                            errorLiveData.setValue("Erreur création patient: " + e.getMessage());
                        }
                    });
                } else {
                    createRelationSoin(patient, nomRelation);
                }
            }

            @Override
            public void onFailure(Exception e) {
                isLoadingLiveData.setValue(false);
                errorLiveData.setValue("Erreur recherche patient: " + e.getMessage());
            }
        });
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
}
