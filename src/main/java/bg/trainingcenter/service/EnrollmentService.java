package bg.trainingcenter.service;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

// Записване на курсисти в групи и плащания
@Service
public class EnrollmentService {

    private static final Logger log = LogManager.getLogger(EnrollmentService.class);

    private final EnrollmentRepository enrollmentRepository;
    private final PaymentRepository paymentRepository;
    private final StudyGroupRepository groupRepository;
    private final UserRepository userRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             PaymentRepository paymentRepository,
                             StudyGroupRepository groupRepository,
                             UserRepository userRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.paymentRepository = paymentRepository;
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
    }

    public List<User> findStudents() {
        return userRepository.findByRoleOrderByFullName(Role.STUDENT);
    }

    public User getStudent(Long id) {
        return userRepository.findById(id)
                .filter(u -> u.getRole() == Role.STUDENT)
                .orElseThrow(() -> new IllegalArgumentException("Няма такъв курсист"));
    }

    // Групите, в които още може да се записва
    public List<StudyGroup> findOpenGroups() {
        return groupRepository.findByStatusNotOrderByStartDate(GroupStatus.COMPLETED);
    }

    // Колко места са заети (отказалите се не се броят)
    public long countTaken(Long groupId) {
        return enrollmentRepository.countByGroupIdAndStatusNot(groupId, EnrollmentStatus.DROPPED);
    }

    @Transactional
    public Enrollment enroll(Long studentId, Long groupId) {
        User student = getStudent(studentId);
        StudyGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Няма такава група"));
        if (group.getStatus() == GroupStatus.COMPLETED) {
            throw new IllegalArgumentException("Групата е приключила");
        }
        if (countTaken(groupId) >= group.getMaxStudents()) {
            throw new IllegalArgumentException("Няма свободни места в групата");
        }

        // Ако се е отказал по-рано, просто го връщаме (в базата може само едно записване на курсист в група)
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndGroupId(studentId, groupId)
                .orElse(null);
        if (enrollment != null) {
            if (enrollment.getStatus() != EnrollmentStatus.DROPPED) {
                throw new IllegalArgumentException("Курсистът вече е записан в тази група");
            }
            enrollment.setStatus(EnrollmentStatus.ACTIVE);
        } else {
            enrollment = new Enrollment();
            enrollment.setStudent(student);
            enrollment.setGroup(group);
            enrollment = enrollmentRepository.save(enrollment);
        }
        log.info("Курсист {} е записан в група {}", student.getUsername(), group.getName());
        return enrollment;
    }

    @Transactional
    public void drop(Long enrollmentId) {
        Enrollment enrollment = getEnrollment(enrollmentId);
        enrollment.setStatus(EnrollmentStatus.DROPPED);
        log.info("Записване {} е прекратено", enrollmentId);
    }

    @Transactional
    public Payment addPayment(Long enrollmentId, BigDecimal amount, String note) {
        Enrollment enrollment = getEnrollment(enrollmentId);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумата трябва да е по-голяма от 0");
        }
        EnrollmentInfo info = toInfo(enrollment);
        if (amount.compareTo(info.getDue()) > 0) {
            throw new IllegalArgumentException("Сумата е по-голяма от дължимото (" + info.getDue() + " лв.)");
        }
        Payment payment = new Payment();
        payment.setEnrollment(enrollment);
        payment.setAmount(amount);
        payment.setNote(note);
        log.info("Плащане {} лв. по записване {}", amount, enrollmentId);
        return paymentRepository.save(payment);
    }

    public List<EnrollmentInfo> infoForStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdOrderByEnrolledAtDesc(studentId)
                .stream().map(this::toInfo).toList();
    }

    public List<EnrollmentInfo> infoForGroup(Long groupId) {
        return enrollmentRepository.findByGroupIdOrderByStudentFullName(groupId)
                .stream().map(this::toInfo).toList();
    }

    public List<Payment> findPayments(Long enrollmentId) {
        return paymentRepository.findByEnrollmentIdOrderByPaidAt(enrollmentId);
    }

    public Enrollment getEnrollment(Long id) {
        return enrollmentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Няма такова записване"));
    }

    private EnrollmentInfo toInfo(Enrollment enrollment) {
        BigDecimal price = enrollment.getGroup().getCourse().getPrice();
        BigDecimal paid = paymentRepository.sumByEnrollmentId(enrollment.getId());
        return new EnrollmentInfo(enrollment, price, paid);
    }
}