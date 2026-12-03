package com.secureapi.scanner.engine.generation;

import com.secureapi.scanner.engine.test.TestCase;
import java.util.List;

/**
 * @param prunedLegitimate candidate combinations skipped because the attacker is legitimately
 * authorized (always 0 for the baseline, which cannot tell)
 */
public record GeneratedTests(List<TestCase> tests, int candidates, int prunedLegitimate) {
}
