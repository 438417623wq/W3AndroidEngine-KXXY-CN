package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** The local LOL hero only. All gradients and bevels use the existing HUD atlas' white texel. */
final class LolJadeBars {
	final LolHeroVitals vitals = new LolHeroVitals();
	private final MeleeUIRpg hud;
	private final float[] vertices = new float[20];
	private float pulse;
	private int level = -1;
	private String levelText;
	private static final int GOLD = 0xffe1a0, BRONZE = 0x986234, INK = 0x071419;

	LolJadeBars(final MeleeUIRpg hud) {
		this.hud = hud;
	}

	void prepare(final int heroLevel, final float time) {
		if (this.level != heroLevel) {
			this.level = heroLevel;
			this.levelText = Integer.toString(heroLevel);
		}
		this.pulse = this.vitals.critical() ? (float) (0.5 + 0.5 * Math.sin(time * 4.4)) : 0f;
	}

	private static float tint(final int rgb, final float alpha) {
		return Color.toFloatBits(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * alpha));
	}

	// Two parallel edges of a trapezoid. Using one quad also keeps very small fills proportional to life.
	private void band(final SpriteBatch batch, final float x, final float y, final float w, final float h,
			final float bottomInset, final float topInset, final int bottom, final int top, final float a) {
		if (w <= 0 || h <= 0 || a <= 0) return;
		final TextureRegion pixel = this.hud.pixel;
		final float[] v = this.vertices;
		v[0] = x + bottomInset; v[1] = y;
		v[5] = x + topInset; v[6] = y + h;
		v[10] = x + w - topInset; v[11] = y + h;
		v[15] = x + w - bottomInset; v[16] = y;
		v[2] = v[17] = tint(bottom, a);
		v[7] = v[12] = tint(top, a);
		for (int i = 3; i < 20; i += 5) {
			v[i] = (pixel.getU() + pixel.getU2()) * 0.5f;
			v[i + 1] = (pixel.getV() + pixel.getV2()) * 0.5f;
		}
		batch.draw(pixel.getTexture(), v, 0, v.length);
	}

	private void strip(final SpriteBatch b, final float x, final float y, final float w, final float h,
			final int bottom, final int top, final float a) {
		band(b, x, y, w, h, 0, 0, bottom, top, a);
	}

	private void bevel(final SpriteBatch b, final float x, final float y, final float w, final float h,
			final float cut, final int bottom, final int top, final float a) {
		band(b, x, y, w, cut, cut, 0, bottom, bottom, a);
		strip(b, x, y + cut, w, h - 2 * cut, bottom, top, a);
		band(b, x, y + h - cut, w, cut, 0, cut, top, top, a);
	}

	private void badge(final SpriteBatch b, final float cx, final float cy, final float size, final float a) {
		final float w = size * (this.level >= 100 ? 1.28f : 1f);
		final float x = cx - w / 2, y = cy - size / 2, rim = Math.max(1f, size * 0.065f);
		bevel(b, x, y, w, size, size * 0.23f, BRONZE, GOLD, a);
		bevel(b, x + rim, y + rim, w - 2 * rim, size - 2 * rim, size * 0.19f, INK, 0x273f43, a);
		this.hud.drawCenteredText(b, this.levelText, cx, cy, size * 0.49f, w * 0.82f, 1f, 0.91f, 0.69f, a);
	}

	private void health(final SpriteBatch b, final float x, final float y, final float w, final float h,
			final boolean panel, final float a) {
		final LolHeroVitals v = this.vitals;
		final boolean low = v.critical();
		final float fill = w * v.hp;
		strip(b, x, y, w, h, 0x23363c, INK, a);
		strip(b, x + fill, y, w * (v.trail - v.hp), h, 0xcb792c, 0xffeab1, a);
		strip(b, x, y, fill, h, low ? 0x9f2023 : 0x086448, low ? 0xff5140 : 0x27db8c, a);
		strip(b, x, y + h * 0.83f, fill, h * 0.17f, low ? 0xff7760 : 0x46e4a1, low ? 0xffc286 : 0xaeffdc, a);
		if (low) strip(b, x, y, fill, h, 0xff6a45, 0xff9270, a * 0.32f * this.pulse);
		if (v.healTime > 0f) {
			final float flash = Math.max(0f, (v.healTime - 0.4f) / (LolHeroVitals.HEAL_TIME - 0.4f));
			strip(b, x, y, fill, h, 0x39ecb1, 0xcbffde, a * flash * 0.52f);
		}
		final float tick = Math.max(1f, w * 0.004f);
		final float edge = Math.min(fill, tick * 1.6f);
		strip(b, x + fill - edge, y, edge, h, 0xfff6c8, 0xffffff, a * 0.72f);
		for (int i = 1; i < 10; i++) {
			final float th = h * (panel ? 0.22f : 0.52f) * (i == 5 ? 1.65f : 1f);
			final float tw = tick * (i == 5 ? 1.8f : 1f);
			strip(b, x + w * i / 10 - tw / 2, y + h - th, tw, th, INK, INK, a * 0.7f);
		}
		if (panel) label(b, v.hpText, v.shortHp, x, y, w, h, a);
	}

	private void mana(final SpriteBatch b, final float x, final float y, final float w, final float h,
			final boolean panel, final float a) {
		strip(b, x, y, w, h, 0x122131, 0x0a141e, a);
		strip(b, x, y, w * this.vitals.mana, h, 0x1e428b, 0x45b8fa, a);
		if (panel) label(b, this.vitals.manaText, this.vitals.shortMana, x, y, w, h, a);
	}

	private void label(final SpriteBatch b, final String exact, final String abbreviated, final float x,
			final float y, final float w, final float h, final float a) {
		final float size = Math.min(h * 0.62f, w * 0.115f);
		final String text = this.hud.textWidth(exact, size) > w * 1.16f ? abbreviated : exact;
		final float plate = Math.min(w, this.hud.textWidth(text, size) + size * 1.5f);
		strip(b, x + (w - plate) / 2, y, plate, h, INK, INK, a * 0.39f);
		this.hud.drawCenteredText(b, text, x + w / 2, y + h / 2, size, w * 0.97f, 1f, 1f, 1f, a);
	}

	void world(final SpriteBatch b, final float center, final float modelTop, final float screenW,
			final float screenH, final boolean showNumbers) {
		final float s = Math.min(screenW, screenH), size = Math.max(18, s * 0.036f);
		final float width = size * 5.6f, pad = Math.max(1f, size * 0.075f);
		final float x = center - width / 2, y = modelTop + size * 0.29f;
		if (!Float.isFinite(x) || !Float.isFinite(y) || y < 0 || y + size > screenH || x + width < 0 || x > screenW) return;
		final boolean mp = this.vitals.maxMana > 0;
		final float hpH = size * (mp ? 0.38f : 0.49f), manaH = mp ? size * 0.15f : 0f;
		final float base = y + (size - hpH - manaH - (mp ? pad : 0)) / 2;
		final float hpY = base + (mp ? manaH + pad : 0);
		bevel(b, x - pad, base - pad, width + 2 * pad, hpY + hpH - base + 2 * pad, pad, INK, INK, 0.98f);
		health(b, x, hpY, width, hpH, false, 1f);
		if (mp) mana(b, x, base, width, manaH, false, 1f);
		badge(b, x - size * (this.level >= 100 ? 0.66f : 0.52f), y + size / 2, size, 1f);
		if (this.vitals.critical()) {
			final float cx = x + width + size * 0.47f;
			this.hud.drawCircle(b, this.hud.disc, cx, y + size / 2, size * 0.37f, 0.79f + this.pulse * 0.19f, 0.15f, 0.1f, 1f);
			this.hud.drawCenteredText(b, "!", cx, y + size / 2, size * 0.46f, size, 1f, 0.97f, 0.77f, 1f);
		}
		if (showNumbers && this.vitals.healTime > 0) {
			final float t = this.vitals.healTime / LolHeroVitals.HEAL_TIME;
			final float cy = y + size * (2.08f - 0.75f * t);
			if (cy + size * 0.4f < screenH) this.hud.drawPlatedText(b, this.vitals.healText, center, cy,
					size * 0.55f, 0.49f, 1f, 0.76f, Math.min(1f, t * 3));
		}
	}

	/** Keep room below the XP line for the original attributes and above the panel for buffs. */
	void panel(final SpriteBatch b, final MeleeUIRpg.Rect rect, final Texture icon, final String name,
			final float xp, final float a) {
		final float w = rect.w, h = rect.h, rim = Math.max(1f, h * 0.014f);
		final float diameter = portraitWidth(w, h), cx = rect.x + diameter * 0.5f;
		final float left = cx - diameter * 0.22f, frameW = rect.x + w - left;
		bevel(b, left, rect.y, frameW, h, h * 0.11f, BRONZE, GOLD, a);
		bevel(b, left + rim, rect.y + rim, frameW - 2 * rim, h - 2 * rim, h * 0.1f, INK, 0x1a343a, a);
		final float cy = rect.cy(), r = diameter * 0.5f;
		this.hud.drawCircle(b, this.hud.disc, cx, cy, r, 0.95f, 0.79f, 0.47f, a);
		this.hud.drawCircle(b, this.hud.disc, cx, cy, r * 0.94f, 0.04f, 0.11f, 0.13f, a);
		this.hud.drawRoundIcon(b, icon, cx, cy, r * 0.88f, 0, 1, 1, 1, a);
		badge(b, cx + r * 0.53f, cy - r * 0.63f, diameter * 0.35f, a);
		final float x = rect.x + diameter + h * 0.045f, span = rect.x + w - x - h * 0.12f;
		final float ty = rect.y + h * 0.844f, pctW = Math.min(span * 0.30f, h * 0.48f);
		final float nameW = Math.min(span - pctW - h * 0.065f, this.hud.textWidth(name, h * 0.137f));
		this.hud.drawCenteredText(b, name, x + nameW / 2, ty, h * 0.137f, nameW, 1f, 0.92f, 0.74f, a);
		final boolean low = this.vitals.critical();
		this.hud.drawCenteredText(b, this.vitals.percent, x + span - pctW / 2, ty, h * 0.13f, pctW,
				low ? 1f : 0.76f, low ? 0.58f : 1f, low ? 0.47f : 0.87f, a);
		final boolean mp = this.vitals.maxMana > 0;
		final float base = rect.y + h * 0.30f;
		if (mp) mana(b, x, base, span, h * 0.15f, true, a);
		health(b, x, base + h * (mp ? 0.18f : 0.04f), span, h * (mp ? 0.23f : 0.32f), true, a);
		strip(b, x, rect.y + h * 0.245f, span, h * 0.028f, 0x324047, 0x324047, a);
		strip(b, x, rect.y + h * 0.245f, span * xp, h * 0.028f, BRONZE, GOLD, a);
	}

	static float portraitWidth(final float w, final float h) {
		return Math.min(h * 0.95f, w * 0.32f);
	}
}
