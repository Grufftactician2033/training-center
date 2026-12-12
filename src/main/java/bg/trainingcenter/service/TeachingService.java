package bg.trainingcenter.service;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

// Работата на преподавателя: присъствия, изпити и резултати
@Service
public class TeachingService {

    private static final Logger log = LogManager.getLogger(TeachingService.class);

    private final StudyGroupRepository groupRepository;
    private final ClassSessionRepository sessionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamRepository examRepository;
    private final ExamResultRepository resultRepository;

    public TeachingService(StudyGroupRepository groupRepository,
                           ClassSessionRepository sessionRepository,
                           EnrollmentRepository enrollmentRepository,
                           AttendanceRepository attendanceRepository,
                           ExamRepository examRepository,
                           ExamResultRepository resultRepository) {
        this.groupRepository = groupRepository;
        this.sessionRepository = sessionRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.examRepository = examRepository;
        this.resultRepository = resultRepository;
    }

    // ---------- Групи ----------

    public List<StudyGroup> myGroups(String username) {
        return groupRepository.findByLecturerUsernameOrderByStartDate(username);
    }

    // Връща групата само ако я води този преподавател. Иначе: грешка 403 (забранено)
    public StudyGroup getMyGroup(Long groupId, String username) {
        StudyGroup group = groupRepository.findWithDetailsById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Няма такава група"));
        if (!group.getLecturer().getUsername().equals(username)) {
            throw new AccessDeniedException("Това не е ваша група");
        }
        return group;
    }

    public List<ClassSession> sessions(Long groupId) {
        return sessionRepository.findByGroupIdOrderByStartTime(groupId);
    }

    public List<Enrollment> activeEnrollments(Long groupId) {
        return enrollmentRepository.findByGroupIdAndStatusOrderByStudentFullName(groupId, EnrollmentStatus.ACTIVE);
    }

    // ---------- Присъствия ----------

    public ClassSession getSession(Long groupId, Long sessionId) {
        return sessionRepository.findById(sessionId)
                .filter(s -> s.getGroup().getId().equals(groupId))
                .orElseThrow(() -> new IllegalArgumentException("Няма такова занятие"));
    }

    // Номерата на записванията, отбелязани като присъствали на занятието
    public Set<Long> presentIds(Long sessionId) {
        return attendanceRepository.findBySessionId(sessionId).stream()
                .filter(Attendance::isPresent)
                .map(a -> a.getEnrollment().getId())
                .collect(Collectors.toSet());
    }

    // Записва присъствията: отметнатите са присъствали, останалите са отсъствали
    @Transactional
    public void saveAttendance(Long groupId, Long sessionId, String username, Collection<Long> presentIds) {
        getMyGroup(groupId, username);
        ClassSession session = getSession(groupId, sessionId);
        Set<Long> present = presentIds == null ? Set.of() : new HashSet<>(presentIds);
        for (Enrollment enrollment : activeEnrollments(groupId)) {
            Attendance attendance = attendanceRepository
                    .findBySessionIdAndEnrollmentId(sessionId, enrollment.getId())
                    .orElseGet(() -> {
                        Attendance a = new Attendance();
                        a.setSession(session);
                        a.setEnrollment(enrollment);
                        return a;
                    });
            attendance.setPresent(present.contains(enrollment.getId()));
            attendanceRepository.save(attendance);
        }
        log.info("Присъствия за занятие {}: {} присъствали", sessionId, present.size());
    }

    // Например "3 / 4" = присъствал на 3 от 4 отбелязани занятия
    public String attendanceText(Long enrollmentId) {
        return attendanceRepository.countByEnrollmentIdAndPresentTrue(enrollmentId)
                + " / " + attendanceRepository.countByEnrollmentId(enrollmentId);
    }

    // Дял на присъствията от 0 до 1 (ще трябва за AI прогнозата в етап 8)
    public double attendanceRate(Long enrollmentId) {
        long recorded = attendanceRepository.countByEnrollmentId(enrollmentId);
        if (recorded == 0) {
            return 1.0;
        }
        return (double) attendanceRepository.countByEnrollmentIdAndPresentTrue(enrollmentId) / recorded;
    }

    // ---------- Изпити ----------

    public List<Exam> exams(Long groupId) {
        return examRepository.findByGroupIdOrderByExamDate(groupId);
    }

    @Transactional
    public Exam createExam(Long groupId, String username, String title, LocalDate date, Integer maxPoints) {
        StudyGroup group = getMyGroup(groupId, username);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Въведете име на изпита");
        }
        if (date == null) {
            throw new IllegalArgumentException("Изберете дата");
        }
        if (maxPoints == null || maxPoints < 1) {
            throw new IllegalArgumentException("Максималните точки трябва да са поне 1");
        }
        Exam exam = new Exam();
        exam.setGroup(group);
        exam.setTitle(title.trim());
        exam.setExamDate(date);
        exam.setMaxPoints(maxPoints);
        log.info("Създаден изпит {} за група {}", exam.getTitle(), group.getName());
        return examRepository.save(exam);
    }

    public Exam getExam(Long groupId, Long examId) {
        return examRepository.findById(examId)
                .filter(e -> e.getGroup().getId().equals(groupId))
                .orElseThrow(() -> new IllegalArgumentException("Няма такъв изпит"));
    }

    // Точките по записване: номер на записване -> точки
    public Map<Long, BigDecimal> pointsByEnrollment(Long examId) {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (ExamResult r : resultRepository.findByExamId(examId)) {
            map.put(r.getEnrollment().getId(), r.getPoints());
        }
        return map;
    }

    // Записва точките. Празно поле = без резултат (стар резултат се изтрива)
    @Transactional
    public void saveResults(Long groupId, Long examId, String username, Map<Long, BigDecimal> points) {
        getMyGroup(groupId, username);
        Exam exam = getExam(groupId, examId);
        BigDecimal max = BigDecimal.valueOf(exam.getMaxPoints());
        for (Enrollment enrollment : activeEnrollments(groupId)) {
            BigDecimal value = points.get(enrollment.getId());
            Optional<ExamResult> existing = resultRepository.findByExamIdAndEnrollmentId(examId, enrollment.getId());
            if (value == null) {
                existing.ifPresent(resultRepository::delete);
                continue;
            }
            if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(max) > 0) {
                throw new IllegalArgumentException("Точките трябва да са между 0 и " + exam.getMaxPoints());
            }
            ExamResult result = existing.orElseGet(() -> {
                ExamResult r = new ExamResult();
                r.setExam(exam);
                r.setEnrollment(enrollment);
                return r;
            });
            result.setPoints(value);
            resultRepository.save(result);
        }
        log.info("Записани резултати за изпит {}", exam.getTitle());
    }

    public List<ExamResult> resultsOf(Long enrollmentId) {
        return resultRepository.findByEnrollmentIdOrderByExamExamDate(enrollmentId);
    }

    // Среден резултат в проценти от 0 до 1, или null ако няма изпити (за етап 8)
    public Double averageScore(Long enrollmentId) {
        List<ExamResult> results = resultsOf(enrollmentId);
        if (results.isEmpty()) {
            return null;
        }
        return results.stream()
                .mapToDouble(r -> r.getPoints().doubleValue() / r.getExam().getMaxPoints())
                .average()
                .orElse(0);
    }
}