package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * What EasyTier reports is a map of instance name to {@code NetworkInstanceRunningInfo}, whose addresses are protobuf
 * Ipv4Inet values: the address is the host byte order integer that {@code Ipv4Addr} carries. These samples follow that
 * shape, one with a peer reached directly and one through the relay.
 */
class HallNetworkInfoTest {
	private static final String SELF_LATER = "{\"w3hall_abc\":{\"running\":true,\"my_node_info\":{\"virtual_ipv4\":"
			+ "{\"address\":{\"addr\":168430090},\"network_length\":24},\"hostname\":\"Alice\"},\"routes\":[]}}";

	private static final String SELF_NUMBER = "{\"w3hall_abc\":{\"running\":true,\"my_node_info\":{\"virtual_ipv4\":"
			+ "{\"address\":{\"addr\":176061954},\"network_length\":24}},\"routes\":[]}}";

	private static final String TWO_MEMBERS = "{\"w3hall_abc\":{\"running\":true,"
			+ "\"my_node_info\":{\"virtual_ipv4\":{\"address\":{\"addr\":176061955},\"network_length\":24}},"
			+ "\"routes\":["
			+ "{\"peer_id\":2,\"ipv4_addr\":{\"address\":{\"addr\":176061956},\"network_length\":24},"
			+ "\"cost\":1,\"path_latency\":12,\"hostname\":\"Bob\"},"
			+ "{\"peer_id\":3,\"ipv4_addr\":{\"address\":{\"addr\":176061957},\"network_length\":24},"
			+ "\"cost\":2,\"path_latency\":48,\"hostname\":\"Carol\"}]}}";

	@Test
	void anAddressGivenAsANumberIsReadAsAnIpv4Address() {
		// 168430090 is 0x0A0A0A0A: 10.10.10.10, outside the hall's subnet.
		final HallNetworkInfo.Report report = HallNetworkInfo.read(SELF_LATER, "w3hall_abc", "Alice");
		assertEquals(HallStatus.CONNECTING, report.status);
		assertNull(report.virtualIp);
	}

	@Test
	void aPackedAddressInTheHallSubnetIsOnline() {
		final HallNetworkInfo.Report report = HallNetworkInfo.read(SELF_NUMBER, "w3hall_abc", "Alice");
		assertEquals(HallStatus.ONLINE, report.status);
		assertEquals("10.126.126.2", report.virtualIp);
		assertEquals(1, report.members.size());
		assertTrue(report.members.get(0).self());
	}

	@Test
	void membersCarryTheirNamesAddressesAndHopCount() {
		final HallNetworkInfo.Report report = HallNetworkInfo.read(TWO_MEMBERS, "w3hall_abc", "Alice");
		assertEquals(HallStatus.ONLINE, report.status);
		assertEquals(3, report.members.size());
		assertTrue(report.members.get(0).self());
		HallMember bob = null;
		HallMember carol = null;
		for (final HallMember member : report.members) {
			if ("Bob".equals(member.name())) {
				bob = member;
			}
			else if ("Carol".equals(member.name())) {
				carol = member;
			}
		}
		assertEquals("10.126.126.4", bob.address());
		assertTrue(bob.direct());
		assertEquals(12, bob.latencyMs());
		assertEquals("10.126.126.5", carol.address());
		assertFalse(carol.direct());
		assertEquals(48, carol.latencyMs());
		assertTrue(report.relayed);
	}

	@Test
	void theApiEnvelopeIsAccepted() {
		final JsonObject inner = JsonParser.parseString(TWO_MEMBERS).getAsJsonObject();
		final JsonObject envelope = new JsonObject();
		envelope.add("map", inner);
		final HallNetworkInfo.Report report = HallNetworkInfo.read(envelope.toString(), "w3hall_abc", "Alice");
		assertEquals(HallStatus.ONLINE, report.status);
		assertEquals(3, report.members.size());
	}

