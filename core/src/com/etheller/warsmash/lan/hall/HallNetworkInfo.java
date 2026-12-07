package com.etheller.warsmash.lan.hall;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what EasyTier reports of this phone's hall network: the map is keyed by instance name, and each value carries
 * this node's virtual address and the routes to the others. The relay node is not a player; it is the connection the
 * hall runs over, so it is reported apart from the members.
 * <p>
 * The JSON comes from EasyTier's protobuf types, whose fields may be written in the proto names ({@code virtual_ipv4})
 * or in JSON names ({@code virtualIpv4}) depending on the build, so both are read.
 */
public final class HallNetworkInfo {
	/** One read of the hall's network. */
	public static final class Report {
		public final HallStatus status;
		/** This phone's address inside the hall, or null while EasyTier has not given one. */
		public final String virtualIp;
		public final List<HallMember> members;
		/** True when some member is reached through the relay rather than directly. */
		public final boolean relayed;
		/** True when EasyTier reported the instance at all: false means the tunnel is gone rather than starting. */
		public final boolean reported;
		public final String error;

		Report(final HallStatus status, final String virtualIp, final List<HallMember> members, final boolean relayed,
				final boolean reported, final String error) {
			this.status = status;
			this.virtualIp = virtualIp;
			this.members = Collections.unmodifiableList(members);
			this.relayed = relayed;
			this.reported = reported;
			this.error = error;
		}
	}

	private HallNetworkInfo() {
	}

	/**
	 * @param json     the text EasyTier reported, or null when it reported nothing
	 * @param instance the instance name this phone started
	 * @param selfName the name this phone joined under
	 */
	public static Report read(final String json, final String instance, final String selfName) {
		final Report nothing = new Report(HallStatus.CONNECTING, null, Collections.emptyList(), false, false, null);
		if ((json == null) || json.trim().isEmpty()) {
			return nothing;
		}
		final JsonObject root;
		try {
			final JsonElement parsed = JsonParser.parseString(json);
			root = parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
		}
		catch (final RuntimeException e) {
			return nothing;
		}
		if (root == null) {
			return nothing;
		}
		// Both the bare map and the API's {"map": {...}} envelope are accepted.
		JsonObject info = root;
		final JsonElement envelope = get(root, "map");
		if ((envelope != null) && envelope.isJsonObject()) {
			info = envelope.getAsJsonObject();
		}
		JsonElement instanceInfo = get(info, instance);
		if ((instanceInfo == null) || !instanceInfo.isJsonObject()) {
			for (final String key : info.keySet()) {
				instanceInfo = info.get(key);
				if (instanceInfo != null) {
					break;
				}
			}
		}
		if ((instanceInfo == null) || !instanceInfo.isJsonObject()) {
			return nothing;
		}
		final JsonObject running = instanceInfo.getAsJsonObject();
		final JsonElement runningFlag = get(running, "running");
		final boolean isRunning = (runningFlag == null) || runningFlag.getAsBoolean();
		final String error = string(running, "error_msg", "errorMsg");
		final String selfIp = readSelfIp(running);
		final List<HallMember> members = new ArrayList<>();
		final boolean[] relayed = { false };
		readRoutes(running, selfIp, readDirectLatencies(running), members, relayed);
		Collections.sort(members, Comparator.comparing(HallMember::name, String.CASE_INSENSITIVE_ORDER));
		members.add(0, new HallMember(selfName, selfIp == null ? "" : selfIp, true, true, 0));
		if (!isRunning) {
			return new Report(HallStatus.FAILED, null, members, relayed[0], true,
					error == null ? "the tunnel stopped" : error);
		}
		if (selfIp == null) {
			return new Report(HallStatus.CONNECTING, null, members, relayed[0], true, error);
		}
		return new Report(HallStatus.ONLINE, selfIp, members, relayed[0], true, error);
	}

	/** This node's address: {@code my_node_info.virtual_ipv4}, an Ipv4Inet with a packed address and a prefix. */
	private static String readSelfIp(final JsonObject running) {
		final JsonElement myElement = get(running, "my_node_info", "myNodeInfo");
		if ((myElement == null) || !myElement.isJsonObject()) {
			return null;
		}
		final JsonElement inetElement = get(myElement.getAsJsonObject(), "virtual_ipv4", "virtualIpv4");
		if ((inetElement == null) || !inetElement.isJsonObject()) {
			return null;
		}
		return readInet(inetElement.getAsJsonObject());
	}

