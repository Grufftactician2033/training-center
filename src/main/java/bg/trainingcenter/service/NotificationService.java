package bg.trainingcenter.service;

import bg.trainingcenter.ai.RiskService;
import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Известия: наближаващ курс, промяна на график, непогасено задължение
@Service
public class NotificationService {

    private static final Logger log = LogManager.getLogger(NotificationService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    // За колко дни напред предупреждаваме, че курсът наближава
    public static final int DAYS_BEFORE_START = 7;

    private final NotificationRepository notificationRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudyGroupRepository groupRepository;
    private final PaymentRepository paymentRepository;
    private final RiskService riskService;

    public NotificationService(NotificationRepository notificationRepository,
                               EnrollmentRepository enrollmentRepository,
                               StudyGroupRepository groupRepository,
                               PaymentRepository paymentRepository,
                               RiskService riskService) {
        this.notificationRepository = notificationRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.groupRepository = groupRepository;
        this.paymentRepository = paymentRepository;
        this.riskService = riskService;
    }

    // ---------- Четене ----------

    public List<Notification> forUser(String username) {
        return notificationRepository.findByUserUsernameOrderByCreatedAtDesc(username);
    }

    public long unreadCount(String username) {
        return notificationRepository.countByUserUsernameAndReadFalse(username);
    }

    @Transactional
    public void markAllRead(String username) {
        notificationRepository.markAllRead(username);
    }

    // ---------- Създаване ----------

    @Transactional
    public void send(User user, NotificationType type, String message) {
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setMessage(message);
        notificationRepository.save(n);
        log.info("Известие {} до {}: {}", type, user.getUsername(), message);
    }

    // Изпраща само ако същото известие още не е изпращано на този потребител
    private boolean sendOnce(User user, NotificationType type, String message) {
        if (notificationRepository.existsByUserIdAndTypeAndMessage(user.getId(), type, message)) {
            return false;
        }
        send(user, type, message);
        return true;
    }

    // Активните курсисти в групата и преподавателят ѝ
    private List<User> peopleInGroup(StudyGroup group) {
        List<User> people = new ArrayList<>();
        for (Enrollment e : enrollmentRepository.findByGroupIdAndStatusOrderByStudentFullName(
                group.getId(), EnrollmentStatus.ACTIVE)) {
            people.add(e.getStudent());
        }
        people.add(group.getLecturer());
        return people;
    }

    // Вика се от GroupService при добавяне или изтриване на занятие
    @Transactional
    public void scheduleChanged(StudyGroup group, String change) {
        String message = "Промяна в графика на група „" + group.getName() + "“ (курс „"
                + group.getCourse().getName() + "“): " + change;
        for (User user : peopleInGroup(group)) {
            send(user, NotificationType.SCHEDULE_CHANGED, message);
        }
    }

    // ---------- Ежедневна проверка ----------

    // Пуска се всяка сутрин от NotificationScheduler (или с бутон от организатора).
    // Връща колко нови известия са създадени.
    @Transactional
    public int runDailyChecks(LocalDate today) {
        int created = 0;

        // 1) Наближаващ курс: предстоящи групи, които започват до 7 дни
        for (StudyGroup group : groupRepository.findByStatusAndStartDateBetween(
                GroupStatus.PLANNED, today, today.plusDays(DAYS_BEFORE_START))) {
            String message = "Курсът „" + group.getCourse().getName() + "“ (група „" + group.getName()
                    + "“) започва на " + group.getStartDate().format(DATE) + ".";
            for (User user : peopleInGroup(group)) {
                if (sendOnce(user, NotificationType.COURSE_STARTING, message)) {
                    created++;
                }
            }
        }

        // 2) Непогасено задължение: записвания, по които още се дължат пари
        List<Enrollment> enrollments = new ArrayList<>(enrollmentRepository.findByStatus(EnrollmentStatus.ACTIVE));
        enrollments.addAll(enrollmentRepository.findByStatus(EnrollmentStatus.COMPLETED));
        for (Enrollment e : enrollments) {
            BigDecimal price = e.getGroup().getCourse().getPrice();
            BigDecimal due = price.subtract(paymentRepository.sumByEnrollmentId(e.getId()));
            if (due.compareTo(BigDecimal.ZERO) > 0) {
                // Сумата е в текста, затова след частично плащане ще дойде ново известие
                String message = "Имате неплатени " + due.setScale(2) + " лв. за курса „"
                        + e.getGroup().getCourse().getName() + "“ (група „" + e.getGroup().getName() + "“).";
                if (sendOnce(e.getStudent(), NotificationType.PAYMENT_DUE, message)) {
                    created++;
                }
            }
        }

        // 3) AI: висок риск от отпадане - предупреждаваме преподавателя (само за текущи групи)
        for (Enrollment e : enrollmentRepository.findByStatus(EnrollmentStatus.ACTIVE)) {
            if (e.getGroup().getStatus() == GroupStatus.ACTIVE && riskService.predict(e).isHigh()) {
                String message = "Курсистът " + e.getStudent().getFullName() + " (група „" + e.getGroup().getName()
                        + "“) е с висок риск от отпадане според AI прогнозата. Вижте групата за подробности.";
                if (sendOnce(e.getGroup().getLecturer(), NotificationType.RISK_ALERT, message)) {
                    created++;
                }
            }
        }

        log.info("Ежедневна проверка за известия: {} нови", created);
        return created;
    }
}