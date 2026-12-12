package bg.trainingcenter.repository;

import bg.trainingcenter.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByEnrollmentIdOrderByPaidAt(Long enrollmentId);

    // Сбор на всички плащания по едно записване (0, ако няма плащания).
    // @Query е заявка на JPQL: прилича на SQL, но работи с Java класовете.
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.enrollment.id = :enrollmentId")
    BigDecimal sumByEnrollmentId(@Param("enrollmentId") Long enrollmentId);

    // Сбор на плащанията, направени в периода (за справката)
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.paidAt >= :from and p.paidAt < :to")
    BigDecimal sumPaidBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}