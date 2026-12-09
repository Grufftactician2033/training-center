package bg.trainingcenter.repository;

import bg.trainingcenter.model.ClassSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {

    List<ClassSession> findByGroupIdOrderByStartTime(Long groupId);

    // Има ли друго занятие в същата зала, което се застъпва с [start, end)
    boolean existsByGroupRoomIdAndStartTimeLessThanAndEndTimeGreaterThan(
            Long roomId, LocalDateTime end, LocalDateTime start);
}