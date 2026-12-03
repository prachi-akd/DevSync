package com.secureapi.scanner.discovery;

import tools.jackson.databind.JsonNode;

/** An object as it appeared in a collection response for one account. */
public record ObservedObject(String id, String uuid, String ownerIdentity, JsonNode body) {
}
