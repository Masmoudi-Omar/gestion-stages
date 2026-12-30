package spring.stage.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

import spring.stage.model.Entreprise;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional
public class EntrepriseServiceImpl implements IEntrepriseService {

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private StageRepository stageRepos;

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Page<Entreprise> rechercher(String motCle, int page, int taille) {
        String mc = motCle == null ? "" : motCle.trim();
        Pageable pageable = PageRequest.of(Math.max(page, 0), taille,
                Sort.by(Sort.Direction.ASC, "raisonSociale"));
        if (mc.isEmpty())
            return entrepriseRepos.findAll(pageable);
        return entrepriseRepos.findByRaisonSocialeLikeIgnoreCase("%" + mc + "%", pageable);
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public List<Entreprise> findAll() {
        return entrepriseRepos.findAll(Sort.by(Sort.Direction.ASC, "raisonSociale"));
    }

    @Override
    @Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })
    public Entreprise findById(Long id) {
        return entrepriseRepos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Aucune entreprise avec l'id " + id));
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Entreprise creer(Entreprise entreprise) {
        if (entreprise == null)
            throw new IllegalArgumentException("L'entreprise est obligatoire");
        if (entreprise.getId() != null)
            throw new IllegalArgumentException("Une nouvelle entreprise ne doit pas avoir d'id");
        verifierChamps(entreprise);

        // Aucune collection recue ne doit etre enregistree par effet de bord
        if (entreprise.getStages() != null)
            entreprise.getStages().clear();
        return entrepriseRepos.save(entreprise);
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Entreprise modifier(Entreprise entreprise) {
        if (entreprise == null || entreprise.getId() == null)
            throw new IllegalArgumentException("L'entreprise a modifier est introuvable");
        Entreprise existante = findById(entreprise.getId());
        verifierChamps(entreprise);

        existante.setRaisonSociale(entreprise.getRaisonSociale());
        existante.setAdresse(entreprise.getAdresse());
        existante.setVille(entreprise.getVille());
        existante.setSecteur(entreprise.getSecteur());
        existante.setContact(entreprise.getContact());
        return entrepriseRepos.saveAndFlush(existante);
    }

    @Override
    @Secured("ROLE_ADMIN")
    public void supprimer(Long id) {
        Entreprise existante = findById(id);
        if (stageRepos.countByEntreprise(existante) > 0)
            throw new IllegalArgumentException(
                    "Impossible de supprimer cette entreprise : des stages y sont rattaches");
        entrepriseRepos.delete(existante);
        entrepriseRepos.flush();
    }

    private void verifierChamps(Entreprise entreprise) {
        if (estVide(entreprise.getRaisonSociale()))
            throw new IllegalArgumentException("La raison sociale est obligatoire");
        if (estVide(entreprise.getVille()))
            throw new IllegalArgumentException("La ville est obligatoire");
    }

    private boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }
}
