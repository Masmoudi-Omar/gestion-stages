package spring.stage.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Reunion;
import spring.stage.model.Stage;

public interface ReunionRepository extends JpaRepository<Reunion, Long> {

    List<Reunion> findByStageOrderByDateReunionDesc(Stage stage);
}
