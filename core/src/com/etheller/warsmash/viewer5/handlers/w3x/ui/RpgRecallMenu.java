package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.HashSet;
import java.util.Set;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUIRpg.Rect;

/** In-game picker. Retain the opening point even if the hero walks during selection. */
final class RpgRecallMenu {
    static final int CANCEL = -1, NONE = -2, POINT = 0, AUTO = 1, CHAT = 2;
    private static final int IDLE = Integer.MIN_VALUE;
    final Rect panel = new Rect(), close = new Rect();
    final Rect[] rows = {new Rect(), new Rect(), new Rect()};
    private final Set<Integer> captured = new HashSet<>();
    private int pointer = IDLE, pressed = NONE, current;
    private float downX, downY, unit, x, y;
    private boolean chatOnly;
    private String key, pointHint;
    CUnit hero;

    void open(final Preferences prefs, final String map, final CUnit target, final float px, final float py,
            final boolean restricted) {
        this.key = map;
        this.hero = target;
        this.x = px;
        this.y = py;
        this.pointHint = "保存位置  (" + Math.round(px) + ", " + Math.round(py) + ")";
        this.chatOnly = restricted;
        this.current = restricted || prefs.getBoolean(map + ":chat", false) ? CHAT
                : prefs.getBoolean(map + ":manual", false) ? POINT : AUTO;
    }

    boolean visible() { return this.key != null; }
    boolean matches(final String map) { return map.equals(this.key); }
    void dismiss() {
        this.key = null;
        this.hero = null;
        this.pointer = IDLE;
        this.pressed = NONE;
    }
    void reset() { dismiss(); this.captured.clear(); }

    String save(final Preferences prefs, final int choice) {
        if (!visible() || choice < POINT || choice > CHAT) return null;
        if (this.chatOnly && choice != CHAT) return "当前对局仅支持地图 hg 指令";
        final String k = this.key;
        if (choice == POINT) {
            prefs.putFloat(k + ":x", this.x).putFloat(k + ":y", this.y).putBoolean(k + ":manual", true);
            prefs.remove(k + ":chat");
        }
        else if (choice == AUTO) {
            prefs.remove(k + ":x"); prefs.remove(k + ":y"); prefs.remove(k + ":manual"); prefs.remove(k + ":chat");
        }
        else if (!this.chatOnly) prefs.putBoolean(k + ":chat", true);
        if (!this.chatOnly) prefs.flush();
        dismiss();
        return choice == POINT ? "已保存此地图回城点" : choice == AUTO ? "已恢复自动识别主基地" : "回城使用地图 hg 指令";
    }

    void layout(final float width, final float height) {
        final float s = this.unit = Math.min(height, width * 1.12f);
        final float w = s * .78f, h = s * .54f, left = (width - w) / 2, top = (height + h) / 2;
        this.panel.set(left, top - h, w, h);
        this.close.set(left + w - s * .10f, top - s * .10f, s * .10f, s * .10f);
        for (int i = 0; i < 3; i++) this.rows[i].set(left + s * .025f, top - s * (.225f + i * .137f),
                w - s * .05f, s * .122f);
    }

    private int hit(final float px, final float py) {
        if (!this.panel.contains(px, py) || this.close.contains(px, py)) return CANCEL;
        for (int i = 0; i < 3; i++) if (this.rows[i].contains(px, py)) return i;
        return NONE;
    }
    void down(final int id, final float px, final float py) {
        this.captured.add(id);
        if (this.captured.size() > 1) { this.pressed = NONE; return; }
        this.pointer = id;
        this.downX = px; this.downY = py;
        this.pressed = hit(px, py);
    }
    boolean moved(final int id, final float px, final float py) {
        if (id == this.pointer && Math.hypot(px - this.downX, py - this.downY) > this.unit * .03f) this.pressed = NONE;
        return this.captured.contains(id);
    }
    boolean owns(final int id) { return this.captured.contains(id); }
    int up(final int id, final float px, final float py, final boolean cancelled) {
        if (!this.captured.remove(id) || id != this.pointer) return NONE;
        moved(id, px, py);
        this.pointer = IDLE;
        final int choice = this.pressed;
        this.pressed = NONE;
        return !cancelled && hit(px, py) == choice ? choice : NONE;
    }

    void render(final MeleeUIRpg hud, final SpriteBatch batch, final int width, final int height) {
        final float s = this.unit;
        hud.drawRect(batch, 0, 0, width, height, .01f, .03f, .06f, .52f);
        hud.drawPanel(batch, this.panel, .04f, .105f, .15f, 1, .90f, .72f, .42f, 1);
        hud.emblem(batch, 0, this.panel.x + s * .065f, this.close.cy(), s * .068f, 1);
        hud.drawCenteredText(batch, "回城设置", this.panel.x + s * .205f, this.close.cy(), s * .032f,
                s * .19f, 1, .88f, .61f, 1);
        hud.drawCenteredText(batch, this.chatOnly ? "本局仅支持 hg" : "点选即保存 · 仅此地图", this.panel.cx() + s * .11f,
                this.close.cy(), s * .019f, s * .32f, .68f, .83f, .86f, 1);
        hud.drawRectText(batch, this.close, "×", s * .041f, 0, 1, .91f, .74f, 1);
        for (int i = 0; i < 3; i++) {
            final Rect r = this.rows[i];
            final boolean selected = i == this.current, active = selected || this.pressed == i;
            final float a = this.chatOnly && i != CHAT ? .4f : 1f;
            hud.drawPanel(batch, r, .07f, active ? .29f : .17f, active ? .30f : .22f, .99f,
                    .35f, active ? .91f : .43f, active ? .8f : .48f, a);
            hud.emblem(batch, i == POINT ? 3 : i == AUTO ? 0 : 2, r.x + s * .066f, r.cy(), s * .076f, a);
            final float cx = r.x + s * .34f;
            hud.drawCenteredText(batch, i == POINT ? "设为当前位置" : i == AUTO ? "自动寻找基地" : "地图 hg 指令",
                    cx, r.cy() + s * .022f, s * .026f, s * .4f, 1, .93f, .75f, a);
            hud.drawCenteredText(batch, i == POINT ? this.pointHint : i == AUTO ? "回到己方主基地" : "按地图规则发送 hg",
                    cx, r.cy() - s * .024f, s * .018f, s * .41f, .77f, .88f, .90f, a);
            hud.drawCenteredText(batch, selected ? "当前使用" : a < 1 ? "仅单机" : "选择", r.x + s * .625f, r.cy(),
                    s * .021f, s * .15f, selected ? .49f : .84f, 1, .89f, a);
        }
    }
}
