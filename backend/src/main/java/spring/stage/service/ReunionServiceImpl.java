package spring.stage.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Reunion;
import spring.stage.model.Stage;
import spring.stage.repository.ReunionRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class ReunionServiceImpl implements IReunionService {

    @Autowired
    private ReunionRepository reunionRepos;

    @Autowired
    private StageRepository stageRepos;

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public List<Reunion> findByStage(Long idStage) {
        Stage stage = trouverStage(idStage);
        return reunionRepos.findByStageOrderByDateReunionDesc(stage);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public Reunion findById(Long id) {
        return trouverReunion(id);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Reunion ajouter(Long idStage, Reunion reunion) {
        if (reunion == null)
            throw new IllegalArgumentException("La reunion est obligatoire");
        if (reunion.getId() != null)
            throw new IllegalArgumentException("Une nouvelle reunion ne doit pas avoir d'id");
        if (reunion.getDateReunion() == null)
            throw new IllegalArgumentException("La date de la reunion est obligatoire");

        Stage stage = trouverStage(idStage);
        reunion.setStage(stage);
        return reunionRepos.saveAndFlush(reunion);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Reunion modifier(Long id, Reunion reunion) {
        if (reunion == null)
            throw new IllegalArgumentException("La reunion est obligatoire");
        if (reunion.getDateReunion() == null)
            throw new IllegalArgumentException("La date de la reunion est obligatoire");

        Reunion existante = trouverReunion(id);
        existante.setDateReunion(reunion.getDateReunion());
        existante.setModalite(reunion.getModalite());
        existante.setCompteRendu(reunion.getCompteRendu());
        return reunionRepos.saveAndFlush(existante);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public void supprimer(Long id) {
        Reunion existante = trouverReunion(id);
        reunionRepos.delete(existante);
        reunionRepos.flush();
    }

    private Reunion trouverReunion(Long id) {
        return reunionRepos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucune reunion avec l'id " + id));
    }

    private Stage trouverStage(Long idStage) {
        return stageRepos.findById(idStage)
                .orElseThrow(() -> new NoSuchElementException("Aucun stage avec l'id " + idStage));
    }
}