	/** An Ipv4Inet may be reported packed ({@code addr} as a number) or as a string. */
	private static String readInet(final JsonObject inet) {
		final JsonElement inner = get(inet, "ipv4");
		if ((inner != null) && inner.isJsonObject()) {
			return readInet(inner.getAsJsonObject());
		}
		final JsonElement address = get(inet, "address");
		if ((address != null) && address.isJsonObject()) {
			return readInet(address.getAsJsonObject());
		}
		if ((address != null) && address.isJsonPrimitive() && address.getAsJsonPrimitive().isString()) {
			return HallAddress.normalized(address.getAsString());
		}
		final JsonElement addr = get(inet, "addr");
		if ((addr != null) && addr.isJsonPrimitive() && addr.getAsJsonPrimitive().isNumber()) {
			// Only an address inside the hall's subnet is this phone's place in the hall.
			return HallAddress.normalized(ipv4(addr.getAsLong()));
		}
		return null;
	}

	private static String ipv4(final long raw) {
		final long packed = raw & 0xFFFF_FFFFL;
		return (packed >>> 24) + "." + ((packed >>> 16) & 0xFF) + "." + ((packed >>> 8) & 0xFF) + "."
				+ (packed & 0xFF);
	}

	/**
	 * The latency of each peer this phone connects to directly, in milliseconds. EasyTier reports it with each
	 * connection in microseconds; a peer reached through the relay has no such connection and its route carries the
	 * path's latency instead.
	 */
	private static final class LinkInfo {
		int latency = -1;
		String transport;
		boolean ambiguous;
	}

	private static java.util.Map<Long, LinkInfo> readDirectLatencies(final JsonObject running) {
		final java.util.Map<Long, LinkInfo> latencies = new java.util.HashMap<>();
		final JsonElement pairsElement = get(running, "peer_route_pairs", "peerRoutePairs");
		if ((pairsElement == null) || !pairsElement.isJsonArray()) {
			return latencies;
		}
		for (final JsonElement element : pairsElement.getAsJsonArray()) {
			if (!element.isJsonObject()) {
				continue;
			}
			final JsonObject pair = element.getAsJsonObject();
			final JsonElement peerElement = get(pair, "peer");
			if ((peerElement == null) || !peerElement.isJsonObject()) {
				continue;
			}
			final JsonObject peer = peerElement.getAsJsonObject();
			long peerId = peerId(peer, "peer_id", "peerId");
			final JsonElement routeElement = get(pair, "route");
			if ((peerId < 0) && (routeElement != null) && routeElement.isJsonObject()) {
				peerId = peerId(routeElement.getAsJsonObject(), "peer_id", "peerId");
			}
			if (peerId < 0) {
				continue;
			}
			final JsonElement conns = get(peer, "conns");
			if ((conns == null) || !conns.isJsonArray()) {
				continue;
			}
			final LinkInfo link = new LinkInfo();
			for (final JsonElement connElement : conns.getAsJsonArray()) {
				if (!connElement.isJsonObject()) {
					continue;
				}
				final JsonObject conn = connElement.getAsJsonObject();
				final JsonElement closed = get(conn, "is_closed", "isClosed");
				if (closed != null && closed.isJsonPrimitive() && closed.getAsBoolean()) {
					continue;
				}
				final JsonElement tunnel = get(conn, "tunnel");
				final String transport = tunnel != null && tunnel.isJsonObject()
						? string(tunnel.getAsJsonObject(), "tunnel_type", "tunnelType") : null;
				if (transport == null || (link.transport != null && !link.transport.equals(transport))) {
					link.ambiguous = true;
				}
				else {
					link.transport = transport;
				}
				final JsonElement stats = get(conn, "stats");
				if (stats == null || !stats.isJsonObject()) {
					continue;
				}
				final long microseconds = number(stats.getAsJsonObject(), -1, "latency_us", "latencyUs");
				if (microseconds > 0) {
					final long roundedMs = microseconds / 1000L + (microseconds % 1000L >= 500 ? 1 : 0);
					final int milliseconds = (int) Math.min(Integer.MAX_VALUE, Math.max(1, roundedMs));
					if (link.latency < 0 || milliseconds < link.latency) {
						link.latency = milliseconds;
					}
				}
			}
			latencies.put(peerId, link);
		}
		return latencies;
	}

