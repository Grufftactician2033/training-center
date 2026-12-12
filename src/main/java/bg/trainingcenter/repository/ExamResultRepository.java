package bg.trainingcenter.repository;

import bg.trainingcenter.model.ExamResult;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    List<ExamResult> findByExamId(Long examId);

    Optional<ExamResult> findByExamIdAndEnrollmentId(Long examId, Long enrollmentId);

    // Резултатите на един курсист в група, заедно с изпита
    @EntityGraph(attributePaths = "exam")
    List<ExamResult> findByEnrollmentIdOrderByExamExamDate(Long enrollmentId);

    // Всички резултати от изпитите на една група (за справката)
    @EntityGraph(attributePaths = "exam")
    List<ExamResult> findByExamGroupId(Long groupId);
}