package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class HallNodeBenchmarkTest {
	@Test
	@Timeout(10)
	void loopbackTcpConnectsThreeTimesAndNormalizesTheAddress() throws Exception {
		try (ServerSocket server = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))) {
			final String address = "tcp://127.0.0.1:" + server.getLocalPort();
			final HallNodeBenchmark.Result result = HallNodeBenchmark.measure(" TCP://127.0.0.1:"
					+ server.getLocalPort() + " ");
			assertEquals(address, result.address);
			assertTrue(result.supported());
			assertTrue(result.reachable());
			assertEquals(3, result.attemptCount);
			assertEquals(3, result.successes);
			assertTrue(result.medianMs >= 0);
			assertTrue(result.jitterMs >= 0);
			assertEquals(0, result.timeoutPercent);
			assertTrue(result.score() >= 0 && result.score() <= 100);
			assertConnectionsClosedWithoutData(server, 3);
		}
	}

	@Test
	@Timeout(10)
	void aClosedLoopbackPortHasFailuresInsteadOfFakeLatency() throws Exception {
		final int port;
		try (ServerSocket server = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))) {
			port = server.getLocalPort();
		}
		final HallNodeBenchmark.Result result = HallNodeBenchmark.measure("127.0.0.1:" + port);
		assertTrue(result.supported());
		assertFalse(result.reachable());
		assertFalse(result.recommended());
		assertEquals(3, result.attemptCount);
		assertEquals(0, result.successes);
		assertEquals(-1, result.medianMs);
		assertEquals(-1, result.jitterMs);
		assertEquals(0, result.timeoutPercent);
		assertEquals(0, result.score());
	}

	@Test
	void udpIsUnsupportedWithoutDnsOrInventedSamples() {
		final HallNodeBenchmark.Result result = HallNodeBenchmark.measure("UDP://unused.invalid:11010");
		assertEquals("udp://unused.invalid:11010", result.address);
		assertFalse(result.supported());
		assertFalse(result.reachable());
		assertFalse(result.recommended());
		assertEquals(0, result.attemptCount);
		assertEquals(0, result.successes);
		assertEquals(-1, result.medianMs);
		assertEquals(-1, result.jitterMs);
		assertEquals(-1, result.timeoutPercent);
		assertEquals(-1, result.score());
	}

	@Test
	void invalidAddressesAreRejectedBeforeNetworkWork() {
		for (final String address : new String[] { null, "", "http://127.0.0.1", "tcp://",
				"tcp://127.0.0.1:70000", "tcp://user@127.0.0.1:1", "tcp://127.0.0.1:1?query" }) {
			assertThrows(IllegalArgumentException.class, () -> HallNodeBenchmark.measure(address));
		}
	}

	@Test
	@Timeout(10)
	void websocketSchemesOnlyRequireATcpConnection() throws Exception {
		try (ServerSocket server = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))) {
			for (final String scheme : new String[] { "ws", "wss" }) {
				final HallNodeBenchmark.Result result = HallNodeBenchmark.measure(scheme + "://127.0.0.1:"
						+ server.getLocalPort() + "/tunnel");
				assertTrue(result.supported());
				assertTrue(result.reachable());
				assertEquals(3, result.successes);
				assertConnectionsClosedWithoutData(server, 3);
			}
		}
	}

	@Test
	void aggregationUsesMedianRangeAndAStableFailurePenalty() {
		final double[] samples = { 30, 10, 20 };
		final HallNodeBenchmark.Result clean = summarize(samples, 0);
		samples[0] = 999;
		assertEquals(20, clean.medianMs);
		assertEquals(20, clean.jitterMs);
		assertEquals(92, clean.score());
		assertTrue(clean.recommended());
		final HallNodeBenchmark.Result partial = summarize(new double[] { 10, -1, 30 }, 1);
		assertEquals(3, partial.attemptCount);
		assertEquals(2, partial.successes);
		assertEquals(20, partial.medianMs);
		assertEquals(20, partial.jitterMs);
		assertEquals(100.0 / 3, partial.timeoutPercent);
		assertEquals(72, partial.score());
		assertTrue(partial.recommended());
		assertTrue(partial.score() < clean.score());
		assertTrue(summarize(new double[] { 20, 20, 20 }, 0).score() > clean.score());
		assertFalse(summarize(new double[] { 300, 400, 500 }, 0).recommended());
	}

	@Test
	void oneOrNoSuccessfulSamplesCannotBeRecommended() {
		final HallNodeBenchmark.Result single = summarize(new double[] { -1, 0, -1 }, 0);
		assertTrue(single.reachable());
		assertEquals(0, single.medianMs);
		assertEquals(-1, single.jitterMs);
		assertFalse(single.recommended());
		final HallNodeBenchmark.Result none = summarize(new double[] { -1, -1, -1 }, 3);
		assertEquals(-1, none.medianMs);
		assertEquals(100, none.timeoutPercent);
		assertEquals(0, none.score());
		assertFalse(none.recommended());
	}

	@Test
	void aggregationRejectsInvalidSamplesAndTimeoutCounts() {
		for (final double invalid : new double[] { -2, Double.NaN, Double.POSITIVE_INFINITY }) {
			assertThrows(IllegalArgumentException.class, () -> summarize(new double[] { invalid }, 0));
		}
		assertThrows(IllegalArgumentException.class, () -> summarize(new double[] { 1 }, 1));
		assertThrows(IllegalArgumentException.class, () -> summarize(new double[] { -1 }, -1));
	}

	@Test
	void interruptionIsPreservedAndPreventsProbes() {
		try {
			Thread.currentThread().interrupt();
			final HallNodeBenchmark.Result result = HallNodeBenchmark.measure("tcp://127.0.0.1:1");
			assertTrue(Thread.currentThread().isInterrupted());
			assertEquals(0, result.attemptCount);
			assertEquals(-1, result.timeoutPercent);
			assertFalse(result.recommended());
		}
		finally {
			Thread.interrupted();
		}
	}

	private static HallNodeBenchmark.Result summarize(final double[] samples, final int timeouts) {
		return HallNodeBenchmark.summarize("tcp://127.0.0.1:11010", samples, timeouts);
	}

	private static void assertConnectionsClosedWithoutData(final ServerSocket server, final int count) throws Exception {
		server.setSoTimeout(1200);
		for (int i = 0; i < count; i++) {
			try (Socket connection = server.accept()) {
				connection.setSoTimeout(1200);
				assertEquals(-1, connection.getInputStream().read());
			}
		}
	}
}
