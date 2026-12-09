package bg.trainingcenter.service;

import bg.trainingcenter.model.Discipline;
import bg.trainingcenter.model.Role;
import bg.trainingcenter.model.User;
import bg.trainingcenter.repository.DisciplineRepository;
import bg.trainingcenter.repository.UserRepository;
import bg.trainingcenter.web.dto.UserForm;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

// Бизнес логика за потребителите
@Service
public class UserService {

    private static final Logger log = LogManager.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DisciplineRepository disciplineRepository;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       DisciplineRepository disciplineRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.disciplineRepository = disciplineRepository;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional
    public User create(UserForm form) {
        if (userRepository.existsByUsername(form.getUsername())) {
            throw new IllegalArgumentException("Потребителското име вече е заето");
        }
        if (userRepository.existsByEmail(form.getEmail())) {
            throw new IllegalArgumentException("Този e-mail вече се използва");
        }
        User user = new User();
        user.setUsername(form.getUsername());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setFullName(form.getFullName());
        user.setEmail(form.getEmail());
        user.setPhone(form.getPhone());
        user.setRole(form.getRole());
        User saved = userRepository.save(user);
        log.info("Създаден потребител {} с роля {}", saved.getUsername(), saved.getRole());
        return saved;
    }

    // Админът създава само организатори и преподаватели (по заданието)
    public List<Role> rolesAdminCanCreate() {
        return List.of(Role.ORGANIZER, Role.LECTURER);
    }

    // ---------- Профили на преподаватели ----------

    public List<User> findLecturersWithDisciplines() {
        return userRepository.findWithDisciplinesByRoleOrderByFullName(Role.LECTURER);
    }

    public User getLecturer(Long id) {
        return userRepository.findWithDisciplinesById(id)
                .filter(u -> u.getRole() == Role.LECTURER)
                .orElseThrow(() -> new IllegalArgumentException("Няма такъв преподавател"));
    }

    // Заменя дисциплините на преподавателя с избраните
    @Transactional
    public void updateDisciplines(Long lecturerId, List<Long> disciplineIds) {
        User lecturer = getLecturer(lecturerId);
        List<Discipline> chosen = disciplineIds == null ? List.of() : disciplineRepository.findAllById(disciplineIds);
        lecturer.setDisciplines(new HashSet<>(chosen));
        log.info("Преподавател {} има {} дисциплини", lecturer.getUsername(), chosen.size());
    }
}