package com.etheller.warsmash.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;

class BoundedPerfLogTest {
    @TempDir Path directory;
    @Test void queueIsBoundedAndDoesNoIoOnProducer() throws Exception {
        ArrayDeque<Runnable> tasks = new ArrayDeque<>();
        Path target = directory.resolve("perf.log");
        BoundedPerfLog log = new BoundedPerfLog(target.toFile(), 512 * 1024, tasks::add);
        for (int i=0;i<1000;i++) log.offer("entry"+i);
        assertFalse(Files.exists(target)); assertEquals(1,tasks.size());
        tasks.remove().run();
        List<String> lines = Files.readAllLines(target);
        assertEquals(64,lines.size()); assertEquals("entry936",lines.get(0));
        assertEquals("entry999",lines.get(63));
        log.offer("after"); assertEquals(1,tasks.size()); tasks.remove().run();
        assertTrue(Files.readString(target).endsWith("after"+System.lineSeparator()));
    }
    @Test void runningFileNeverExceedsLimitAndWriterRecoversFromIoFailure() throws Exception {
        ArrayDeque<Runnable> tasks = new ArrayDeque<>();
        Path target = directory.resolve("perf.log");
        BoundedPerfLog log = new BoundedPerfLog(target.toFile(), 128, tasks::add);
        Files.createDirectory(target);
        log.offer("unwritable"); tasks.remove().run(); Files.delete(target);
        for(int i=0;i<30;i++) {
            log.offer("report"+i+" xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"); tasks.remove().run();
            assertTrue(Files.size(target)<=128);
        }
        assertTrue(Files.readString(target).contains("report29"));
    }
}
