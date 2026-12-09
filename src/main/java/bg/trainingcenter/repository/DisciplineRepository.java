package bg.trainingcenter.repository;

import bg.trainingcenter.model.Discipline;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DisciplineRepository extends JpaRepository<Discipline, Long> {

    List<Discipline> findAllByOrderByName();

    boolean existsByNameIgnoreCase(String name);
}