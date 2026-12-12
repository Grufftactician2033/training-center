package bg.trainingcenter.repository;

import bg.trainingcenter.model.Certificate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    boolean existsByEnrollmentId(Long enrollmentId);

    Optional<Certificate> findByEnrollmentId(Long enrollmentId);

    // Удостоверенията на всички курсисти в една група
    List<Certificate> findByEnrollmentGroupId(Long groupId);

    // Едно удостоверение с всичко, което се печата върху него
    @EntityGraph(attributePaths = {"enrollment", "enrollment.student", "enrollment.group",
            "enrollment.group.course", "enrollment.group.lecturer"})
    Optional<Certificate> findWithDetailsById(Long id);

    // Издадените в даден период (за справката)
    @EntityGraph(attributePaths = {"enrollment", "enrollment.student", "enrollment.group",
            "enrollment.group.course"})
    List<Certificate> findByIssuedAtBetweenOrderByIssuedAt(LocalDate from, LocalDate to);
}