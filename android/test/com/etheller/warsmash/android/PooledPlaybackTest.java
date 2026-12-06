package com.etheller.warsmash.android;
import static org.junit.Assert.*;
import org.junit.Test;
import java.util.*;

public class PooledPlaybackTest {
    private final ArrayDeque<Runnable> queue = new ArrayDeque<>();
    private final List<String> calls = new ArrayList<>();
    private final PooledPlayback playback = new PooledPlayback(queue::add, new PooledPlayback.Backend() {
        public void autoPause() { calls.add("background"); }
        public void autoResume() { calls.add("foreground"); }
        public void pause(int id) { calls.add("pause" + id); }
        public void resume(int id) { calls.add("resume" + id); }
        public void stop(int id) { calls.add("stop" + id); }
    }, false);
    private PooledPlayback.Stream start(boolean paused) {
        PooledPlayback.Stream stream = new PooledPlayback.Stream();
        playback.start(stream, paused, () -> { calls.add("play"); return 7; });
        return stream;
    }
    private void drain() { while (!queue.isEmpty()) queue.remove().run(); }
    @Test public void delayedPlayAndForegroundStayOrdered() {
        playback.background(true); start(false); playback.background(false);
        assertTrue(calls.isEmpty()); drain();
        assertEquals(Arrays.asList("background", "play", "background", "foreground"), calls);
    }
    @Test public void manualPauseSurvivesBackgroundResume() {
        PooledPlayback.Stream stream = start(false);
        playback.background(true); playback.pause(stream); playback.background(false); drain();
        assertEquals(Arrays.asList("play", "background", "pause7", "foreground", "pause7"), calls);
    }
    @Test public void resumeWhileBackgroundWaitsForForeground() {
        PooledPlayback.Stream stream = start(true);
        playback.background(true); playback.resume(stream); playback.background(false); drain();
        assertEquals(Arrays.asList("play", "pause7", "background", "resume7", "background", "foreground"), calls);
    }
    @Test public void stopBeforeQueueRunsStillFollowsPlayAndRemovesTracking() {
        PooledPlayback.Stream stream = start(true);
        playback.stop(stream); playback.onStream(stream, id -> calls.add("volume"));
        playback.background(false); drain();
        assertEquals(Arrays.asList("play", "pause7", "stop7", "foreground"), calls);
    }
    @Test public void failedPlayIsNeverPausedOrResumed() {
        PooledPlayback.Stream stream = new PooledPlayback.Stream();
        playback.start(stream, true, () -> 0); playback.pause(stream); playback.resume(stream);
        playback.stop(stream); playback.background(false); drain();
        assertEquals(Collections.singletonList("foreground"), calls);
    }
}
