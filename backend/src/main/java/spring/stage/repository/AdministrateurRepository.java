package spring.stage.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Administrateur;

public interface AdministrateurRepository extends JpaRepository<Administrateur, Long> {
}
