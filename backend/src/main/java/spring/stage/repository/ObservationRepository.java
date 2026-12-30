package spring.stage.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Enseignant;
import spring.stage.model.Observation;
import spring.stage.model.Stage;

public interface ObservationRepository extends JpaRepository<Observation, Long> {

    List<Observation> findByStageOrderByDateCreationDesc(Stage stage);

    List<Observation> findByAuteur(Enseignant auteur);
}
