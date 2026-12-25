package spring.stage.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Livrable;
import spring.stage.model.Stage;

public interface LivrableRepository extends JpaRepository<Livrable, Long> {

    List<Livrable> findByStageOrderByDateDepotDesc(Stage stage);
}
