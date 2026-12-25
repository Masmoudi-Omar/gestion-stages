package spring.stage.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Etape;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class EtapeServiceImpl implements IEtapeService {

    /**
     * Liste fixe des etapes generees avec chaque nouveau stage.
     * Le libelle, l'ordre et la date d'echeance eventuelle sont les seules
     * donnees d'une etape ; son statut commence toujours a EN_ATTENTE.
     */
    public static final List<String> ETAPES_PAR_DEFAUT = List.of(
            "Cadrage du sujet et analyse des besoins",
            "Conception et modelisation",
            "Developpement et implementation",
            "Tests et validation",
            "Redaction du rapport final et preparation de la soutenance");

    @Autowired
    private EtapeRepository etapeRepos;

    @Autowired
    private StageRepository stageRepos;

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public List<Etape> genererEtapes(Stage stage) {
        if (stage == null || stage.getId() == null)
            throw new IllegalArgumentException("Le stage doit etre enregistre avant de generer ses etapes");
        if (!etapeRepos.findByStageOrderByOrdreAsc(stage).isEmpty())
            throw new IllegalStateException("Ce stage possede deja des etapes");

        List<Etape> etapes = new ArrayList<Etape>();
        int ordre = 1;
        for (String libelle : ETAPES_PAR_DEFAUT)
            etapes.add(new Etape(libelle, ordre++, null, stage));
        return etapeRepos.saveAll(etapes);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public List<Etape> findByStage(Long idStage) {
        Stage stage = trouverStage(idStage);
        return etapeRepos.findByStageOrderByOrdreAsc(stage);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public Etape findById(Long idEtape) {
        return etapeRepos.findById(idEtape)
                .orElseThrow(() -> new NoSuchElementException("Aucune etape avec l'id " + idEtape));
    }

    @Override
    @Secured("ROLE_ETUDIANT")
    public Etape soumettre(Long idEtape) {
        Etape etape = trouverEtape(idEtape);
        verifierStageOuvert(etape.getStage());
        if (etape.getStatut() != StatutEtape.EN_ATTENTE && etape.getStatut() != StatutEtape.REJETEE)
            throw new IllegalStateException("Une etape ne peut etre soumise que si elle est EN_ATTENTE ou REJETEE");

        etape.setStatut(StatutEtape.SOUMISE);
        etape.setDateValidation(null);
        Etape enregistree = etapeRepos.saveAndFlush(etape);
        recalculerStatutStage(etape.getStage());
        return enregistree;
    }

    @Override
    @Secured("ROLE_ENSEIGNANT")
    public Etape valider(Long idEtape) {
        Etape etape = trouverEtape(idEtape);
        verifierStageOuvert(etape.getStage());
        if (etape.getStatut() != StatutEtape.SOUMISE)
            throw new IllegalStateException("Seule une etape SOUMISE peut etre validee");

        etape.setStatut(StatutEtape.VALIDEE);
        etape.setDateValidation(new Date());
        Etape enregistree = etapeRepos.saveAndFlush(etape);
        recalculerStatutStage(etape.getStage());
        return enregistree;
    }

    @Override
    @Secured("ROLE_ENSEIGNANT")
    public Etape rejeter(Long idEtape) {
        Etape etape = trouverEtape(idEtape);
        verifierStageOuvert(etape.getStage());
        if (etape.getStatut() != StatutEtape.SOUMISE)
            throw new IllegalStateException("Seule une etape SOUMISE peut etre rejetee");

        etape.setStatut(StatutEtape.REJETEE);
        etape.setDateValidation(null);
        etapeRepos.saveAndFlush(etape);
        recalculerStatutStage(etape.getStage());
        return etape;
    }

    /**
     * Le statut du stage decoule de ses etapes :
     * - toutes VALIDEE               -> TERMINE
     * - au moins une etape traitee   -> EN_COURS
     * - aucune etape encore traitee  -> EN_ATTENTE
     * Un stage ANNULE garde son statut.
     */
    private void recalculerStatutStage(Stage stage) {
        if (stage.getStatut() == StatutStage.ANNULE)
            return;

        List<Etape> etapes = etapeRepos.findByStageOrderByOrdreAsc(stage);
        StatutStage nouveauStatut;
        if (!etapes.isEmpty() && etapes.stream().allMatch(e -> e.getStatut() == StatutEtape.VALIDEE)) {
            nouveauStatut = StatutStage.TERMINE;
        } else if (etapes.stream().anyMatch(e -> e.getStatut() != StatutEtape.EN_ATTENTE)) {
            nouveauStatut = StatutStage.EN_COURS;
            // Regle metier : un etudiant ne peut avoir qu'un seul stage EN_COURS.
            Stage autre = stageRepos.findByEtudiantAndStatut(stage.getEtudiant(), StatutStage.EN_COURS);
            if (autre != null && !autre.getId().equals(stage.getId()))
                throw new IllegalStateException("Cet etudiant a deja un stage EN_COURS");
        } else {
            nouveauStatut = StatutStage.EN_ATTENTE;
        }

        stage.setStatut(nouveauStatut);
        stageRepos.save(stage);
    }

    private void verifierStageOuvert(Stage stage) {
        if (stage.getStatut() == StatutStage.TERMINE || stage.getStatut() == StatutStage.ANNULE)
            throw new IllegalStateException("Le stage est clos, ses etapes ne peuvent plus changer");
    }

    private Etape trouverEtape(Long idEtape) {
        return etapeRepos.findById(idEtape)
                .orElseThrow(() -> new NoSuchElementException("Aucune etape avec l'id " + idEtape));
    }

    private Stage trouverStage(Long idStage) {
        return stageRepos.findById(idStage)
                .orElseThrow(() -> new NoSuchElementException("Aucun stage avec l'id " + idStage));
    }
}