	private static void readRoutes(final JsonObject running, final String selfIp,
			final java.util.Map<Long, LinkInfo> directLatencies, final List<HallMember> members,
			final boolean[] relayed) {
		final JsonElement routesElement = get(running, "routes");
		if ((routesElement == null) || !routesElement.isJsonArray()) {
			return;
		}
		final JsonArray routes = routesElement.getAsJsonArray();
		for (final JsonElement element : routes) {
			if (!element.isJsonObject() || (members.size() >= 64)) {
				continue;
			}
			final JsonObject route = element.getAsJsonObject();
			final String hostname = string(route, "hostname");
			final JsonElement addrElement = get(route, "ipv4_addr", "ipv4Addr");
			if ((addrElement == null) || !addrElement.isJsonObject()) {
				continue;
			}
			final String ip = readInet(addrElement.getAsJsonObject());
			if ((ip == null) || ip.equals(selfIp)) {
				continue;
			}
			// A route to something outside the hall is a network the hall proxies, not a member.
			if (HallAddress.normalized(ip) == null) {
				continue;
			}
			// The configured policy is latency-first: use its cost and next hop together when reported.
			final int latencyCost = intValue(route, -1, "cost_latency_first", "costLatencyFirst");
			final boolean latencyRoute = latencyCost >= 0;
			final int cost = latencyRoute ? latencyCost : intValue(route, -1, "cost");
			final long peerId = peerId(route, "peer_id", "peerId");
			final long nextHop = latencyRoute
					? peerId(route, "next_hop_peer_id_latency_first", "nextHopPeerIdLatencyFirst")
					: peerId(route, "next_hop_peer_id", "nextHopPeerId");
			final boolean direct = cost == 1 && (nextHop < 0 || nextHop == peerId);
			final LinkInfo link = directLatencies.get(nextHop >= 0 ? nextHop : (direct ? peerId : -1L));
			int latency = latencyRoute
					? intValue(route, -1, "path_latency_latency_first", "pathLatencyLatencyFirst")
					: intValue(route, -1, "path_latency", "pathLatency");
			if (latency <= 0) {
				latency = -1;
			}
			// A connection RTT is an estimate for a direct peer, never the RTT of the whole relayed path.
			if (direct && link != null && link.latency >= 0) {
				latency = link.latency;
			}
			final String transport = link == null || link.ambiguous || link.transport == null
					? "" : link.transport;
			final String name = ((hostname == null) || hostname.isEmpty()) ? ip : hostname;
			if (cost > 1) {
				relayed[0] = true;
			}
			members.add(new HallMember(name, ip, false, direct, latency, transport));
		}
	}

	/** The first of the names the object carries. */
	private static JsonElement get(final JsonObject object, final String... names) {
		for (final String name : names) {
			final JsonElement element = object.get(name);
			if (element != null && !element.isJsonNull()) {
				return element;
			}
		}
		return null;
	}

	private static String string(final JsonObject object, final String... names) {
		final JsonElement element = get(object, names);
		if ((element == null) || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			return null;
		}
		final String text = element.getAsString();
		return text.isEmpty() ? null : text;
	}

	private static long peerId(final JsonObject object, final String... names) {
		final long value = number(object, -1, names);
		return value >= 0 && value <= 0xFFFF_FFFFL ? value : -1;
	}

	/** Protobuf JSON may encode 64-bit numbers as decimal strings. */
	private static long number(final JsonObject object, final long fallback, final String... names) {
		final JsonElement element = get(object, names);
		if (element == null || !element.isJsonPrimitive()) {
			return fallback;
		}
		try {
			return Long.parseLong(element.getAsString());
		}
		catch (final RuntimeException e) {
			return fallback;
		}
	}

	private static int intValue(final JsonObject object, final int fallback, final String... names) {
		final long value = number(object, fallback, names);
		return value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE ? (int) value : fallback;
	}
}
