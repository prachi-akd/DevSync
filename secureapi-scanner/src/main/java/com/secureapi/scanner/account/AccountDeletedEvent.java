package com.secureapi.scanner.account;

public record AccountDeletedEvent(Long targetId, Long accountId) {
}
