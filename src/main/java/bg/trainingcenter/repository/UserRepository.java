package bg.trainingcenter.repository;

import bg.trainingcenter.model.Role;
import bg.trainingcenter.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findByRole(Role role);
    List<User> findByRoleOrderByFullName(Role role);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    // Същото като findByRole, но зарежда и дисциплините наведнъж
    @EntityGraph(attributePaths = "disciplines")
    List<User> findWithDisciplinesByRoleOrderByFullName(Role role);

    @EntityGraph(attributePaths = "disciplines")
    Optional<User> findWithDisciplinesById(Long id);
}