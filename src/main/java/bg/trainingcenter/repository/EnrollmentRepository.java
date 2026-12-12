package bg.trainingcenter.repository;

import bg.trainingcenter.model.Enrollment;
import bg.trainingcenter.model.EnrollmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    long countByGroupId(Long groupId);

    // Брой записани без отказалите се (те не заемат място)
    long countByGroupIdAndStatusNot(Long groupId, EnrollmentStatus status);

    Optional<Enrollment> findByStudentIdAndGroupId(Long studentId, Long groupId);

    // Записванията на един курсист, заедно с групата и курса
    @EntityGraph(attributePaths = {"group", "group.course"})
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);

    // Записаните в една група, заедно с курсиста и курса
    @EntityGraph(attributePaths = {"student", "group", "group.course"})
    List<Enrollment> findByGroupIdOrderByStudentFullName(Long groupId);

    @EntityGraph(attributePaths = {"student", "group", "group.course"})
    Optional<Enrollment> findWithDetailsById(Long id);

    // Само записаните с даден статус (например ACTIVE) в група
    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByGroupIdAndStatusOrderByStudentFullName(Long groupId, EnrollmentStatus status);

    // Всички записвания с даден статус (за известието „непогасено задължение“)
    @EntityGraph(attributePaths = {"student", "group", "group.course"})
    List<Enrollment> findByStatus(EnrollmentStatus status);
}