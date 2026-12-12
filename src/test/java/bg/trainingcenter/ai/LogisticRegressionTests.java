package bg.trainingcenter.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Unit тест на самия алгоритъм, без Spring и без база данни
class LogisticRegressionTests {

    @Test
    void learnsSimpleRule() {
        // Правило: ако признакът е малък (под 0.5), отговорът е 1
        List<double[]> x = List.of(new double[]{0.0}, new double[]{0.1}, new double[]{0.2}, new double[]{0.3},
                new double[]{0.7}, new double[]{0.8}, new double[]{0.9}, new double[]{1.0});
        List<Integer> y = List.of(1, 1, 1, 1, 0, 0, 0, 0);

        LogisticRegression model = new LogisticRegression();
        model.train(x, y, 3000, 1.0);

        assertTrue(model.predict(new double[]{0.05}) > 0.8);
        assertTrue(model.predict(new double[]{0.95}) < 0.2);
        assertEquals(1.0, model.accuracy(x, y));
        assertTrue(model.getWeights()[0] < 0);
    }
}