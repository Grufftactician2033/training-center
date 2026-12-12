package bg.trainingcenter.service;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import bg.trainingcenter.web.dto.GroupForm;
import bg.trainingcenter.web.dto.SessionForm;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// Учебни групи и техният график (занятия)
@Service
public class GroupService {

    private static final Logger log = LogManager.getLogger(GroupService.class);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final StudyGroupRepository groupRepository;
    private final ClassSessionRepository sessionRepository;
    private final CourseRepository courseRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NotificationService notificationService;

    public GroupService(StudyGroupRepository groupRepository,
                        ClassSessionRepository sessionRepository,
                        CourseRepository courseRepository,
                        RoomRepository roomRepository,
                        UserRepository userRepository,
                        EnrollmentRepository enrollmentRepository,
                        NotificationService notificationService) {
        this.groupRepository = groupRepository;
        this.sessionRepository = sessionRepository;
        this.courseRepository = courseRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.notificationService = notificationService;
    }

    public List<StudyGroup> findAll() {
        return groupRepository.findAllByOrderByStartDateDesc();
    }

    public StudyGroup getGroup(Long id) {
        return groupRepository.findWithDetailsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Няма такава група"));
    }

    public List<User> findLecturers() {
        return userRepository.findByRole(Role.LECTURER);
    }

    public List<ClassSession> findSessions(Long groupId) {
        return sessionRepository.findByGroupIdOrderByStartTime(groupId);
    }

    public long countStudents(Long groupId) {
        return enrollmentRepository.countByGroupIdAndStatusNot(groupId, EnrollmentStatus.DROPPED);
    }

    @Transactional
    public StudyGroup createGroup(GroupForm form) {
        if (form.getEndDate().isBefore(form.getStartDate())) {
            throw new IllegalArgumentException("Крайната дата е преди началната");
        }
        Course course = courseRepository.findById(form.getCourseId())
                .orElseThrow(() -> new IllegalArgumentException("Няма такъв курс"));
        Room room = roomRepository.findById(form.getRoomId())
                .orElseThrow(() -> new IllegalArgumentException("Няма такава зала"));
        User lecturer = userRepository.findById(form.getLecturerId())
                .filter(u -> u.getRole() == Role.LECTURER)
                .orElseThrow(() -> new IllegalArgumentException("Избраният потребител не е преподавател"));
        if (form.getMaxStudents() > room.getCapacity()) {
            throw new IllegalArgumentException("Залата побира най-много " + room.getCapacity() + " курсисти");
        }

        StudyGroup group = new StudyGroup();
        group.setName(form.getName().trim());
        group.setCourse(course);
        group.setRoom(room);
        group.setLecturer(lecturer);
        group.setStartDate(form.getStartDate());
        group.setEndDate(form.getEndDate());
        group.setMaxStudents(form.getMaxStudents());
        StudyGroup saved = groupRepository.save(group);
        log.info("Създадена група {} за курс {}", saved.getName(), course.getName());
        return saved;
    }

    @Transactional
    public void changeStatus(Long groupId, GroupStatus status) {
        StudyGroup group = getGroup(groupId);
        if (group.getStatus() == GroupStatus.COMPLETED) {
            throw new IllegalArgumentException("Групата е приключила и статусът ѝ не може да се променя");
        }
        if (status == GroupStatus.COMPLETED) {
            throw new IllegalArgumentException("За приключване използвайте бутона „Приключи групата“");
        }
        group.setStatus(status);
        log.info("Група {} е със статус {}", group.getName(), status);
    }

    @Transactional
    public ClassSession addSession(Long groupId, SessionForm form) {
        StudyGroup group = getGroup(groupId);
        if (!form.getEndTime().isAfter(form.getStartTime())) {
            throw new IllegalArgumentException("Крайният час трябва да е след началния");
        }
        if (form.getDate().isBefore(group.getStartDate()) || form.getDate().isAfter(group.getEndDate())) {
            throw new IllegalArgumentException("Датата е извън периода на групата");
        }
        LocalDateTime start = form.getDate().atTime(form.getStartTime());
        LocalDateTime end = form.getDate().atTime(form.getEndTime());
        if (sessionRepository.existsByGroupRoomIdAndStartTimeLessThanAndEndTimeGreaterThan(
                group.getRoom().getId(), end, start)) {
            throw new IllegalArgumentException("Залата е заета в този час");
        }

        ClassSession session = new ClassSession();
        session.setGroup(group);
        session.setStartTime(start);
        session.setEndTime(end);
        session.setTopic(form.getTopic());
        ClassSession saved = sessionRepository.save(session);
        log.info("Добавено занятие за група {}: {} - {}", group.getName(), start, end);
        notificationService.scheduleChanged(group, "добавено занятие на " + start.format(DATE_TIME) + ".");
        return saved;
    }

    @Transactional
    public void deleteSession(Long groupId, Long sessionId) {
        ClassSession session = sessionRepository.findById(sessionId)
                .filter(s -> s.getGroup().getId().equals(groupId))
                .orElseThrow(() -> new IllegalArgumentException("Няма такова занятие"));
        sessionRepository.delete(session);
        notificationService.scheduleChanged(session.getGroup(),
                "отменено занятие на " + session.getStartTime().format(DATE_TIME) + ".");
        log.info("Изтрито занятие {} от група {}", sessionId, groupId);
    }
}