package spring.stage.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Enseignant;
import spring.stage.model.Stage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class AffectationServiceImpl implements IAffectationService {

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Override
    @Secured("ROLE_ADMIN")
    public List<Stage> findNonAffectes() {
        List<Stage> stages = new ArrayList<Stage>(stageRepos.findByEncadrantIsNull());
        stages.sort(Comparator.comparing(Stage::getDateDebut,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return stages;
    }

    @Override
    @Secured("ROLE_ADMIN")
    public List<Stage> findAll() {
        return stageRepos.findAll(Sort.by(Sort.Direction.DESC, "dateDebut"));
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Stage findById(Long id) {
        return stageRepos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucun stage avec l'id " + id));
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Stage affecter(Long idStage, Long idEnseignant) {
        if (idStage == null || idEnseignant == null)
            throw new IllegalArgumentException("Veuillez choisir un stage et un enseignant");
        Stage stage = findById(idStage);
        Enseignant enseignant = enseignantRepos.findById(idEnseignant)
                .orElseThrow(() -> new NoSuchElementException(
                        "Aucun enseignant avec l'id " + idEnseignant));
        stage.setEncadrant(enseignant);
        return stageRepos.saveAndFlush(stage);
    }
}
