package com.secureapi.scanner.finding.dto;

import com.secureapi.scanner.finding.ReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FindingReviewRequest(@NotNull ReviewStatus reviewStatus, @Size(max = 1000) String note) {
}
