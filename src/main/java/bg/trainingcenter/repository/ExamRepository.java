package bg.trainingcenter.repository;

import bg.trainingcenter.model.Exam;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamRepository extends JpaRepository<Exam, Long> {
}