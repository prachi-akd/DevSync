package com.secureapi.scanner.scan;

import com.secureapi.scanner.ownership.OwnershipSource;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.EnumSet;
import java.util.Set;

/**
 * Tunable scan behaviour. Null fields take the defaults in {@link #normalized()}.
 */
public record ScanOptions(
		@Schema(description = "Ownership sources used by the ownership-aware scanner (ablation). Default: all")
		Set<OwnershipSource> ownershipSources,
		@Schema(description = "Treat objects seen in another user's listing as legitimately shared when no "
				+ "authoritative source says otherwise. Default: true")
		Boolean trustObservedAccess,
		@Schema(description = "For string identifiers, also test the UUID form of each object. Default: true")
		Boolean testUuidVariants,
		@Schema(description = "Baseline: also try integer IDs adjacent to observed ones. Default: true")
		Boolean neighborEnumeration,
		@Schema(description = "Run PUT/PATCH/DELETE/POST tests (they modify target data). Default: true")
		Boolean includeMutatingTests,
		@Schema(description = "Reset the target before each run (needs a reset endpoint). Default: true")
		Boolean resetBeforeRun,
		@Schema(description = "Reset the target before every mutating test so tests cannot affect each other. "
				+ "Default: true")
		Boolean isolateMutatingTests,
		@Schema(description = "Delay between requests in milliseconds. Default: 0") @Min(0) @Max(5000) Integer requestDelayMs,
		@Schema(description = "Hard cap on requests per scan") @Min(10) @Max(100000) Integer maxRequests) {

	public static ScanOptions defaults() {
		return new ScanOptions(null, null, null, null, null, null, null, null, null).normalized();
	}

	public ScanOptions normalized() {
		return new ScanOptions(
				ownershipSources == null || ownershipSources.isEmpty() ? EnumSet.allOf(OwnershipSource.class)
						: EnumSet.copyOf(ownershipSources),
				trustObservedAccess == null || trustObservedAccess,
				testUuidVariants == null || testUuidVariants,
				neighborEnumeration == null || neighborEnumeration,
				includeMutatingTests == null || includeMutatingTests,
				resetBeforeRun == null || resetBeforeRun,
				isolateMutatingTests == null || isolateMutatingTests,
				requestDelayMs == null ? 0 : requestDelayMs,
				maxRequests);
	}
}
