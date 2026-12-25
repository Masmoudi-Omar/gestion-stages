package spring.stage.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Etape;
import spring.stage.model.Stage;

public interface EtapeRepository extends JpaRepository<Etape, Long> {

    List<Etape> findByStageOrderByOrdreAsc(Stage stage);
}
