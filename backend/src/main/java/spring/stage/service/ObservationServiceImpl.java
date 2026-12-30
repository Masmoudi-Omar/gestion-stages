package spring.stage.service;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Observation;
import spring.stage.model.Stage;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.ObservationRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class ObservationServiceImpl implements IObservationService {

    @Autowired
    private ObservationRepository observationRepos;

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public List<Observation> findByStage(Long idStage) {
        Stage stage = trouverStage(idStage);
        return observationRepos.findByStageOrderByDateCreationDesc(stage);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public List<Observation> findByAuteur(Long idEnseignant) {
        Enseignant auteur = trouverEnseignant(idEnseignant);
        return observationRepos.findByAuteur(auteur);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public Observation findById(Long id) {
        return trouverObservation(id);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Observation ajouter(Long idStage, Long idAuteur, Observation observation) {
        if (observation == null)
            throw new IllegalArgumentException("L'observation est obligatoire");
        if (observation.getId() != null)
            throw new IllegalArgumentException("Une nouvelle observation ne doit pas avoir d'id");
        verifierContenu(observation);

        Stage stage = trouverStage(idStage);
        Enseignant auteur = trouverEnseignant(idAuteur);
        observation.setStage(stage);
        observation.setAuteur(auteur);
        if (estVide(observation.getType()))
            observation.setType("observation");
        observation.setDateCreation(new Date());
        return observationRepos.saveAndFlush(observation);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Observation modifier(Long id, Observation observation) {
        if (observation == null)
            throw new IllegalArgumentException("L'observation est obligatoire");
        verifierContenu(observation);

        Observation existante = trouverObservation(id);
        verifierStageModifiable(existante.getStage());
        existante.setContenu(observation.getContenu());
        existante.setType(estVide(observation.getType()) ? "observation" : observation.getType());
        return observationRepos.saveAndFlush(existante);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public void supprimer(Long id) {
        Observation existante = trouverObservation(id);
        verifierStageModifiable(existante.getStage());
        observationRepos.delete(existante);
        observationRepos.flush();
    }

    private void verifierContenu(Observation observation) {
        if (estVide(observation.getContenu()))
            throw new IllegalArgumentException("Le contenu de l'observation est obligatoire");
    }

    private void verifierStageModifiable(Stage stage) {
        if (stage.getStatut() == StatutStage.TERMINE || stage.getStatut() == StatutStage.ANNULE)
            throw new IllegalStateException("Le stage est clos, ses observations ne peuvent plus etre modifiees");
    }

    private boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }

    private Observation trouverObservation(Long id) {
        return observationRepos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucune observation avec l'id " + id));
    }

    private Stage trouverStage(Long idStage) {
        return stageRepos.findById(idStage)
                .orElseThrow(() -> new NoSuchElementException("Aucun stage avec l'id " + idStage));
    }

    private Enseignant trouverEnseignant(Long idEnseignant) {
        return enseignantRepos.findById(idEnseignant)
                .orElseThrow(() -> new NoSuchElementException("Aucun enseignant avec l'id " + idEnseignant));
    }
}
