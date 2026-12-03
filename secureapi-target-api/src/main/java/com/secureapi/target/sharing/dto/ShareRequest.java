package com.secureapi.target.sharing.dto;

import com.secureapi.target.sharing.SharePermission;
import jakarta.validation.constraints.NotNull;

public record ShareRequest(@NotNull Long userId, @NotNull SharePermission permission) {
}