	@Test
	void nothingReportedIsStillConnecting() {
		assertEquals(HallStatus.CONNECTING, HallNetworkInfo.read(null, "w3hall_abc", "Alice").status);
		assertFalse(HallNetworkInfo.read(null, "w3hall_abc", "Alice").reported);
		assertEquals(HallStatus.CONNECTING, HallNetworkInfo.read("not json", "w3hall_abc", "Alice").status);
		assertEquals(HallStatus.CONNECTING, HallNetworkInfo.read("{}", "w3hall_abc", "Alice").status);
	}

	@Test
	void aStoppedInstanceIsAFailure() {
		final String stopped = "{\"w3hall_abc\":{\"running\":false,\"error_msg\":\"connector failed\"}}";
		final HallNetworkInfo.Report report = HallNetworkInfo.read(stopped, "w3hall_abc", "Alice");
		assertEquals(HallStatus.FAILED, report.status);
		assertEquals("connector failed", report.error);
	}

	@Test
	void latencyFirstCostAndNextHopDetermineRelayTransport() {
		final String json = report("{\"peer_id\":2,\"cost\":1,\"cost_latency_first\":2,"
				+ "\"next_hop_peer_id_latency_first\":4,\"path_latency_latency_first\":48,"
				+ "\"ipv4_addr\":{\"address\":{\"addr\":176061956}},\"hostname\":\"Bob\"}",
				"{\"peer\":{\"peer_id\":2,\"conns\":[{\"tunnel\":{\"tunnel_type\":\"udp\"},"
				+ "\"stats\":{\"latency_us\":5000}}]}},"
				+ "{\"peer\":{\"peer_id\":4,\"conns\":[{\"tunnel\":{\"tunnel_type\":\"tcp\"},"
				+ "\"stats\":{\"latency_us\":20000}}]}}");
		final HallNetworkInfo.Report read = HallNetworkInfo.read(json, "w3hall_abc", "Alice");
		final HallMember bob = read.members.get(1);
		assertFalse(bob.direct());
		assertTrue(read.relayed);
		assertEquals("tcp", bob.transport());
		assertEquals(48, bob.latencyMs());
		assertEquals(-1, bob.measuredRttMs());
	}

	@Test
	void missingOrZeroNativeMeasurementsRemainUnknown() {
		final String route = "{\"peer_id\":2,\"cost\":1,\"path_latency\":0,"
				+ "\"ipv4_addr\":{\"address\":{\"addr\":176061956}}}";
		final String pairs = "{\"peer\":{\"peer_id\":2,\"conns\":[{\"stats\":{\"latency_us\":0}}]}}";
		HallMember bob = HallNetworkInfo.read(report(route, pairs), "w3hall_abc", "Alice").members.get(1);
		assertEquals(-1, bob.latencyMs());
		assertEquals("", bob.transport());
		assertEquals(-1, bob.measuredLossPercent());
		bob = HallNetworkInfo.read(report(route, ""), "w3hall_abc", "Alice").members.get(1);
		assertEquals(-1, bob.latencyMs());
		assertFalse(bob.measurementFresh());
	}

	@Test
	void latencyFirstDirectRouteCanOverrideNormalHopCountAndSupportsUnsignedIds() {
		final String route = "{\"peer_id\":4294967294,\"cost\":2,\"cost_latency_first\":1,"
				+ "\"next_hop_peer_id_latency_first\":4294967294,"
				+ "\"ipv4_addr\":{\"address\":{\"addr\":176061956}}}";
		final String pairs = "{\"peer\":{\"peer_id\":4294967294,\"conns\":["
				+ "{\"tunnel\":{\"tunnel_type\":\"udp\"},\"stats\":{\"latency_us\":12500}}]}}";
		final HallMember bob = HallNetworkInfo.read(report(route, pairs), "w3hall_abc", "Alice").members.get(1);
		assertTrue(bob.direct());
		assertEquals("udp", bob.transport());
		assertEquals(13, bob.latencyMs());
	}

