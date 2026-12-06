package com.etheller.warsmash.launcher.lan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.net.InetAddress;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.warsmash.lan.protocol.LanData.GameInfo;
import net.warsmash.lan.protocol.LanTimings;
import net.warsmash.lan.transport.DefaultLanNetwork;
import net.warsmash.lan.transport.LanDiscovery;
import net.warsmash.lan.transport.LanLoop;

class LanBrowserTest {
	private static final class Network extends DefaultLanNetwork {
		boolean broadcast;

		@Override
		public List<InetAddress> broadcastAddresses() {
			return this.broadcast ? Collections.singletonList(InetAddress.getLoopbackAddress()) : Collections.emptyList();
		}
	}

	@Test
	void directSearchKeepsTheRoomAliveWithoutBroadcasts() throws Exception {
		checkRoomRefresh(false);
	}

	@Test
	void aDiscoveredRoomKeepsRefreshingWhenBroadcastsStop() throws Exception {
		checkRoomRefresh(true);
	}

	private void checkRoomRefresh(final boolean initialBroadcast) throws Exception {
		final LanTimings timings = new LanTimings();
		timings.announceMs = 50;
		timings.gameExpiryMs = 500;
		final LanLoop loop = new LanLoop("browser-test-host", timings);
		loop.start();
		LanBrowser browser = null;
		try {
			final LanDiscovery host = new LanDiscovery(loop, new Network(), 0, 0);
			host.open();
			final GameInfo info = new GameInfo();
			info.gameId = 42;
			info.gameName = "VPN room";
			info.tcpPort = 6112;
			host.announce(info);
			final Network network = new Network();
			network.broadcast = initialBroadcast;
			browser = new LanBrowser(network, timings, 0, host.boundPort());
			browser.start();
			if (!initialBroadcast) {
				browser.probe(Collections.singleton(InetAddress.getLoopbackAddress()));
			}
			final long deadline = System.currentTimeMillis() + 3000;
			while (browser.games().isEmpty()) {
				if (System.currentTimeMillis() > deadline) {
					fail("initial room search timed out");
				}
				Thread.sleep(10);
			}
			network.broadcast = false;
			final long now = System.currentTimeMillis();
			for (int i = 1; i <= 12; i++) {
				browser.poll(now + i * 3000);
				Thread.sleep(100);
				assertEquals(1, browser.games().size(), "room expired while its host was still reachable");
			}
			assertEquals(info.gameId, browser.games().get(0).info.gameId);
		}
		finally {
			if (browser != null) {
				browser.close();
			}
			loop.shutdown();
		}
	}
}
