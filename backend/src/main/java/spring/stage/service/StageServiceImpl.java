package spring.stage.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Etape;
import spring.stage.model.Etudiant;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.EtudiantRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class StageServiceImpl implements IStageService {

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EtudiantRepository etudiantRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private IEtapeService etapeService;

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public List<Stage> findByEtudiant(Long idEtudiant) {
        Etudiant etudiant = trouverEtudiant(idEtudiant);
        return stageRepos.findByEtudiantOrderByDateDebutDesc(etudiant);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public Stage findEnCours(Long idEtudiant) {
        Etudiant etudiant = trouverEtudiant(idEtudiant);
        return stageRepos.findByEtudiantAndStatut(etudiant, StatutStage.EN_COURS);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public Stage findById(Long id) {
        return trouverStage(id);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public List<Stage> findByEncadrant(Long idEnseignant) {
        Enseignant enseignant = enseignantRepos.findById(idEnseignant)
                .orElseThrow(() -> new NoSuchElementException("Aucun enseignant avec l'id " + idEnseignant));
        List<Stage> stages = new ArrayList<Stage>(stageRepos.findByEncadrant(enseignant));
        stages.sort(Comparator.comparing(Stage::getDateDebut).reversed());
        return stages;
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Stage creer(Stage stage) {
        if (stage == null || stage.getId() != null)
            throw new IllegalArgumentException("Un nouveau stage ne doit pas avoir d'id");
        if (stage.getEtudiant() == null || stage.getEtudiant().getId() == null)
            throw new IllegalArgumentException("L'etudiant du stage est obligatoire");
        if (stage.getDateDebut() != null && stage.getDateFin() != null
                && stage.getDateFin().before(stage.getDateDebut()))
            throw new IllegalArgumentException("La date de fin doit etre apres la date de debut");

        stage.setEtudiant(trouverEtudiant(stage.getEtudiant().getId()));
        stage.setEntreprise(resoudreEntreprise(stage));
        stage.setEncadrant(resoudreEncadrant(stage));

        if (stage.getStatut() == null)
            stage.setStatut(StatutStage.EN_ATTENTE);
        if (stage.getStatut() == StatutStage.TERMINE || stage.getStatut() == StatutStage.ANNULE)
            throw new IllegalArgumentException("Un nouveau stage commence EN_ATTENTE ou EN_COURS");
        if (stage.getStatut() == StatutStage.EN_COURS)
            verifierAucunAutreEnCours(stage.getEtudiant(), null);

        Stage enregistre = stageRepos.save(stage);
        etapeService.genererEtapes(enregistre);
        return enregistre;
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Stage affecterEntreprise(Long idStage, Long idEntreprise) {
        Stage stage = trouverStage(idStage);
        if (idEntreprise == null)
            throw new IllegalArgumentException("L'entreprise est obligatoire");
        Entreprise entreprise = entrepriseRepos.findById(idEntreprise)
                .orElseThrow(() -> new NoSuchElementException("Aucune entreprise avec l'id " + idEntreprise));
        stage.setEntreprise(entreprise);
        return stageRepos.saveAndFlush(stage);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public void changerStatut(Long idStage, StatutStage statut) {
        Stage stage = trouverStage(idStage);
        if (statut == null)
            throw new IllegalArgumentException("Le statut est obligatoire");
        if (statut == StatutStage.EN_COURS)
            verifierAucunAutreEnCours(stage.getEtudiant(), stage.getId());
        if (statut == StatutStage.TERMINE) {
            List<Etape> etapes = etapeRepos.findByStageOrderByOrdreAsc(stage);
            boolean toutesValidees = !etapes.isEmpty()
                    && etapes.stream().allMatch(e -> e.getStatut() == StatutEtape.VALIDEE);
            if (!toutesValidees)
                throw new IllegalStateException("Un stage ne peut etre TERMINE que si toutes ses etapes sont VALIDEE");
        }
        stage.setStatut(statut);
        stageRepos.saveAndFlush(stage);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public int calculerProgression(Long idStage) {
        Stage stage = trouverStage(idStage);
        List<Etape> etapes = etapeRepos.findByStageOrderByOrdreAsc(stage);
        if (etapes.isEmpty())
            return 0;
        long validees = etapes.stream().filter(e -> e.getStatut() == StatutEtape.VALIDEE).count();
        return (int) Math.round(validees * 100.0 / etapes.size());
    }

    private void verifierAucunAutreEnCours(Etudiant etudiant, Long idStage) {
        Stage enCours = stageRepos.findByEtudiantAndStatut(etudiant, StatutStage.EN_COURS);
        if (enCours != null && !enCours.getId().equals(idStage))
            throw new IllegalStateException("Cet etudiant a deja un stage EN_COURS");
    }

    private Entreprise resoudreEntreprise(Stage stage) {
        if (stage.getEntreprise() == null || stage.getEntreprise().getId() == null)
            return null;
        return entrepriseRepos.findById(stage.getEntreprise().getId())
                .orElseThrow(() -> new NoSuchElementException(
                        "Aucune entreprise avec l'id " + stage.getEntreprise().getId()));
    }

    private Enseignant resoudreEncadrant(Stage stage) {
        if (stage.getEncadrant() == null || stage.getEncadrant().getId() == null)
            return null;
        return enseignantRepos.findById(stage.getEncadrant().getId())
                .orElseThrow(() -> new NoSuchElementException(
                        "Aucun enseignant avec l'id " + stage.getEncadrant().getId()));
    }

    private Etudiant trouverEtudiant(Long idEtudiant) {
        return etudiantRepos.findById(idEtudiant)
                .orElseThrow(() -> new NoSuchElementException("Aucun etudiant avec l'id " + idEtudiant));
    }

    private Stage trouverStage(Long idStage) {
        return stageRepos.findById(idStage)
                .orElseThrow(() -> new NoSuchElementException("Aucun stage avec l'id " + idStage));
    }
}
