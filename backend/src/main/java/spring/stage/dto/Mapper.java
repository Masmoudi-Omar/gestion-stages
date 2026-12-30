package spring.stage.dto;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

import spring.stage.model.Etape;
import spring.stage.model.Livrable;
import spring.stage.model.Observation;
import spring.stage.model.Personne;
import spring.stage.model.Stage;

/**
 * Conversion entre les entites JPA et les DTO exposes par l'API REST.
 * Les dates circulent en yyyy-MM-dd : le contrat Angular ne depend pas du
 * fuseau horaire ni du format timestamp de Jackson.
 */
public final class Mapper {

    private static final String FORMAT_DATE = "yyyy-MM-dd";

    private Mapper() {
    }

    // ------------------------------------------------------------------
    // Entites -> DTO
    // ------------------------------------------------------------------

    public static StageDTO toDTO(Stage stage, int progression) {
        if (stage == null)
            return null;
        String entreprise = stage.getEntreprise() == null
                ? null : stage.getEntreprise().getRaisonSociale();
        String ville = stage.getEntreprise() == null
                ? null : stage.getEntreprise().getVille();
        return new StageDTO(
                stage.getId(),
                stage.getSujet(),
                formaterDate(stage.getDateDebut()),
                formaterDate(stage.getDateFin()),
                stage.getStatut(),
                stage.getAnneeUniversitaire(),
                progression,
                entreprise,
                ville,
                nomComplet(stage.getEncadrant()),
                nomComplet(stage.getEtudiant()));
    }

    public static EtapeDTO toDTO(Etape etape) {
        if (etape == null)
            return null;
        return new EtapeDTO(
                etape.getId(),
                etape.getLibelle(),
                etape.getOrdre(),
                formaterDate(etape.getDateEcheance()),
                etape.getStatut(),
                formaterDate(etape.getDateValidation()),
                etape.getStage() == null ? null : etape.getStage().getId());
    }

    public static LivrableDTO toDTO(Livrable livrable) {
        if (livrable == null)
            return null;
        return new LivrableDTO(
                livrable.getId(),
                livrable.getTitre(),
                livrable.getDescription(),
                livrable.getLien(),
                formaterDate(livrable.getDateDepot()),
                livrable.getStage() == null ? null : livrable.getStage().getId());
    }

    public static ObservationDTO toDTO(Observation observation) {
        if (observation == null)
            return null;
        return new ObservationDTO(
                observation.getId(),
                observation.getContenu(),
                observation.getType(),
                formaterDate(observation.getDateCreation()),
                nomComplet(observation.getAuteur()),
                observation.getStage() == null ? null : observation.getStage().getId());
    }

    // ------------------------------------------------------------------
    // DTO -> Entites (champs scalaires ; les relations sont resolues par
    // les services a partir des identifiants)
    // ------------------------------------------------------------------

    public static Stage toEntity(StageDTO dto) {
        if (dto == null)
            return null;
        Stage stage = new Stage();
        stage.setId(dto.id());
        stage.setSujet(dto.sujet());
        stage.setDateDebut(lireDate(dto.dateDebut()));
        stage.setDateFin(lireDate(dto.dateFin()));
        if (dto.statut() != null)
            stage.setStatut(dto.statut());
        stage.setAnneeUniversitaire(dto.anneeUniversitaire());
        return stage;
    }

    public static Etape toEntity(EtapeDTO dto) {
        if (dto == null)
            return null;
        Etape etape = new Etape();
        etape.setId(dto.id());
        etape.setLibelle(dto.libelle());
        etape.setOrdre(dto.ordre());
        etape.setDateEcheance(lireDate(dto.dateEcheance()));
        if (dto.statut() != null)
            etape.setStatut(dto.statut());
        etape.setDateValidation(lireDate(dto.dateValidation()));
        return etape;
    }

    public static Livrable toEntity(LivrableDTO dto) {
        if (dto == null)
            return null;
        Livrable livrable = new Livrable();
        livrable.setId(dto.id());
        livrable.setTitre(dto.titre());
        livrable.setDescription(dto.description());
        livrable.setLien(dto.lien());
        Date dateDepot = lireDate(dto.dateDepot());
        if (dateDepot != null)
            livrable.setDateDepot(dateDepot);
        return livrable;
    }

    public static Observation toEntity(ObservationDTO dto) {
        if (dto == null)
            return null;
        Observation observation = new Observation();
        observation.setId(dto.id());
        observation.setContenu(dto.contenu());
        observation.setType(dto.type());
        Date dateCreation = lireDate(dto.dateCreation());
        if (dateCreation != null)
            observation.setDateCreation(dateCreation);
        return observation;
    }

    // ------------------------------------------------------------------
    // Outils
    // ------------------------------------------------------------------

    public static String formaterDate(Date date) {
        if (date == null)
            return null;
        return new SimpleDateFormat(FORMAT_DATE).format(date);
    }

    public static Date lireDate(String texte) {
        if (texte == null || texte.isBlank())
            return null;
        try {
            SimpleDateFormat format = new SimpleDateFormat(FORMAT_DATE);
            format.setLenient(false);
            return format.parse(texte);
        } catch (ParseException e) {
            throw new IllegalArgumentException("Date invalide (format attendu : yyyy-MM-dd) : " + texte);
        }
    }

    private static String nomComplet(Personne personne) {
        if (personne == null)
            return null;
        String prenom = personne.getPrenom() == null ? "" : personne.getPrenom();
        String nom = personne.getNom() == null ? "" : personne.getNom();
        String complet = (prenom + " " + nom).trim();
        return complet.isEmpty() ? null : complet;
    }
}
