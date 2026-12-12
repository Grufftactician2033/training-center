package bg.trainingcenter.repository;

import bg.trainingcenter.model.Exam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findByGroupIdOrderByExamDate(Long groupId);
}