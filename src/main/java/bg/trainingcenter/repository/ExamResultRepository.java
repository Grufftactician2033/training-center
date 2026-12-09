package bg.trainingcenter.repository;

import bg.trainingcenter.model.ExamResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {
}