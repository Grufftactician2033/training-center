package bg.trainingcenter.repository;

import bg.trainingcenter.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Проверява, че Java класовете и таблиците в базата работят заедно.
// @Transactional връща всичко назад след теста, така че базата остава чиста.
@SpringBootTest
@Transactional
class RepositoryTests {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private StudyGroupRepository groupRepository;
    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Test
    void savesCourseGroupAndEnrollment() {
        User lecturer = newUser("ivanov", Role.LECTURER);
        User student = newUser("petrova", Role.STUDENT);

        Course course = new Course();
        course.setName("Java за начинаещи");
        course.setLevel(CourseLevel.BEGINNER);
        course.setHours(40);
        course.setPrice(new BigDecimal("450.00"));
        courseRepository.save(course);

        Room room = new Room();
        room.setName("Зала 101");
        room.setCapacity(20);
        roomRepository.save(room);

        StudyGroup group = new StudyGroup();
        group.setName("Java-1");
        group.setCourse(course);
        group.setLecturer(lecturer);
        group.setRoom(room);
        group.setStartDate(LocalDate.of(2027, 1, 10));
        group.setEndDate(LocalDate.of(2027, 3, 10));
        group.setMaxStudents(15);
        groupRepository.save(group);

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setGroup(group);
        enrollmentRepository.save(enrollment);

        assertEquals(1, enrollmentRepository.countByGroupId(group.getId()));
        assertTrue(userRepository.findByUsername("petrova").isPresent());
        assertEquals(1, userRepository.findByRole(Role.LECTURER).size());
    }

    private User newUser(String username, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash("test");
        user.setFullName("Тестов " + username);
        user.setEmail(username + "@example.com");
        user.setRole(role);
        return userRepository.save(user);
    }
}