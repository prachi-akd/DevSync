package com.secureapi.scanner.scan.dto;

import com.secureapi.scanner.scan.ScanMode;
import com.secureapi.scanner.scan.ScanOptions;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ScanRequest(@NotNull Long targetId, @Size(max = 120) String name, @NotNull ScanMode mode,
		@Valid ScanOptions options) {
}
