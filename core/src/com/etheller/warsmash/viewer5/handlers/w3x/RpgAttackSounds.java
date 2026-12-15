package com.etheller.warsmash.viewer5.handlers.w3x;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.etheller.warsmash.viewer5.AudioContext;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CWeaponType;

/** Original, bundled air-swing sounds: no victim, armor sound or external game audio is needed. */
final class RpgAttackSounds {
	static final float DURATION = 0.24f;
	private final Map<String, UnitSound> sounds = new HashMap<>();

	static String pathFor(final String weaponSound, final CWeaponType weaponType) {
		if ((weaponType != null) && weaponType.isRanged()) {
			return "rpgAudio/attack-ranged.wav";
		}
		if ((weaponSound != null) && weaponSound.toLowerCase(Locale.ROOT).contains("heavy")) {
			return "rpgAudio/attack-heavy.wav";
		}
		return "rpgAudio/attack-swing.wav";
	}

	void play(final AudioContext context, final String weaponSound, final CWeaponType weaponType,
			final float x, final float y, final float z) {
		final String path = pathFor(weaponSound, weaponType);
		UnitSound sound = this.sounds.get(path);
		if (sound == null) {
			sound = UnitSound.combatOneShot(Gdx.files.internal(path), DURATION);
			this.sounds.put(path, sound);
		}
		sound.play(context, x, y, z);
	}
}
