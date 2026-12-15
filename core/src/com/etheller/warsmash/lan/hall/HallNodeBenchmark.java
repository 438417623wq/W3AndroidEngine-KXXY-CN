package com.etheller.warsmash.lan.hall;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.util.Arrays;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Worker-thread-only TCP connection measurements, never game RTT or TLS/WebSocket validation. */
public final class HallNodeBenchmark {
	private static final int ATTEMPTS = 3;
	private static final int TIMEOUT_MS = 1200;
	// DNS may ignore interruption: cap both resolver threads and queued work, and use a daemon.
	private static final ThreadPoolExecutor DNS = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
			new ArrayBlockingQueue<Runnable>(1), task -> {
				final Thread thread = new Thread(task, "hall-node-dns");
				thread.setDaemon(true);
				return thread;
			});

	private HallNodeBenchmark() {
	}

	/**
	 * Blocking: up to three 1200ms probes, including DNS in each probe's deadline.
	 * Invalid addresses throw IllegalArgumentException; UDP returns an unsupported result without I/O.
	 * WS/WSS probe the TCP port only (defaults 80/443). No protocol data is sent.
	 */
	public static Result measure(final String uri) {
		final URI address = parse(uri);
		if (address.getScheme().equals("udp")) {
			return new Result(address.toString(), false, new double[0], 0);
		}
		final double[] samples = new double[ATTEMPTS];
		Arrays.fill(samples, -1);
		InetAddress resolved = null;
		int attempts = 0;
		int timeouts = 0;
		for (int i = 0; i < ATTEMPTS && !Thread.currentThread().isInterrupted(); i++) {
			attempts++;
			final long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MS);
			Future<InetAddress> lookup = null;
			try {
				if (resolved == null) {
					lookup = DNS.submit(() -> InetAddress.getByName(address.getHost()));
					resolved = lookup.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
				}
				final long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					throw new TimeoutException();
				}
				final int port = address.getPort() >= 0 ? address.getPort()
						: address.getScheme().equals("wss") ? 443 : 80;
				try (Socket socket = new Socket()) {
					final long start = System.nanoTime();
					socket.connect(new InetSocketAddress(resolved, port),
							(int) Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining)));
					samples[i] = (System.nanoTime() - start) / 1_000_000.0;
				}
			}
			catch (final SocketTimeoutException | TimeoutException e) {
				timeouts++;
			}
			catch (final InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			catch (final IOException | ExecutionException | java.util.concurrent.RejectedExecutionException e) {
				// Failed probes remain unavailable, distinct from successful zero-duration samples.
			}
			finally {
				if (lookup != null) {
					lookup.cancel(true);
					DNS.purge();
				}
			}
		}
		return new Result(address.toString(), true, Arrays.copyOf(samples, attempts), timeouts);
	}

	private static URI parse(final String uri) {
		final URI address = URI.create(HallNode.normalize(uri));
		if (address.getHost() == null || address.getRawUserInfo() != null || address.getRawQuery() != null
				|| address.getRawFragment() != null) {
			throw new IllegalArgumentException("node has an invalid host or authority");
		}
		return address;
	}

	/** Deterministic aggregation for tests: -1 means failed; other samples must be finite and nonnegative. */
	static Result summarize(final String uri, final double[] samples, final int timeouts) {
		final URI address = parse(uri);
		return new Result(address.toString(), !address.getScheme().equals("udp"), samples, timeouts);
	}

	/** Immutable snapshot. -1 denotes unavailable latency, spread, timeout percentage, or unsupported score. */
	public static final class Result {
		public final String address;
		public final double medianMs;
		/** Successful-sample range (max minus min), not packet jitter; unavailable with fewer than two successes. */
		public final double jitterMs;
		public final int attemptCount;
		public final int successes;
		/** Percentage of probes that timed out; refused connections are failures, not timeouts. */
		public final double timeoutPercent;
		private final boolean supported;
		private final int quality;

		private Result(final String address, final boolean supported, final double[] samples, final int timeouts) {
			this.address = address;
			this.supported = supported;
			final double[] sorted = samples.clone();
			int count = 0;
			for (final double sample : samples) {
				if (!Double.isFinite(sample) || (sample < 0 && sample != -1)) {
					throw new IllegalArgumentException("invalid connection sample");
				}
				if (sample >= 0) {
					sorted[count++] = sample;
				}
			}
			if (timeouts < 0 || timeouts > samples.length - count || (!supported && samples.length != 0)) {
				throw new IllegalArgumentException("invalid probe counts");
			}
			Arrays.sort(sorted, 0, count);
			this.attemptCount = samples.length;
			this.successes = count;
			this.medianMs = count == 0 ? -1 : sorted[count / 2] / 2 + sorted[(count - 1) / 2] / 2;
			this.jitterMs = count < 2 ? -1 : sorted[count - 1] - sorted[0];
			this.timeoutPercent = samples.length == 0 ? -1 : 100.0 * timeouts / samples.length;
			final double cost = this.medianMs + Math.max(0, this.jitterMs)
					+ 300.0 * (samples.length - count) / Math.max(1, samples.length);
			this.quality = !supported ? -1 : count == 0 ? 0 : (int) Math.max(0, Math.round(100 - cost / 5));
		}

		public boolean supported() {
			return this.supported;
		}

		/** Whether any TCP probe succeeded; false on unsupported transports makes no reachability claim. */
		public boolean reachable() {
			return this.supported && this.successes > 0;
		}

		/** Higher is better (0..100): 100 - (median + spread + 300 * failure fraction) / 5, rounded/clamped. */
		public int score() {
			return this.quality;
		}

		public boolean recommended() {
			return this.successes >= 2 && this.quality >= 60;
		}
	}
}
