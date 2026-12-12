package bg.trainingcenter.ai;

import java.util.List;

// Логистична регресия - прост модел за машинно обучение, който дава вероятност от 0 до 1.
//
// Формула: вероятност = sigmoid(bias + w1*x1 + w2*x2 + ... )
// sigmoid(z) = 1 / (1 + e^(-z)) превръща всяко число в стойност между 0 и 1.
//
// "Обучението" търси такива тегла w и bias, при които моделът греши най-малко
// върху примерите, за които знаем отговора (метод "градиентно спускане").
public class LogisticRegression {

    private double[] weights;
    private double bias;

    // x = примери (всеки е масив от признаци), y = верните отговори (0 или 1)
    public void train(List<double[]> x, List<Integer> y, int epochs, double learningRate) {
        int features = x.get(0).length;
        weights = new double[features];
        bias = 0;
        int n = x.size();

        for (int epoch = 0; epoch < epochs; epoch++) {
            double[] gradW = new double[features];
            double gradB = 0;
            // За всеки пример: колко се е объркал моделът (прогноза - истина)
            for (int i = 0; i < n; i++) {
                double error = predict(x.get(i)) - y.get(i);
                for (int j = 0; j < features; j++) {
                    gradW[j] += error * x.get(i)[j];
                }
                gradB += error;
            }
            // Местим теглата малко в посока, която намалява грешката
            for (int j = 0; j < features; j++) {
                weights[j] -= learningRate * gradW[j] / n;
            }
            bias -= learningRate * gradB / n;
        }
    }

    // Вероятност (0..1) примерът да е от клас 1
    public double predict(double[] features) {
        double z = bias;
        for (int j = 0; j < features.length; j++) {
            z += weights[j] * features[j];
        }
        return 1.0 / (1.0 + Math.exp(-z));
    }

    // Дял верни отговори, ако приемем, че вероятност >= 0.5 означава "1"
    public double accuracy(List<double[]> x, List<Integer> y) {
        int correct = 0;
        for (int i = 0; i < x.size(); i++) {
            int predicted = predict(x.get(i)) >= 0.5 ? 1 : 0;
            if (predicted == y.get(i)) {
                correct++;
            }
        }
        return x.isEmpty() ? 0 : (double) correct / x.size();
    }

    public double[] getWeights() {
        return weights.clone();
    }

    public double getBias() {
        return bias;
    }
}