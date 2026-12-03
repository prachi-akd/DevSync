package com.secureapi.scanner.spec.model;

/** A path, query or header parameter declared by the specification. */
public record DiscoveredParameter(String name, String in, boolean required, String type, String format) {
}
