package spring.stage.service;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import spring.stage.model.Etape;
import spring.stage.model.Enseignant;
import spring.stage.model.Entreprise;
import spring.stage.model.Stage;
import spring.stage.model.StatutEtape;
import spring.stage.model.StatutStage;
import spring.stage.repository.EnseignantRepository;
import spring.stage.repository.EntrepriseRepository;
import spring.stage.repository.EtapeRepository;
import spring.stage.repository.StageRepository;

@Service
@Transactional(readOnly = true)
public class StatistiqueServiceImpl implements IStatistiqueService {

    @Autowired
    private StageRepository stageRepos;

    @Autowired
    private EntrepriseRepository entrepriseRepos;

    @Autowired
    private EnseignantRepository enseignantRepos;

    @Autowired
    private EtapeRepository etapeRepos;

    @Override
    @Secured("ROLE_ADMIN")
    public long totalStages() {
        return stageRepos.count();
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Map<StatutStage, Long> nombreParStatut() {
        Map<StatutStage, Long> resultat = new EnumMap<StatutStage, Long>(StatutStage.class);
        for (StatutStage statut : StatutStage.values())
            resultat.put(statut, stageRepos.countByStatut(statut));
        return resultat;
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Map<String, Long> nombreParEntreprise() {
        Map<String, Long> resultat = new LinkedHashMap<String, Long>();
        for (Entreprise entreprise : entrepriseRepos.findAll(Sort.by("raisonSociale")))
            resultat.put(entreprise.getRaisonSociale(), 0L);

        long sansEntreprise = 0;
        for (Stage stage : stageRepos.findAll()) {
            if (stage.getEntreprise() == null)
                sansEntreprise++;
            else
                resultat.merge(stage.getEntreprise().getRaisonSociale(), 1L, Long::sum);
        }
        if (sansEntreprise > 0)
            resultat.put("Non affectée", sansEntreprise);
        return resultat;
    }

    @Override
    @Secured("ROLE_ADMIN")
    public Map<String, Long> nombreParEncadrant() {
        Map<String, Long> resultat = new LinkedHashMap<String, Long>();
        for (Enseignant enseignant : enseignantRepos.findAll(Sort.by("nom")))
            resultat.put(nomComplet(enseignant), 0L);

        long sansEncadrant = 0;
        for (Stage stage : stageRepos.findAll()) {
            if (stage.getEncadrant() == null)
                sansEncadrant++;
            else
                resultat.merge(nomComplet(stage.getEncadrant()), 1L, Long::sum);
        }
        if (sansEncadrant > 0)
            resultat.put("Non affecté", sansEncadrant);
        return resultat;
    }

    @Override
    @Secured("ROLE_ADMIN")
    public double progressionMoyenne() {
        List<Stage> stages = stageRepos.findAll();
        if (stages.isEmpty())
            return 0.0;

        double somme = 0.0;
        for (Stage stage : stages)
            somme += progression(stage);
        return Math.round((somme / stages.size()) * 10.0) / 10.0;
    }

    private double progression(Stage stage) {
        List<Etape> etapes = etapeRepos.findByStageOrderByOrdreAsc(stage);
        if (etapes.isEmpty())
            return 0.0;
        long validees = etapes.stream()
                .filter(etape -> etape.getStatut() == StatutEtape.VALIDEE)
                .count();
        return validees * 100.0 / etapes.size();
    }

    private String nomComplet(Enseignant enseignant) {
        return enseignant.getPrenom() + " " + enseignant.getNom();
    }
}
