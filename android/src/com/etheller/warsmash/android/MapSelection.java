package com.etheller.warsmash.android;

import java.util.function.Consumer;
import java.util.function.Supplier;

import com.etheller.warsmash.launcher.GameCatalog.MapDetails;

/** One running read and at most one waiting choice. Selection and completion both run on the UI thread. */
final class MapSelection {
	interface Reader {
		void read(String path, int side, Supplier<Boolean> active, Consumer<MapDetails> done);
	}

	private final Reader reader;
	private final int side;
	private final Consumer<MapDetails> display;
	private static final class Request {
		final String path;
		Request(String path) { this.path = path; }
	}
	private volatile Request wanted;
	private boolean running;

	MapSelection(Reader reader, int side, Consumer<MapDetails> display) {
		this.reader = reader;
		this.side = side;
		this.display = display;
	}

	void cancel() { wanted = null; }

	void choose(String path) {
		if (wanted != null && path.equals(wanted.path)) return;
		wanted = new Request(path);
		if (!running) start(wanted);
	}

	private void start(Request request) {
		running = true;
		reader.read(request.path, side, () -> wanted == request, result -> {
			running = false;
			if (wanted == request) {
				wanted = null;
				display.accept(result);
			}
			else if (wanted != null) start(wanted);
		});
	}
}
