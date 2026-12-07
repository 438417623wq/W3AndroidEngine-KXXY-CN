package com.etheller.warsmash.lan.hall;

import java.util.Locale;

/**
 * The EasyTier configuration of one hall member: the network name and secret that make the hall, the relay node that
 * carries it and the name other members see. The address inside the hall is not fixed here: EasyTier's own DHCP gives
 * every member a free one, so two phones can never take the same address; the VPN interface follows the address it is
 * given.
 */
public final class HallTunnelConfig {
	/** The subnet EasyTier bootstraps a hall's addresses in, and the only route the VPN interface carries. */
	public static final String SUBNET = "10.126.126.0/24";
	public static final int PREFIX = 24;
	public static final int MTU = 1420;
	/** The address the interface carries until DHCP has given the real one; inside the hall's subnet. */
	public static final String PLACEHOLDER_ADDRESS = "10.126.126.254";
	private static final String INSTANCE_PREFIX = "w3hall";

	private HallTunnelConfig() {
	}

	/** The instance name EasyTier knows this phone's hall by; one instance is running at a time. */
	public static String instanceName(final String hallId) {
		return INSTANCE_PREFIX + "_" + hallId.toLowerCase(Locale.ROOT);
	}

	public static String build(final String instanceName, final HallInvite invite, final String networkSecret,
			final String hostname) {
		return build(instanceName, invite, networkSecret, hostname, false);
	}

	/** UDP is a preference for peer connections; the invitation's relay URI is always kept intact. */
	public static String build(final String instanceName, final HallInvite invite, final String networkSecret,
			final String hostname, final boolean lowLatency) {
		final StringBuilder toml = new StringBuilder(512);
		toml.append("instance_name = \"").append(escape(instanceName)).append("\"\n");
		toml.append("hostname = \"").append(escape(hostname)).append("\"\n");
		// The hall's addresses come from EasyTier's DHCP, which keeps the members apart.
		toml.append("dhcp = true\n");
		toml.append("\n[network_identity]\n");
		toml.append("network_name = \"").append(escape(invite.networkName())).append("\"\n");
		toml.append("network_secret = \"").append(escape(networkSecret)).append("\"\n");
		toml.append("\n[[peer]]\n");
		toml.append("uri = \"").append(escape(invite.node())).append("\"\n");
		toml.append("\n[flags]\n");
		toml.append("latency_first = true\n");
		toml.append("mtu = ").append(MTU).append('\n');
		toml.append("multi_thread = true\n");
		toml.append("disable_p2p = false\n");
		toml.append("disable_udp_hole_punching = false\n");
		if (lowLatency) {
			toml.append("default_protocol = \"udp\"\n");
		}
		return toml.toString();
	}

	private static String escape(final String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
