package net.warsmash.lan;

import static net.warsmash.lan.LanTestSupport.waitFor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import net.warsmash.lan.LanTestSupport.Node;
import net.warsmash.lan.client.LanClient;
import net.warsmash.lan.host.LanHost;
import net.warsmash.lan.protocol.LanData.TurnData;

/** Real loopback connections with engine-style execution acknowledgements, rather than receive acknowledgements. */
class LanPacingTest {
	private final LanTestSupport env = new LanTestSupport();

	@AfterEach
	void close() {
		this.env.close();
	}

	private Node start() throws Exception {
		final LanHost.Config hc = LanTestSupport.hostConfig();
		hc.syncLimit = 4;
		this.env.startHost(hc);
		final Node a = this.env.joinAndWait("A");
		final LanClient.Config config = LanTestSupport.clientConfig("B");
		config.autoAck = false;
		config.autoCaughtUp = false;
		final Node b = this.env.join(config);
		waitFor("welcome B", () -> b.rec.welcome != null);
		this.env.startGame(a, b);
		waitFor("execution window fills", () -> b.client.lastTurn() == 3 && b.client.receivedSteps() == 8);
		return b;
	}

	@Test
	void reconnectDoesNotTreatBufferedTurnsAsExecuted() throws Exception {
		final Node b = start();
		assertEquals(8, b.client.receivedSteps());
		b.client.reconnect();
		waitFor("warm rejoin", () -> b.rec.rejoins > 0);
		waitFor("host still waits for actual execution", () -> b.rec.lagEvents > 0);
		assertEquals(3, b.client.lastTurn(), "reconnecting must not create another sync window");
		assertEquals(8, b.client.receivedSteps(), "held turns are counted only once");
		for (int n = 0; n < 4; n++) {
			final TurnData turn = b.client.pollTurn();
			assertEquals(n, turn.n);
			b.client.turnProcessed(n);
		}
		b.client.caughtUp();
		waitFor("real progress releases turns", () -> b.client.lastTurn() >= 7 && b.client.receivedSteps() == 16);
		assertEquals(16, b.client.receivedSteps());
	}

	@Test
	void reconnectResendsExecutedProgressEvenWhenNoNewStepWasRun() throws Exception {
		final Node b = start();
		b.client.turnProcessed(3);
		waitFor("second window", () -> b.client.lastTurn() == 7);
		b.client.reconnect();
		waitFor("rejoin", () -> b.rec.rejoins > 0);
		waitFor("prior executed progress is resent", () -> acknowledged(b) == 3);
		// Advance one turn after reconnect: if the prior executed progress was lost, the host would still wait.
		b.client.turnProcessed(4);
		waitFor("one new execution frees one turn", () -> b.client.lastTurn() >= 8);
		waitFor("host stops at actual progress", () -> b.rec.lagEvents > 0);
		assertEquals(8, b.client.lastTurn());
		assertTrue(b.rec.rejects.isEmpty());
	}

	private int acknowledged(final Node node) {
		final int id = node.client.participantId();
		try {
			return this.env.hostLoop.call(() -> {
				final java.lang.reflect.Field participants = LanHost.class.getDeclaredField("participants");
				participants.setAccessible(true);
				final Object participant = ((java.util.Map<?, ?>) participants.get(this.env.host)).get(id);
				final java.lang.reflect.Field ack = participant.getClass().getDeclaredField("ackTurn");
				ack.setAccessible(true);
				return ack.getInt(participant);
			});
		}
		catch (final Exception e) {
			throw new AssertionError(e);
		}
	}

	@Test
	void zeroStepPauseTurnsDoNotInflateSimulationBacklog() throws Exception {
		this.env.startHost();
		final Node a = this.env.joinAndWait("A");
		final Node b = this.env.joinAndWait("B");
		this.env.startGame(a, b);
		a.client.simPaused(true);
		waitFor("paused turns", () -> b.rec.turns.stream().filter(t -> t.steps == 0).count() >= 3);
		final long steps = b.client.receivedSteps();
		final int received = b.client.lastTurn();
		waitFor("more paused turns", () -> b.client.lastTurn() >= received + 3);
		assertEquals(steps, b.client.receivedSteps());
		a.client.simPaused(false);
		waitFor("simulation steps resume", () -> b.client.receivedSteps() > steps);
	}
}
