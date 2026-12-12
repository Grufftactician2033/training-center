package bg.trainingcenter.repository;

import bg.trainingcenter.model.StudyGroup;
import bg.trainingcenter.model.GroupStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;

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

    // Групите, които се провеждат (поне отчасти) в периода от from до to
    @EntityGraph(attributePaths = {"course", "lecturer", "room"})
    @Query("select g from StudyGroup g where g.startDate <= :to and g.endDate >= :from order by g.startDate")
    List<StudyGroup> findInPeriod(@Param("from") LocalDate from, @Param("to") LocalDate to);

    // Предстоящите групи, които започват между двете дати (за известието „наближаващ курс“)
    @EntityGraph(attributePaths = "course")
    List<StudyGroup> findByStatusAndStartDateBetween(GroupStatus status, LocalDate from, LocalDate to);
}