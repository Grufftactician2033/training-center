package bg.trainingcenter.repository;

import bg.trainingcenter.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    long countByGroupId(Long groupId);
}