package bg.trainingcenter.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Включва задачите по график (@Scheduled), например ежедневните известия
@Configuration
@EnableScheduling
public class SchedulingConfig {
}