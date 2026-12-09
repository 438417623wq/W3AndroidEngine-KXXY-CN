package net.warsmash.lan;

import static net.warsmash.lan.LanTestSupport.waitFor;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import net.warsmash.lan.LanTestSupport.Node;
import net.warsmash.lan.LanTestSupport.Recorder;
import net.warsmash.lan.client.LanClient;
import net.warsmash.lan.host.LanHost;
import net.warsmash.lan.transport.LanFaultInjector;

/** What the host counts a player's game as having played when the player's link comes back. */
class LanResumeAckTest {
	private final LanTestSupport env = new LanTestSupport();

	@AfterEach
	void tearDown() throws Exception {
		this.env.close();
		waitFor("network threads to end", 3000, () -> LanTestSupport.liveLanThreads().isEmpty());
	}

	@Test
	void aReturningPlayerIsCountedForTheTurnsItPlayedNotTheTurnsItHolds() throws Exception {
		final LanHost.Config hostConfig = LanTestSupport.hostConfig();
		final int syncLimit = hostConfig.syncLimit;
		this.env.startHost(hostConfig);
		final Node a = this.env.joinAndWait("A");
		final LanClient.Config config = LanTestSupport.clientConfig("B");
		config.autoAck = false;
		config.reconnectMs = 5000;
		final Recorder rec = new Recorder();
		final Node b = this.env.join(config, rec);
		waitFor("welcome", () -> rec.welcome != null);
		this.env.startGame(a, b);
		final int played = 4;
		waitFor("first turns", () -> b.client.lastTurn() >= played);
		b.client.turnProcessed(played);
		final int held = played + syncLimit;
		waitFor("the host waiting for B", () -> b.client.lastTurn() >= held);
		Thread.sleep(100);
		assertEquals(held, b.client.lastTurn(), "the host runs no further ahead than the sync limit");

		final LanFaultInjector f = new LanFaultInjector(9);
		b.loop.setFaultInjector(f);
		f.cut();
		waitFor("mended", () -> rec.reconnected >= 1);
		Thread.sleep(200);
		assertEquals(held, a.client.lastTurn(),
				"B holds turns its game has not played; the host must not count them and run further ahead");

		b.client.turnProcessed(held);
		waitFor("the host going on once B played them", () -> a.client.lastTurn() > held);
	}
}
