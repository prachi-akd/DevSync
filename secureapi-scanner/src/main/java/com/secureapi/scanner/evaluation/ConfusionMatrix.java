package com.secureapi.scanner.evaluation;

/**
 * Detection quality. Ratios are {@code null} when undefined (e.g. precision with no positives) so
 * they are not mistaken for 0.
 */
public record ConfusionMatrix(int truePositives, int falsePositives, int falseNegatives, int trueNegatives,
		Double precision, Double recall, Double f1, Double accuracy, Double falsePositiveRate) {

	public static ConfusionMatrix of(int tp, int fp, int fn, int tn) {
		Double precision = ratio(tp, tp + fp);
		Double recall = ratio(tp, tp + fn);
		Double f1;
		if (tp + fp + fn == 0) {
			f1 = null;
		}
		else if (tp == 0) {
			f1 = 0.0;
		}
		else {
			f1 = round(2.0 * tp / (2.0 * tp + fp + fn));
		}
		return new ConfusionMatrix(tp, fp, fn, tn, precision, recall, f1, ratio(tp + tn, tp + fp + fn + tn),
				ratio(fp, fp + tn));
	}

	public ConfusionMatrix plus(ConfusionMatrix other) {
		return of(truePositives + other.truePositives, falsePositives + other.falsePositives,
				falseNegatives + other.falseNegatives, trueNegatives + other.trueNegatives);
	}

	public static ConfusionMatrix empty() {
		return of(0, 0, 0, 0);
	}

	private static Double ratio(int numerator, int denominator) {
		return denominator == 0 ? null : round((double) numerator / denominator);
	}

	private static double round(double value) {
		return Math.round(value * 10000.0) / 10000.0;
	}
}
