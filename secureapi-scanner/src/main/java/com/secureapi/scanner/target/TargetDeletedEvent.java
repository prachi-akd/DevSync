package com.secureapi.scanner.target;

/** Published inside the deleting transaction so dependent modules can remove their data. */
public record TargetDeletedEvent(Long targetId) {
}
