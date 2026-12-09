package bg.trainingcenter.security;

import bg.trainingcenter.model.User;
import bg.trainingcenter.repository.UserRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

// Казва на Spring Security как да намери потребител по потребителско име
@Service
public class AppUserDetailsService implements UserDetailsService {

    private static final Logger log = LogManager.getLogger(AppUserDetailsService.class);

    private final UserRepository userRepository;

    public AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Опит за вход с несъществуващ потребител: {}", username);
                    return new UsernameNotFoundException("Няма такъв потребител");
                });
        log.info("Вход на потребител {} с роля {}", username, user.getRole());
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }
}