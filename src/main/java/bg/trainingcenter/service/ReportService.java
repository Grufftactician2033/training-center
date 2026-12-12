package bg.trainingcenter.service;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Справки за период. Всяка справка е таблица (ReportTable),
// която се показва на страницата и може да се свали като CSV.
@Service
@Transactional(readOnly = true)
public class ReportService {

    public static final List<String> KEYS = List.of("groups", "attendance", "payments", "certificates");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final StudyGroupRepository groupRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamResultRepository resultRepository;
    private final PaymentRepository paymentRepository;
    private final CertificateRepository certificateRepository;
    private final EnrollmentService enrollmentService;

    public ReportService(StudyGroupRepository groupRepository,
                         EnrollmentRepository enrollmentRepository,
                         AttendanceRepository attendanceRepository,
                         ExamResultRepository resultRepository,
                         PaymentRepository paymentRepository,
                         CertificateRepository certificateRepository,
                         EnrollmentService enrollmentService) {
        this.groupRepository = groupRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.resultRepository = resultRepository;
        this.paymentRepository = paymentRepository;
        this.certificateRepository = certificateRepository;
        this.enrollmentService = enrollmentService;
    }

    // Всички справки наведнъж (за страницата)
    public List<ReportTable> all(LocalDate from, LocalDate to) {
        return KEYS.stream().map(key -> build(key, from, to)).toList();
    }

    // Една справка по ключ (за CSV файла)
    public ReportTable build(String key, LocalDate from, LocalDate to) {
        return switch (key) {
            case "groups" -> groups(from, to);
            case "attendance" -> attendance(from, to);
            case "payments" -> payments(from, to);
            case "certificates" -> certificates(from, to);
            default -> throw new IllegalArgumentException("Няма такава справка");
        };
    }

    // 1) Курсисти и свободни места по групи
    private ReportTable groups(LocalDate from, LocalDate to) {
        List<List<String>> rows = new ArrayList<>();
        long freeTotal = 0;
        for (StudyGroup g : groupRepository.findInPeriod(from, to)) {
            long taken = enrollmentService.countTaken(g.getId());
            long free = Math.max(g.getMaxStudents() - taken, 0);
            freeTotal += free;
            rows.add(List.of(g.getName(), g.getCourse().getName(), g.getLecturer().getFullName(),
                    period(g), g.getStatus().getLabel(),
                    String.valueOf(taken), String.valueOf(g.getMaxStudents()), String.valueOf(free)));
        }
        return new ReportTable("groups", "Курсисти и свободни места по групи",
                List.of("Група", "Курс", "Преподавател", "Период", "Статус", "Записани", "Места", "Свободни"),
                rows, "Групи: " + rows.size() + ", свободни места общо: " + freeTotal);
    }

    // 2) Присъствия и резултати по курс и преподавател
    private ReportTable attendance(LocalDate from, LocalDate to) {
        // Ключът е "курс|преподавател"; събираме сумите за всичките им групи
        Map<String, long[]> counts = new LinkedHashMap<>();   // групи, курсисти, присъствали, отбелязани
        Map<String, double[]> scores = new LinkedHashMap<>(); // сбор от проценти, брой резултати
        for (StudyGroup g : groupRepository.findInPeriod(from, to)) {
            String key = g.getCourse().getName() + "|" + g.getLecturer().getFullName();
            long[] c = counts.computeIfAbsent(key, k -> new long[4]);
            c[0]++;
            c[1] += enrollmentService.countTaken(g.getId());
            c[2] += attendanceRepository.countBySessionGroupIdAndPresentTrue(g.getId());
            c[3] += attendanceRepository.countBySessionGroupId(g.getId());
            double[] s = scores.computeIfAbsent(key, k -> new double[2]);
            for (ExamResult r : resultRepository.findByExamGroupId(g.getId())) {
                s[0] += r.getPoints().doubleValue() / r.getExam().getMaxPoints();
                s[1]++;
            }
        }
        List<List<String>> rows = new ArrayList<>();
        for (String key : counts.keySet()) {
            String[] parts = key.split("\\|");
            long[] c = counts.get(key);
            double[] s = scores.get(key);
            rows.add(List.of(parts[0], parts[1], String.valueOf(c[0]), String.valueOf(c[1]),
                    c[3] == 0 ? "–" : percent((double) c[2] / c[3]),
                    s[1] == 0 ? "–" : percent(s[0] / s[1])));
        }
        return new ReportTable("attendance", "Присъствия и резултати по курс и преподавател",
                List.of("Курс", "Преподавател", "Групи", "Курсисти", "Присъствия", "Среден резултат"),
                rows, "Присъствия = дял от отбелязаните присъствия; среден резултат = точки / максимум");
    }

