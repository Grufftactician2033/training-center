package bg.trainingcenter.ai;

import bg.trainingcenter.model.Enrollment;
import bg.trainingcenter.model.EnrollmentStatus;
import bg.trainingcenter.repository.EnrollmentRepository;
import bg.trainingcenter.service.EnrollmentInfo;
import bg.trainingcenter.service.EnrollmentService;
import bg.trainingcenter.service.TeachingService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;

// AI функционалност: прогноза за риска курсист да се откаже от курса.
//
// Признаци (всички от 0 до 1):
//   1) дял на присъствията, 2) среден резултат от изпитите, 3) платена част от цената.
// Моделът се обучава върху начални примери (resources/ai/training-data.csv)
// плюс реалните приключили записвания от базата: "Завършил" = 0, "Отказал се" = 1.
@Service
@Transactional(readOnly = true)
public class RiskService {

    private static final Logger log = LogManager.getLogger(RiskService.class);

    // Ако още няма изпити, приемаме среден резултат 70% (неутрална стойност)
    static final double NO_EXAMS_SCORE = 0.7;
    public static final String[] FEATURE_NAMES = {"Присъствия", "Среден резултат", "Платена част"};

    private final TeachingService teachingService;
    private final EnrollmentService enrollmentService;
    private final EnrollmentRepository enrollmentRepository;

    private LogisticRegression model;
    private ModelInfo modelInfo;

    public RiskService(TeachingService teachingService, EnrollmentService enrollmentService,
                       EnrollmentRepository enrollmentRepository) {
        this.teachingService = teachingService;
        this.enrollmentService = enrollmentService;
        this.enrollmentRepository = enrollmentRepository;
    }

    // ---------- Признаци ----------

    public double[] features(Enrollment e) {
        double attendance = teachingService.attendanceRate(e.getId());
        Double score = teachingService.averageScore(e.getId());
        EnrollmentInfo info = enrollmentService.toInfo(e);
        double paid = info.getPrice().signum() == 0 ? 1.0
                : info.getPaid().divide(info.getPrice(), 4, RoundingMode.HALF_UP).min(BigDecimal.ONE).doubleValue();
        return new double[]{attendance, score == null ? NO_EXAMS_SCORE : score, paid};
    }

    // ---------- Прогноза ----------

    public RiskInfo predict(Enrollment e) {
        double[] x = features(e);
        return new RiskInfo(model().predict(x), reasons(x));
    }

    // Прогноза за всички активни курсисти в група: номер на записване -> риск
    public Map<Long, RiskInfo> forGroup(Long groupId) {
        Map<Long, RiskInfo> map = new HashMap<>();
        for (Enrollment e : enrollmentRepository.findByGroupIdAndStatusOrderByStudentFullName(
                groupId, EnrollmentStatus.ACTIVE)) {
            map.put(e.getId(), predict(e));
        }
        return map;
    }

    // Обяснение с думи: кои признаци са под нормата
    private String reasons(double[] x) {
        List<String> list = new ArrayList<>();
        if (x[0] < 0.7) {
            list.add("ниски присъствия (" + Math.round(x[0] * 100) + "%)");
        }
        if (x[1] < 0.6) {
            list.add("слаби резултати (" + Math.round(x[1] * 100) + "%)");
        }
        if (x[2] < 0.5) {
            list.add("неплатена сума");
        }
        return list.isEmpty() ? "няма тревожни признаци" : String.join(", ", list);
    }

    // ---------- Обучение ----------

    public synchronized ModelInfo getModelInfo() {
        model();
        return modelInfo;
    }

    // Моделът се обучава при първото използване
    private synchronized LogisticRegression model() {
        if (model == null) {
            retrain();
        }
        return model;
    }

    public synchronized ModelInfo retrain() {
        List<double[]> x = new ArrayList<>();
        List<Integer> y = new ArrayList<>();
        int starter = loadStarterData(x, y);
        int history = loadHistory(x, y);

        // Разбъркваме примерите и делим 80% за обучение и 20% за проверка
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < x.size(); i++) {
            order.add(i);
        }
        Collections.shuffle(order, new Random(7));
        int trainSize = (int) (x.size() * 0.8);
        List<double[]> trainX = new ArrayList<>();
        List<Integer> trainY = new ArrayList<>();
        List<double[]> testX = new ArrayList<>();
        List<Integer> testY = new ArrayList<>();
        for (int k = 0; k < order.size(); k++) {
            int i = order.get(k);
            if (k < trainSize) {
                trainX.add(x.get(i));
                trainY.add(y.get(i));
            } else {
                testX.add(x.get(i));
                testY.add(y.get(i));
            }
        }
        LogisticRegression check = new LogisticRegression();
        check.train(trainX, trainY, 3000, 1.0);
        double accuracy = check.accuracy(testX, testY);

        // Окончателният модел се учи от всички примери
        LogisticRegression trained = new LogisticRegression();
        trained.train(x, y, 3000, 1.0);
        model = trained;
        modelInfo = new ModelInfo(starter, history, testX.size(), accuracy, trained.getWeights(), trained.getBias());
        log.info("AI моделът е обучен: {} примера ({} от историята), точност {}%",
                x.size(), history, modelInfo.accuracyPercent());
        return modelInfo;
    }

    // Чете CSV файла с началните примери
    private int loadStarterData(List<double[]> x, List<Integer> y) {
        int count = 0;
        ClassPathResource file = new ClassPathResource("ai/training-data.csv");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // Пропускаме коментарите (#) и заглавния ред
                if (line.isBlank() || line.startsWith("#") || line.startsWith("attendance")) {
                    continue;
                }
                String[] p = line.split(",");
                x.add(new double[]{Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2])});
                y.add(Integer.parseInt(p[3].trim()));
                count++;
            }
        } catch (IOException e) {
            throw new IllegalStateException("Не може да се прочете ai/training-data.csv", e);
        }
        return count;
    }

    // Добавя реалните приключили записвания от базата
    private int loadHistory(List<double[]> x, List<Integer> y) {
        int count = 0;
        for (Enrollment e : enrollmentRepository.findByStatus(EnrollmentStatus.COMPLETED)) {
            x.add(features(e));
            y.add(0);
            count++;
        }
        for (Enrollment e : enrollmentRepository.findByStatus(EnrollmentStatus.DROPPED)) {
            x.add(features(e));
            y.add(1);
            count++;
        }
        return count;
    }
}