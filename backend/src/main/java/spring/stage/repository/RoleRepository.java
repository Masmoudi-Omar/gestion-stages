package spring.stage.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import spring.stage.model.Role;

public interface RoleRepository extends JpaRepository<Role, String> {
}
