package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.etheller.warsmash.viewer5.AudioContext;
import com.etheller.warsmash.viewer5.gl.AudioExtension;
import com.etheller.warsmash.viewer5.gl.Extensions;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CWeaponType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.sound.CSoundMixer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CSoundVolumeGroup;

class RpgAttackSoundsTest {
    @Test void blankWeaponLabelsStillHaveSoundAndWeaponKindsDiffer() {
        assertEquals("rpgAudio/attack-swing.wav", RpgAttackSounds.pathFor(null, null));
        assertEquals("rpgAudio/attack-swing.wav", RpgAttackSounds.pathFor("", CWeaponType.NORMAL));
        assertEquals("rpgAudio/attack-heavy.wav", RpgAttackSounds.pathFor("MetalHeavyBash", CWeaponType.NORMAL));
        assertEquals("rpgAudio/attack-ranged.wav", RpgAttackSounds.pathFor("", CWeaponType.MISSILE));
    }

    @Test void bundledEffectsAreAudibleMonoPcmWithDeclaredDuration() throws Exception {
        for (String kind : List.of("swing", "heavy", "ranged")) {
            Path path = Path.of("assets/rpgAudio/attack-" + kind + ".wav");
            try (var audio = AudioSystem.getAudioInputStream(path.toFile())) {
                assertEquals(1, audio.getFormat().getChannels());
                assertEquals(16, audio.getFormat().getSampleSizeInBits());
                assertEquals(RpgAttackSounds.DURATION, audio.getFrameLength() / audio.getFormat().getFrameRate(), 0.001f);
                byte[] pcm = audio.readAllBytes();
                int peak = 0;
                for (int i = 0; i < pcm.length; i += 2) {
                    peak = Math.max(peak, Math.abs((short) ((pcm[i] & 255) | (pcm[i + 1] << 8))));
                }
                assertTrue(peak > 10000 && peak < 32767, "audible, unclipped signal");
            }
        }
    }

    @Test void firstPlaySurvivesDecodeAndUsesCombatVolumeAndPosition() {
        AudioExtension saved = Extensions.audio;
        CSoundMixer savedMixer = CSoundMixer.audible();
        CSoundMixer mixer = new CSoundMixer();
        mixer.makeAudible();
        mixer.setGroupScale(CSoundVolumeGroup.COMBAT, 0.5f);
        List<Consumer<Sound>> pending = new ArrayList<>();
        List<float[]> played = new ArrayList<>();
        Sound buffer = (Sound) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Sound.class},
                (proxy, method, args) -> null);
        Extensions.audio = new AudioExtension() {
            @Override public AudioContext createContext(boolean world) { return null; }
            @Override public Sound newSound(FileHandle file) { return buffer; }
            @Override public boolean newSoundLater(FileHandle file, Consumer<Sound> ready) {
                pending.add(ready); return true;
            }
            @Override public long play(Sound sound, float volume, float pitch, float x, float y, float z,
                    boolean spatial, float max, float ref, boolean loop) {
                assertFalse(loop);
                played.add(new float[]{volume, x, y, z});
                return played.size();
            }
        };
        try {
            UnitSound sound = UnitSound.combatOneShot(new FileHandle("assets/rpgAudio/attack-swing.wav"), RpgAttackSounds.DURATION);
            AudioContext.Listener listener = (AudioContext.Listener) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{AudioContext.Listener.class}, (proxy, method, args) -> {
                        if (method.getReturnType() == boolean.class) return true;
                        if (method.getReturnType() == float.class) return 0f;
                        return null;
                    });
            AudioContext context = new AudioContext(listener, null);
            context.world = true;
            context.resume();
            assertEquals(-1, sound.play(context, 10, 20, 30));
            assertTrue(played.isEmpty());
            assertEquals(1, pending.size());
            pending.get(0).accept(buffer);
            assertEquals(1, played.size());
            assertArrayEquals(new float[]{0.8f * mixer.channelScale(5), 10, 20, 30}, played.get(0), 0.0001f);
            sound.play(context, 40, 50, 60);
            assertEquals(2, played.size());
            assertEquals(1, pending.size(), "decoded sound is cached");
        } finally {
            Extensions.audio = saved;
            savedMixer.makeAudible();
        }
    }
}
