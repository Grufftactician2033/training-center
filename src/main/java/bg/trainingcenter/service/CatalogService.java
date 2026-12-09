package bg.trainingcenter.service;

import bg.trainingcenter.model.Course;
import bg.trainingcenter.model.Discipline;
import bg.trainingcenter.model.Room;
import bg.trainingcenter.repository.CourseRepository;
import bg.trainingcenter.repository.DisciplineRepository;
import bg.trainingcenter.repository.RoomRepository;
import bg.trainingcenter.web.dto.CourseForm;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Номенклатури: дисциплини, зали и курсове
@Service
public class CatalogService {

    private static final Logger log = LogManager.getLogger(CatalogService.class);

    private final DisciplineRepository disciplineRepository;
    private final RoomRepository roomRepository;
    private final CourseRepository courseRepository;

    public CatalogService(DisciplineRepository disciplineRepository,
                          RoomRepository roomRepository,
                          CourseRepository courseRepository) {
        this.disciplineRepository = disciplineRepository;
        this.roomRepository = roomRepository;
        this.courseRepository = courseRepository;
    }

    // ---------- Дисциплини ----------

    public List<Discipline> findAllDisciplines() {
        return disciplineRepository.findAllByOrderByName();
    }

    @Transactional
    public Discipline createDiscipline(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Въведете име на дисциплината");
        }
        if (disciplineRepository.existsByNameIgnoreCase(clean)) {
            throw new IllegalArgumentException("Тази дисциплина вече съществува");
        }
        Discipline discipline = new Discipline();
        discipline.setName(clean);
        log.info("Добавена дисциплина {}", clean);
        return disciplineRepository.save(discipline);
    }

    // ---------- Зали ----------

    public List<Room> findAllRooms() {
        return roomRepository.findAllByOrderByName();
    }

    @Transactional
    public Room createRoom(String name, Integer capacity) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            throw new IllegalArgumentException("Въведете име на залата");
        }
        if (capacity == null || capacity < 1) {
            throw new IllegalArgumentException("Капацитетът трябва да е поне 1");
        }
        if (roomRepository.existsByNameIgnoreCase(clean)) {
            throw new IllegalArgumentException("Зала с това име вече съществува");
        }
        Room room = new Room();
        room.setName(clean);
        room.setCapacity(capacity);
        log.info("Добавена зала {} с капацитет {}", clean, capacity);
        return roomRepository.save(room);
    }

    // ---------- Курсове ----------

    public List<Course> findAllCourses() {
        return courseRepository.findAllByOrderByName();
    }

    public Course getCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Няма такъв курс"));
    }

    // Създава нов курс или променя съществуващ (ако form.id не е празно)
    @Transactional
    public Course saveCourse(CourseForm form) {
        Course course = form.getId() == null ? new Course() : getCourse(form.getId());
        course.setName(form.getName().trim());
        course.setLevel(form.getLevel());
        course.setHours(form.getHours());
        course.setPrice(form.getPrice());
        course.setDescription(form.getDescription());
        Course saved = courseRepository.save(course);
        log.info("Записан курс {} (id={})", saved.getName(), saved.getId());
        return saved;
    }

    // Обратното: от курс към форма, за да се попълни при редакция
    public CourseForm toForm(Course course) {
        CourseForm form = new CourseForm();
        form.setId(course.getId());
        form.setName(course.getName());
        form.setLevel(course.getLevel());
        form.setHours(course.getHours());
        form.setPrice(course.getPrice());
        form.setDescription(course.getDescription());
        return form;
    }
}