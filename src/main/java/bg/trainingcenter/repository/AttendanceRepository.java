package bg.trainingcenter.repository;

import bg.trainingcenter.model.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    List<Attendance> findBySessionId(Long sessionId);

    Optional<Attendance> findBySessionIdAndEnrollmentId(Long sessionId, Long enrollmentId);

    // На колко занятия е отбелязан курсистът (присъствал или не)
    long countByEnrollmentId(Long enrollmentId);

    // На колко занятия е присъствал
    long countByEnrollmentIdAndPresentTrue(Long enrollmentId);

    // Отбелязани присъствия в цяла група и колко от тях са „присъствал“ (за справката)
    long countBySessionGroupId(Long groupId);

    long countBySessionGroupIdAndPresentTrue(Long groupId);
}