	@Test
	void mixedConnectionProtocolsAreNotReportedAsKnownSelectedTransport() {
		final String route = "{\"peer_id\":2,\"cost\":1,"
				+ "\"ipv4_addr\":{\"address\":{\"addr\":176061956}}}";
		final String pairs = "{\"peer\":{\"peer_id\":2,\"conns\":["
				+ "{\"tunnel\":{\"tunnel_type\":\"tcp\"},\"stats\":{\"latency_us\":12000}},"
				+ "{\"tunnel\":{\"tunnel_type\":\"udp\"},\"stats\":{\"latency_us\":10000}}]}}";
		final HallMember bob = HallNetworkInfo.read(report(route, pairs), "w3hall_abc", "Alice").members.get(1);
		assertEquals("", bob.transport());
		assertEquals(-1, bob.measuredRttMs());
	}

	@Test
	void camelCaseLatencyFirstRelayUsesUnsignedSelectedNextHopTransport() {
		final String route = "{\"peerId\":2,\"cost\":1,\"costLatencyFirst\":2,"
				+ "\"nextHopPeerIdLatencyFirst\":4000000000,\"pathLatencyLatencyFirst\":61,"
				+ "\"ipv4Addr\":{\"address\":{\"addr\":176061956}}}";
		final String pairs = "{\"peer\":{\"peerId\":2,\"conns\":["
				+ "{\"tunnel\":{\"tunnelType\":\"udp\"},\"stats\":{\"latencyUs\":5000}}]}},"
				+ "{\"peer\":{\"peerId\":4000000000,\"conns\":["
				+ "{\"tunnel\":{\"tunnelType\":\"tcp\"},\"stats\":{\"latencyUs\":\"24000\"}}]}}";
		final String json = report(route, pairs).replace("peer_route_pairs", "peerRoutePairs");
		final HallNetworkInfo.Report read = HallNetworkInfo.read(json, "w3hall_abc", "Alice");
		final HallMember bob = read.members.get(1);
		assertFalse(bob.direct());
		assertTrue(read.relayed);
		assertEquals("tcp", bob.transport());
		assertEquals(61, bob.latencyMs(), "Relay link RTT must not replace end-to-end route estimate");
		assertEquals(-1, bob.measuredRttMs());
	}

	@Test
	void unsignedDirectPeerAcceptsStringNumericLatencyUs() {
		final String route = "{\"peerId\":4000000000,\"cost\":2,\"costLatencyFirst\":1,"
				+ "\"nextHopPeerIdLatencyFirst\":4000000000,"
				+ "\"ipv4Addr\":{\"address\":{\"addr\":176061956}}}";
		final String pairs = "{\"peer\":{\"peerId\":4000000000,\"conns\":["
				+ "{\"tunnel\":{\"tunnelType\":\"udp\"},\"stats\":{\"latencyUs\":\"24000\"}}]}}";
		final HallMember bob = HallNetworkInfo.read(report(route, pairs), "w3hall_abc", "Alice").members.get(1);
		assertTrue(bob.direct());
		assertEquals("udp", bob.transport());
		assertEquals(24, bob.latencyMs());
		assertEquals(-1, bob.measuredRttMs());
	}

	private static String report(final String routes, final String pairs) {
		return "{\"w3hall_abc\":{\"running\":true,\"my_node_info\":{\"virtual_ipv4\":{\"address\":{\"addr\":176061955}}},"
				+ "\"routes\":[" + routes + "],\"peer_route_pairs\":[" + pairs + "]}}";
	}

	@Test
	void theAddressOfAnotherInstanceIsNotTakenForOurs() {
		final String other = "{\"w3hall_zzz\":{\"running\":true,\"my_node_info\":{\"virtual_ipv4\":"
				+ "{\"address\":{\"addr\":176061955},\"network_length\":24}}}}";
		final HallNetworkInfo.Report report = HallNetworkInfo.read(other, "w3hall_abc", "Alice");
		// One instance runs at a time; a report under another name is read as this phone's own.
		assertEquals(HallStatus.ONLINE, report.status);
		assertEquals("10.126.126.3", report.virtualIp);
	}
}