    // 3) Платени и дължими суми
    private ReportTable payments(LocalDate from, LocalDate to) {
        List<List<String>> rows = new ArrayList<>();
        BigDecimal paidTotal = BigDecimal.ZERO;
        BigDecimal dueTotal = BigDecimal.ZERO;
        for (StudyGroup g : groupRepository.findInPeriod(from, to)) {
            for (Enrollment e : enrollmentRepository.findByGroupIdOrderByStudentFullName(g.getId())) {
                if (e.getStatus() == EnrollmentStatus.DROPPED) {
                    continue;
                }
                EnrollmentInfo info = enrollmentService.toInfo(e);
                paidTotal = paidTotal.add(info.getPaid());
                dueTotal = dueTotal.add(info.getDue());
                rows.add(List.of(e.getStudent().getFullName(), g.getCourse().getName(), g.getName(),
                        money(info.getPrice()), money(info.getPaid()), money(info.getDue())));
            }
        }
        BigDecimal inPeriod = paymentRepository.sumPaidBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        return new ReportTable("payments", "Платени и дължими суми",
                List.of("Курсист", "Курс", "Група", "Цена (лв.)", "Платено (лв.)", "Дължи (лв.)"),
                rows, "Платено общо: " + money(paidTotal) + " лв., дължимо общо: " + money(dueTotal)
                + " лв., постъпления в периода: " + money(inPeriod) + " лв.");
    }

    // 4) Завършили и издадени удостоверения
    private ReportTable certificates(LocalDate from, LocalDate to) {
        List<List<String>> rows = new ArrayList<>();
        for (Certificate c : certificateRepository.findByIssuedAtBetweenOrderByIssuedAt(from, to)) {
            Enrollment e = c.getEnrollment();
            rows.add(List.of(c.getNumber(), c.getIssuedAt().format(DATE), e.getStudent().getFullName(),
                    e.getGroup().getCourse().getName(), e.getGroup().getName()));
        }
        return new ReportTable("certificates", "Завършили и издадени удостоверения",
                List.of("Номер", "Дата", "Курсист", "Курс", "Група"),
                rows, "Издадени удостоверения: " + rows.size());
    }

    // Превръща справката в CSV текст. Разделителят е ";", защото така
    // българският Excel отваря файла направо в колони.
    public String toCsv(ReportTable table) {
        StringBuilder sb = new StringBuilder();
        sb.append(csvLine(table.headers()));
        for (List<String> row : table.rows()) {
            sb.append(csvLine(row));
        }
        return sb.toString();
    }

    private String csvLine(List<String> values) {
        List<String> cells = new ArrayList<>();
        for (String v : values) {
            // Слагаме всяка стойност в кавички, а кавичките в нея ги удвояваме
            cells.add("\"" + v.replace("\"", "\"\"") + "\"");
        }
        return String.join(";", cells) + "\r\n";
    }

    private String period(StudyGroup g) {
        return g.getStartDate().format(DATE) + " – " + g.getEndDate().format(DATE);
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String percent(double value) {
        return Math.round(value * 100) + "%";
    }
}