package bg.trainingcenter.ai;

// Данни за обучения модел (показват се на страницата „AI модел“)
public record ModelInfo(int starterSamples, int historySamples, int testSamples,
                        double testAccuracy, double[] weights, double bias) {

    public int totalSamples() {
        return starterSamples + historySamples;
    }

    public long accuracyPercent() {
        return Math.round(testAccuracy * 100);
    }
}