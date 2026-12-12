package bg.trainingcenter.repository;

import bg.trainingcenter.model.StudyGroup;
import bg.trainingcenter.model.GroupStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyGroupRepository extends JpaRepository<StudyGroup, Long> {

    // @EntityGraph зарежда курса, преподавателя и залата с една заявка,
    // за да може страницата да ги покаже
    @EntityGraph(attributePaths = {"course", "lecturer", "room"})
    List<StudyGroup> findAllByOrderByStartDateDesc();

    @EntityGraph(attributePaths = {"course", "lecturer", "room"})
    Optional<StudyGroup> findWithDetailsById(Long id);

    // Групите, в които още може да се записва (без приключилите)
    @EntityGraph(attributePaths = {"course", "lecturer", "room"})
    List<StudyGroup> findByStatusNotOrderByStartDate(GroupStatus status);

    // Групите на един преподавател (по потребителското му име)
    @EntityGraph(attributePaths = {"course", "room"})
    List<StudyGroup> findByLecturerUsernameOrderByStartDate(String username);
}