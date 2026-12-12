package bg.trainingcenter.repository;

import bg.trainingcenter.model.Notification;
import bg.trainingcenter.model.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Известията на един потребител, най-новите първи
    List<Notification> findByUserUsernameOrderByCreatedAtDesc(String username);

    // Колко непрочетени има (числото до „Известия“ в менюто)
    long countByUserUsernameAndReadFalse(String username);

    // Дали вече има същото известие (за да не пращаме едно и също всеки ден)
    boolean existsByUserIdAndTypeAndMessage(Long userId, NotificationType type, String message);

    // Отбелязва всички известия на потребителя като прочетени с една заявка
    @Modifying
    @Query("update Notification n set n.read = true where n.read = false and n.user.id = "
            + "(select u.id from User u where u.username = :username)")
    int markAllRead(@Param("username") String username);
}