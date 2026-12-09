package bg.trainingcenter.service;

import bg.trainingcenter.model.Role;
import bg.trainingcenter.model.User;
import bg.trainingcenter.repository.UserRepository;
import bg.trainingcenter.web.dto.UserForm;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Бизнес логика за потребителите
@Service
public class UserService {

    private static final Logger log = LogManager.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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
}