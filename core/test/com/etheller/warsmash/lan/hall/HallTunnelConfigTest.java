package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class HallTunnelConfigTest {
	@Test void udpPreferenceKeepsTcpRelayAndExistingLatencyPolicy() throws Exception {
		final HallInvite invite = HallInvite.create("tcp://relay.example.com:11010", "Test", "");
		final String low = HallTunnelConfig.build("test", invite, "secret", "Alice", true);
		assertTrue(low.contains("uri = \"tcp://relay.example.com:11010\""));
		assertFalse(low.contains("udp://relay.example.com"));
		assertTrue(low.contains("default_protocol = \"udp\""));
		assertTrue(low.contains("latency_first = true"));
		assertTrue(low.contains("disable_p2p = false"));
		assertTrue(low.contains("disable_udp_hole_punching = false"));
		assertTrue(low.contains("mtu = " + HallTunnelConfig.MTU));
		assertTrue(low.contains("dhcp = true"));
	}

	@Test void legacyEntryPointIsBaselineFallbackWithoutProtocolOverride() throws Exception {
		final HallInvite invite = HallInvite.create("tcp://relay.example.com:11010", "Test", "");
		final String baseline = HallTunnelConfig.build("test", invite, "secret", "Alice");
		assertEquals(baseline, HallTunnelConfig.build("test", invite, "secret", "Alice", false));
		assertFalse(baseline.contains("default_protocol"));
		assertTrue(baseline.contains("uri = \"tcp://relay.example.com:11010\""));
	}
}
