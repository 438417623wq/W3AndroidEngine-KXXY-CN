package com.etheller.warsmash.android;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Playback state belongs exclusively to the serial audio queue. */
final class PooledPlayback {
    interface Backend {
        void autoPause();
        void autoResume();
        void pause(int id);
        void resume(int id);
        void stop(int id);
    }
    /** The stream ID is assigned and read exclusively on the audio queue. */
    static class Stream { private int id; }
    private final Consumer<Runnable> queue;
    private final Backend backend;
    private final Set<Stream> manual = new HashSet<>();
    private boolean background;

    PooledPlayback(Consumer<Runnable> queue, Backend backend, boolean background) {
        this.queue = queue;
        this.backend = backend;
        this.background = background;
    }
    void background(boolean value) {
        queue.accept(() -> {
            background = value;
            if (value) backend.autoPause();
            else {
                backend.autoResume();
                for (Stream stream : manual) backend.pause(stream.id);
            }
        });
    }
    void start(Stream stream, boolean paused, IntSupplier play) {
        queue.accept(() -> {
            stream.id = play.getAsInt();
            if (stream.id == 0) return;
            if (paused) { manual.add(stream); backend.pause(stream.id); }
            else if (background) backend.autoPause();
        });
    }
    void pause(Stream stream) {
        queue.accept(() -> {
            if (stream.id != 0) { manual.add(stream); backend.pause(stream.id); }
        });
    }
    void resume(Stream stream) {
        queue.accept(() -> {
            manual.remove(stream);
            if (stream.id != 0) {
                backend.resume(stream.id);
                if (background) backend.autoPause();
            }
        });
    }
    void stop(Stream stream) {
        queue.accept(() -> {
            manual.remove(stream);
            if (stream.id != 0) backend.stop(stream.id);
            stream.id = 0;
        });
    }
    void forget(Stream stream) { queue.accept(() -> manual.remove(stream)); }
    void onStream(Stream stream, IntConsumer call) {
        queue.accept(() -> { if (stream.id != 0) call.accept(stream.id); });
    }
}
