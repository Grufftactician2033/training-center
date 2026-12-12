package bg.trainingcenter.service;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Приключване на група и издаване на удостоверения
@Service
public class CertificateService {

    private static final Logger log = LogManager.getLogger(CertificateService.class);

    private final CertificateRepository certificateRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudyGroupRepository groupRepository;
    private final EnrollmentService enrollmentService;

    public CertificateService(CertificateRepository certificateRepository,
                              EnrollmentRepository enrollmentRepository,
                              StudyGroupRepository groupRepository,
                              EnrollmentService enrollmentService) {
        this.certificateRepository = certificateRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.groupRepository = groupRepository;
        this.enrollmentService = enrollmentService;
    }

    // Приключва групата: активните курсисти стават „Завършил“,
    // а тези без задължения получават удостоверение веднага.
    // Връща броя издадени удостоверения.
    @Transactional
    public int completeGroup(Long groupId) {
        StudyGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Няма такава група"));
        if (group.getStatus() == GroupStatus.COMPLETED) {
            throw new IllegalArgumentException("Групата вече е приключила");
        }
        group.setStatus(GroupStatus.COMPLETED);

        int issued = 0;
        for (Enrollment e : enrollmentRepository.findByGroupIdAndStatusOrderByStudentFullName(
                groupId, EnrollmentStatus.ACTIVE)) {
            e.setStatus(EnrollmentStatus.COMPLETED);
            if (canIssue(e)) {
                create(e);
                issued++;
            }
        }
        log.info("Група {} е приключена, издадени удостоверения: {}", group.getName(), issued);
        return issued;
    }

    // Издава удостоверение по-късно, например след като курсистът е доплатил
    @Transactional
    public Certificate issue(Long enrollmentId) {
        Enrollment e = enrollmentService.getEnrollment(enrollmentId);
        if (e.getStatus() != EnrollmentStatus.COMPLETED) {
            throw new IllegalArgumentException("Курсистът още не е завършил курса");
        }
        if (certificateRepository.existsByEnrollmentId(enrollmentId)) {
            throw new IllegalArgumentException("Удостоверението вече е издадено");
        }
        if (!canIssue(e)) {
            throw new IllegalArgumentException("Курсистът има неплатена сума");
        }
        return create(e);
    }

    // Удостоверение се дава само ако всичко е платено
    private boolean canIssue(Enrollment e) {
        return enrollmentService.toInfo(e).getDue().compareTo(BigDecimal.ZERO) == 0;
    }

    private Certificate create(Enrollment e) {
        Certificate c = new Certificate();
        c.setEnrollment(e);
        c.setIssuedAt(LocalDate.now());
        // Номер като TC-2026-00042 (годината и номерът на записването)
        c.setNumber(String.format("TC-%d-%05d", c.getIssuedAt().getYear(), e.getId()));
        log.info("Издадено удостоверение {}", c.getNumber());
        return certificateRepository.save(c);
    }

    // За таблицата в групата: номер на записване -> удостоверение
    public Map<Long, Certificate> byEnrollmentForGroup(Long groupId) {
        Map<Long, Certificate> map = new HashMap<>();
        for (Certificate c : certificateRepository.findByEnrollmentGroupId(groupId)) {
            map.put(c.getEnrollment().getId(), c);
        }
        return map;
    }

    // За „Моите курсове“: номер на записване -> удостоверение
    public Map<Long, Certificate> byEnrollment(List<Long> enrollmentIds) {
        Map<Long, Certificate> map = new HashMap<>();
        for (Long id : enrollmentIds) {
            certificateRepository.findByEnrollmentId(id).ifPresent(c -> map.put(id, c));
        }
        return map;
    }

    // Удостоверението може да се види от админ, организатор или от самия курсист
    public Certificate getForView(Long id, Authentication auth) {
        Certificate c = certificateRepository.findWithDetailsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Няма такова удостоверение"));
        boolean staff = auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_ORGANIZER"));
        boolean owner = c.getEnrollment().getStudent().getUsername().equals(auth.getName());
        if (!staff && !owner) {
            throw new AccessDeniedException("Това удостоверение не е ваше");
        }
        return c;
    }
}