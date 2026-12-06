package com.etheller.warsmash.launcher.lan;

import java.io.IOException;
import java.net.InetAddress;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.warsmash.lan.protocol.LanProtocol;
import net.warsmash.lan.protocol.LanTimings;
import net.warsmash.lan.transport.LanDiscovery;
import net.warsmash.lan.transport.LanLoop;
import net.warsmash.lan.transport.LanNetwork;

/** The search for games on the network while the Join Game page is shown: its own thread and socket, closed after. */
public final class LanBrowser {
	private static final int SEARCH_MS = 2500;
	private static final int MAX_PROBE_HOSTS = 64;

	private final LanLoop loop;
	private final LanDiscovery discovery;
	private final LanNetwork network;
	private long lastSearch;
	private final Set<InetAddress> probeHosts = new LinkedHashSet<>();

	public LanBrowser(final LanNetwork network, final LanTimings timings) throws IOException {
		this(network, timings, LanProtocol.DEFAULT_PORT, LanProtocol.DEFAULT_PORT);
	}

	public LanBrowser(final LanNetwork network, final LanTimings timings, final int bindPort, final int targetPort)
			throws IOException {
		this.network = network;
		this.loop = new LanLoop("lan-browse", timings);
		this.discovery = new LanDiscovery(this.loop, network, bindPort, targetPort);
	}

	/** Starts the thread and the first search; the discovery socket is open when this returns. */
	public void start() throws IOException {
		this.loop.start();
		try {
			this.discovery.open();
		}
		catch (final IOException e) {
			this.loop.shutdown();
			throw e;
		}
		this.discovery.search();
		this.lastSearch = System.currentTimeMillis();
	}

	/** Asks these hosts directly and keeps refreshing them while the browser is open. */
	public void probe(final java.util.Collection<java.net.InetAddress> hosts) {
		for (final java.net.InetAddress host : hosts) {
			rememberHost(host);
			this.discovery.searchAt(host);
		}
	}

	/** Searches again when it is time to; the hosts answer, and announce themselves every two seconds anyway. */
	public void poll(final long now) {
		if ((now - this.lastSearch) >= SEARCH_MS) {
			this.lastSearch = now;
			this.discovery.search();
			for (final LanDiscovery.Found found : this.discovery.games()) {
				rememberHost(found.address);
			}
			for (final InetAddress host : this.probeHosts) {
				this.discovery.searchAt(host);
			}
		}
	}

	private void rememberHost(final InetAddress host) {
		this.probeHosts.add(host);
		if (this.probeHosts.size() > MAX_PROBE_HOSTS) {
			this.probeHosts.remove(this.probeHosts.iterator().next());
		}
	}

	public List<LanDiscovery.Found> games() {
		return this.discovery.games();
	}

	public void close() {
		this.loop.shutdown(LanLoop.RESPONSIVE_WAIT_MS);
	}

	public LanNetwork network() {
		return this.network;
	}
}
