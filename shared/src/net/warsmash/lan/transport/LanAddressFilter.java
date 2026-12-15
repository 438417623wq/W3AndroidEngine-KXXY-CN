package net.warsmash.lan.transport;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.Locale;

/** Which interfaces and addresses may carry LAN play on a phone: Wi-Fi, Ethernet and VPN overlays, not mobile data. */
public final class LanAddressFilter {
	private static final String[] MOBILE_DATA = { "rmnet", "ccmni", "pdp", "dummy", "v4-" };
	/** Virtual private network interfaces; the overlays of Tailscale-like services run on them. */
	private static final String[] OVERLAY = { "tun", "wg", "tailscale", "ipsec" };

	private LanAddressFilter() {
	}

	public static boolean isMobileData(final String interfaceName) {
		return startsWithAny(interfaceName, MOBILE_DATA);
	}

	public static boolean isOverlay(final String interfaceName) {
		return startsWithAny(interfaceName, OVERLAY);
	}

	/** The shared address space 100.64.0.0/10 that overlay networks hand out. */
	public static boolean isCarrierGradeNat(final InetAddress address) {
		if (!(address instanceof Inet4Address)) {
			return false;
		}
		final byte[] b = address.getAddress();
		return ((b[0] & 0xFF) == 100) && ((b[1] & 0xC0) == 0x40);
	}

	/** Site-local anywhere; the shared range only on a VPN interface, where it is the overlay's own address. */
	public static boolean isLanAddress(final String interfaceName, final InetAddress address) {
		return address.isSiteLocalAddress() || (isOverlay(interfaceName) && isCarrierGradeNat(address));
	}

	private static boolean startsWithAny(final String name, final String[] prefixes) {
		final String lower = name.toLowerCase(Locale.ROOT);
		for (final String prefix : prefixes) {
			if (lower.startsWith(prefix)) {
				return true;
			}
		}
		return false;
	}
}
