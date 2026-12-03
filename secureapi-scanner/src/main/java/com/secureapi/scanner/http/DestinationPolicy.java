package com.secureapi.scanner.http;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * Restricts where the scanner may send requests. Link-local, wildcard and multicast destinations
 * (including the cloud instance metadata service at 169.254.169.254) are always refused so a target
 * URL cannot be used to reach the scanner host's credentials. Loopback and private ranges are
 * refused unless explicitly allowed.
 */
public final class DestinationPolicy {

	private final boolean allowPrivateNetworks;

	public DestinationPolicy(boolean allowPrivateNetworks) {
		this.allowPrivateNetworks = allowPrivateNetworks;
	}

	/** @return {@code null} if allowed, otherwise the reason for refusal */
	public String check(URI uri) {
		String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
		if (!scheme.equals("http") && !scheme.equals("https")) {
			return "Only http and https URLs are allowed";
		}
		String host = uri.getHost();
		if (host == null || host.isBlank()) {
			return "URL has no host";
		}
		InetAddress[] addresses;
		try {
			addresses = InetAddress.getAllByName(host);
		}
		catch (UnknownHostException ex) {
			return "Unknown host " + host;
		}
		for (InetAddress address : addresses) {
			if (address.isLinkLocalAddress() || address.isAnyLocalAddress() || address.isMulticastAddress()) {
				return "Destination " + host + " is not allowed (link-local, wildcard or multicast address)";
			}
			if (!allowPrivateNetworks && (address.isLoopbackAddress() || address.isSiteLocalAddress()
					|| isUniqueLocalIpv6(address))) {
				return "Destination " + host + " is a private address and private networks are disabled";
			}
		}
		return null;
	}

	private static boolean isUniqueLocalIpv6(InetAddress address) {
		byte[] bytes = address.getAddress();
		return bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;
	}
}
