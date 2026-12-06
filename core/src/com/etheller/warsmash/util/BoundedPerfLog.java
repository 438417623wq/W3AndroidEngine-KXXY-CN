package com.etheller.warsmash.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.concurrent.Executor;

/** A bounded mailbox: the caller never waits for filesystem IO. */
final class BoundedPerfLog {
    private static final int CAPACITY = 64;
    private final ArrayDeque<String> pending = new ArrayDeque<>();
    private final File file;
    private final long limit;
    private final Executor executor;
    private boolean scheduled;

    BoundedPerfLog(File file, long limit, Executor executor) {
        this.file = file;
        this.limit = limit;
        this.executor = executor;
    }
    synchronized void offer(String line) {
        if (pending.size() == CAPACITY) pending.removeFirst();
        pending.addLast(line.substring(0, Math.min(2048, line.length())) + System.lineSeparator());
        if (!scheduled) {
            scheduled = true;
            try { executor.execute(this::drain); }
            catch (RuntimeException ignored) { scheduled = false; pending.clear(); }
        }
    }
    private void drain() {
        while (true) {
            StringBuilder batch = new StringBuilder();
            synchronized (this) {
                if (pending.isEmpty()) { scheduled = false; return; }
                for (int i = 0; i < 16 && !pending.isEmpty(); i++) batch.append(pending.removeFirst());
            }
            byte[] bytes = batch.toString().getBytes(StandardCharsets.UTF_8);
            try {
                File parent = file.getParentFile();
                if (parent != null) parent.mkdirs();
                // A report batch is smaller than the production limit. Retain the newest bytes for smaller limits.
                int start = (int) Math.max(0, bytes.length - limit);
                boolean append = file.length() + bytes.length - start <= limit;
                try (FileOutputStream output = new FileOutputStream(file, append)) {
                    output.write(bytes, start, bytes.length - start);
                }
            } catch (IOException | RuntimeException ignored) {
                // Diagnostics must not interrupt gameplay, or kill the worker with pending=true.
            }
        }
    }
}
