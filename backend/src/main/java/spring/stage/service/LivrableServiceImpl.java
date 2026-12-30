package spring.stage.service;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Livrable;
import spring.stage.model.Stage;
import spring.stage.repository.LivrableRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class LivrableServiceImpl implements ILivrableService {

    @Autowired
    private LivrableRepository livrableRepos;

    @Autowired
    private StageRepository stageRepos;

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public List<Livrable> findByStage(Long idStage) {
        Stage stage = trouverStage(idStage);
        return livrableRepos.findByStageOrderByDateDepotDesc(stage);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT", "ROLE_ETUDIANT" })
    public Livrable findById(Long id) {
        return trouverLivrable(id);
    }

    @Override
    @Secured("ROLE_ETUDIANT")
    public Livrable ajouter(Long idStage, Livrable livrable) {
        if (livrable == null)
            throw new IllegalArgumentException("Le livrable est obligatoire");
        if (livrable.getId() != null)
            throw new IllegalArgumentException("Un nouveau livrable ne doit pas avoir d'id");
        verifierChamps(livrable);

        Stage stage = trouverStage(idStage);
        livrable.setStage(stage);
        livrable.setDateDepot(new Date());
        return livrableRepos.saveAndFlush(livrable);
    }

    @Override
    @Secured("ROLE_ETUDIANT")
    public Livrable modifier(Long id, Livrable livrable) {
        if (livrable == null)
            throw new IllegalArgumentException("Le livrable est obligatoire");
        verifierChamps(livrable);

        Livrable existant = trouverLivrable(id);
        existant.setTitre(livrable.getTitre());
        existant.setDescription(livrable.getDescription());
        existant.setLien(livrable.getLien());
        return livrableRepos.saveAndFlush(existant);
    }

    @Override
    @Secured("ROLE_ETUDIANT")
    public void supprimer(Long id) {
        Livrable existant = trouverLivrable(id);
        livrableRepos.delete(existant);
        livrableRepos.flush();
    }

    private void verifierChamps(Livrable livrable) {
        if (livrable.getTitre() == null || livrable.getTitre().isBlank())
            throw new IllegalArgumentException("Le titre du livrable est obligatoire");
        if (livrable.getLien() == null || !livrable.getLien().matches("https?://.+"))
            throw new IllegalArgumentException("Le lien doit commencer par http:// ou https://");
    }

    private Livrable trouverLivrable(Long id) {
        return livrableRepos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucun livrable avec l'id " + id));
    }

    private Stage trouverStage(Long idStage) {
        return stageRepos.findById(idStage)
                .orElseThrow(() -> new NoSuchElementException("Aucun stage avec l'id " + idStage));
    }
}
