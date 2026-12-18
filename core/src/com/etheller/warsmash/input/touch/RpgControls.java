package com.etheller.warsmash.input.touch;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
/** Single source of pixel bounds for the Android editor, game renderer and touch dispatch. Y increases upwards. */
public final class RpgControls {
	private static final Map<String, String> LABELS = new LinkedHashMap<>();
	private static final Map<String, String> PARENTS = new LinkedHashMap<>();
	public static final int PASSIVE_SLOTS = 16;
	public static final String[] BAG = new String[6], ORB = new String[6];
	public static final String[] PASSIVE = new String[PASSIVE_SLOTS];
	static {
		register("attackCircle", "普攻", "combat");
		register("minionCircle", "补兵", "combat");
		register("gateCircle", "建筑 / 传送门", "combat");
		register("skillPageCircle", "技能翻页", "combat");
		register("skillShowPill", "显示技能", "combat");
		register("cancelCircle", "取消施法", "combat");
		register("skill5", "技能 5", "combat");
		register("skill6", "技能 6", "combat");
		register("skill7", "技能 7", "combat");
		register("pingBtn", "信号", "minimap");
		register("minimapRect", "小地图", "minimap");
		register("heroPortraitRect", "英雄头像", "units");
		register("warehousePortraitRect", "仓库头像", "units");
		register("transferBtn", "传物", "units");
		register("cameraLockBtn", "镜头锁定", "units");
		register("questBtn", "任务", "topActions");
		register("alliesBtn", "盟友", "topActions");
		register("chatBtn", "聊天", "topActions");
		register("zoomBtn", "视距", "topActions");
		register("menuBtn", "菜单", "topMenu");
		register("skillToggleBtn", "技能开关", "topMenu");
		register("multiboardBtn", "面板开关", "topMenu");
		register("goldPill", "金币", "topResources");
		register("lumberPill", "木材", "topResources");
		register("foodPill", "人口", "topResources");
		register("inventoryHeroTabRect", "切换背包", "inventory");
		register("inventoryCollapseBtn", "折叠背包", "inventory");
		register("inventoryFooterTransferBtn", "背包传物", "inventory");
		register("inventoryFooterQuickBtn", "快速施法", "inventory");
		register("pickupBtn", "拾取", "pickup");
		register("lootListBtn", "附近掉落入口", "pickup");
		for (int i = 0; i < BAG.length; ++i) {
			BAG[i] = register("bag" + (i + 1), "背包 " + (i + 1), RpgHudLayout.MOD_INVENTORY);
			ORB[i] = register("orb" + (i + 1), "物品技能 " + (i + 1), RpgHudLayout.MOD_ITEM_SKILLS);
		}
		for (int i = 0; i < PASSIVE.length; ++i) {
			PASSIVE[i] = register("passive" + (i + 1), "被动 " + (i + 1), RpgHudLayout.MOD_PASSIVE_BAR);
		}
	}
	private static String register(String id, String label, String parent) {
		PARENTS.put(id, parent);
		LABELS.put(id, label);
		return id;
	}
	public static String label(String id) { return LABELS.get(id); }
	static Map<String, String> parents() { return Collections.unmodifiableMap(PARENTS); }
	public static String skill(int index) {
		return index < 4 ? RpgHudLayout.skillModuleId(index) : index == 4 ? "skill5" : index == 5 ? "skill6" : "skill7";
	}
	public static final class Box {
		public float x, y, w, h;
		public boolean round;
		private void set(float x, float y, float w, float h) {
			this.x = x; this.y = y; this.w = w; this.h = h;
		}
		private void set(float cx, float cy, float r) {
			this.round = true;
			set(cx - r, cy - r, 2 * r, 2 * r);
		}
		public float cx() { return x + w / 2; }
		public float cy() { return y + h / 2; }
		private void adjust(RpgHudLayout.ModuleConfig c, float width, float height) {
			float cx = cx() + c.dx * width, cy = cy() + c.dy * height;
			w = Math.min(width, w * c.scale);
			h = Math.min(height, h * c.scale);
			x = clamp(cx - w / 2, 0, width - w);
			y = clamp(cy - h / 2, 0, height - h);
		}
	}
	private static float clamp(float x, float min, float max) { return Math.max(min, Math.min(max, x)); }
	private final Map<String, Box> boxes = new LinkedHashMap<>();
	public final Map<String, Box> bounds = Collections.unmodifiableMap(boxes);
	private Box add(String id) {
		Box b = new Box();
		boxes.put(id, b);
		return b;
	}
	public final Box attackCircle = add("attackCircle");
	public final Box minionCircle = add("minionCircle");
	public final Box gateCircle = add("gateCircle");
	public final Box skillPageCircle = add("skillPageCircle");
	public final Box skillShowPill = add("skillShowPill");
	public final Box cancelCircle = add("cancelCircle");
	public final Box pingBtn = add("pingBtn");
	public final Box minimapRect = add("minimapRect");
	public final Box heroPortraitRect = add("heroPortraitRect");
	public final Box warehousePortraitRect = add("warehousePortraitRect");
	public final Box transferBtn = add("transferBtn");
	public final Box cameraLockBtn = add("cameraLockBtn");
	public final Box questBtn = add("questBtn");
	public final Box alliesBtn = add("alliesBtn");
	public final Box chatBtn = add("chatBtn");
	public final Box zoomBtn = add("zoomBtn");
	public final Box menuBtn = add("menuBtn");
	public final Box skillToggleBtn = add("skillToggleBtn");
	public final Box multiboardBtn = add("multiboardBtn");
	public final Box goldPill = add("goldPill");
	public final Box lumberPill = add("lumberPill");
	public final Box foodPill = add("foodPill");
	public final Box inventoryHeroTabRect = add("inventoryHeroTabRect");
	public final Box inventoryCollapseBtn = add("inventoryCollapseBtn");
	public final Box inventoryFooterTransferBtn = add("inventoryFooterTransferBtn");
	public final Box inventoryFooterQuickBtn = add("inventoryFooterQuickBtn");
	public final Box pickupBtn = add("pickupBtn");
	public final Box lootListBtn = add("lootListBtn");
	public final Box inventoryPanelRect = new Box(), inventoryHeaderRect = new Box();
	public final Box[] itemSlotRects = new Box[6], itemSkillCircles = new Box[6], extra = new Box[3];
	private final float[] tmp = new float[4];
	public RpgControls() {
		for (int i = 0; i < 6; i++) {
			itemSlotRects[i] = add(BAG[i]);
			itemSkillCircles[i] = add(ORB[i]);
		}
		for (int i = 0; i < 3; i++) extra[i] = add(skill(4 + i));
	}
	/** Derive all sibling anchors before applying independent edits. Older grouped saves supply the anchors. */
	public void layout(RpgHudLayout layout, float w, float h, boolean custom, boolean collapsed) {
		final float s = Math.min(w, h);
		final RpgHudLayout.ModuleConfig mMini = layout.module(RpgHudLayout.MOD_MINIMAP);
		final float mmW = Math.min(w * 0.155f, s * 0.32f) * mMini.scale;
		final float mmH = (s * 0.315f) * mMini.scale;
		final float mmX = clamp((w * 0.014f) + (mMini.dx * w), 0f, Math.max(0f, w - mmW));
		final float mmY = clamp((h - (h * 0.022f) - mmH) + (mMini.dy * h), 0f, Math.max(0f, h - mmH));
		this.minimapRect.set(mmX, mmY, mmW, mmH);
		this.pingBtn.set((mmX + mmW) - (s * 0.068f * mMini.scale), mmY + (s * 0.008f), s * 0.060f * mMini.scale,
				s * 0.036f * mMini.scale);
		// ②③ Hero & Warehouse & Transfer / Follow.
		final RpgHudLayout.ModuleConfig mUnits = layout.module(RpgHudLayout.MOD_UNITS);
		final float uSc = mUnits.scale;
		final float portW = s * 0.102f * uSc;
		final float portH = s * 0.114f * uSc;
		final float portX = (w * 0.014f) + (mUnits.dx * w);
		final float portY = (h - (h * 0.022f) - (s * 0.315f) - (s * 0.016f) - portH) + (mUnits.dy * h);
		this.heroPortraitRect.set(portX, portY, portW, portH);
		this.warehousePortraitRect.set(portX + portW + (s * 0.010f * uSc), portY, portW, portH);
		final float sideBtnX = this.warehousePortraitRect.x + portW + (s * 0.010f * uSc);
		final float sideBtnW = s * 0.098f * uSc;
		final float sideBtnH = (portH - (s * 0.010f * uSc)) * 0.5f;
		this.transferBtn.set(sideBtnX, portY + sideBtnH + (s * 0.010f * uSc), sideBtnW, sideBtnH);
		this.cameraLockBtn.set(sideBtnX, portY, sideBtnW, sideBtnH);
		// ⑩ Separate Top Pills — A: Quests / Allies / Chat / Zoom.
		final RpgHudLayout.ModuleConfig mTopAct = layout.module(RpgHudLayout.MOD_TOP_ACTIONS);
		final float taSc = mTopAct.scale;
		final float pillH = s * 0.068f * taSc;
		final float taX = (w * 0.178f) + (mTopAct.dx * w);
		final float taY = (h - (h * 0.022f) - pillH) + (mTopAct.dy * h);
		final float pGap = s * 0.009f * taSc;
		this.questBtn.set(taX, taY, s * 0.088f * taSc, pillH);
		this.alliesBtn.set(this.questBtn.x + this.questBtn.w + pGap, taY, s * 0.082f * taSc, pillH);
		this.chatBtn.set(this.alliesBtn.x + this.alliesBtn.w + pGap, taY, s * 0.082f * taSc, pillH);
		this.zoomBtn.set(this.chatBtn.x + this.chatBtn.w + pGap, taY, s * 0.108f * taSc, pillH);
		// ⑧ Separate Top Pills — C: Skill Toggle + Multiboard toggle + Menu.
		final RpgHudLayout.ModuleConfig mTopMenu = layout.module(RpgHudLayout.MOD_TOP_MENU);
		final float tmSc = mTopMenu.scale;
		final float tmH = s * 0.068f * tmSc;
		final float menuW = s * 0.114f * tmSc;
		final float skToggleW = s * 0.096f * tmSc;
		final float mbW = s * 0.096f * tmSc;
		final float tmGap = s * 0.008f * tmSc;
		final float tmRight = (w - (w * 0.014f)) + (mTopMenu.dx * w);
		final float tmY = (h - (h * 0.022f) - tmH) + (mTopMenu.dy * h);
		this.menuBtn.set(tmRight - menuW, tmY, menuW, tmH);
		this.skillToggleBtn.set(this.menuBtn.x - tmGap - skToggleW, tmY, skToggleW, tmH);
		this.multiboardBtn.set(this.skillToggleBtn.x - tmGap - mbW, tmY, mbW, tmH);
		// ⑩ Separate Top Pills — B: Gold / Lumber / Food.
		final RpgHudLayout.ModuleConfig mTopRes = layout.module(RpgHudLayout.MOD_TOP_RESOURCES);
		final float trSc = mTopRes.scale;
		final float resH = s * 0.068f * trSc;
		final float rGap = s * 0.008f * trSc;
		final float goldW = s * 0.128f * trSc;
		final float lumberW = s * 0.104f * trSc;
		final float foodW = s * 0.108f * trSc;
		final float resBlockW = goldW + lumberW + foodW + (rGap * 2f);
		final float resX = (this.multiboardBtn.x - (s * 0.014f) - resBlockW) + (mTopRes.dx * w);
		final float resY = (h - (h * 0.022f) - resH) + (mTopRes.dy * h);
		this.goldPill.set(resX, resY, goldW, resH);
		this.lumberPill.set(this.goldPill.x + goldW + rGap, resY, lumberW, resH);
		this.foodPill.set(this.lumberPill.x + lumberW + rGap, resY, foodW, resH);
		// ⑨ Redesigned HoK-style right-side 2x3 inventory: integrated Hero/Warehouse segmented tabs + collapse chevron
		// in header and compact inline footer (no clunky giant bar hanging underneath!).
		final RpgHudLayout.ModuleConfig mInv = layout.module(RpgHudLayout.MOD_INVENTORY);
		final float iSc = mInv.scale;
		final float slotSize = s * 0.068f * iSc;
		final float slotGap = s * 0.008f * iSc;
		final float invPad = s * 0.010f * iSc;
		final float invHeaderH = s * 0.046f * iSc;
		final float invFooterH = s * 0.036f * iSc;
		final int invColumns = custom ? 3 : 2;
		final int invRows = 6 / invColumns;
		final float invW = (slotSize * invColumns) + (slotGap * (invColumns - 1)) + (invPad * 2f);
		final float invH = collapsed ? invHeaderH
				: (invHeaderH + (slotSize * invRows) + (slotGap * (invRows - 1)) + invFooterH + (invPad * 2.0f));
		final float invX = (w - (w * 0.014f) - invW) + (mInv.dx * w);
		final float invTop = (h - (h * 0.022f) - (s * 0.072f)) + (mInv.dy * h);
		final float invY = invTop - invH;
		this.inventoryPanelRect.set(invX, invY, invW, invH);
		this.inventoryHeaderRect.set(invX, invTop - invHeaderH, invW, invHeaderH);
		final float collapseW = s * 0.042f * iSc;
		final float tabInnerPad = s * 0.006f * iSc;
		final float switchW = Math.max(s * 0.06f, invW - collapseW - (tabInnerPad * 3f));
		final float tabH = invHeaderH - (tabInnerPad * 1.5f);
		final float tabY = (invTop - invHeaderH) + (tabInnerPad * 0.75f);
		// Single spacious bag-toggle button on the left ("英雄包 ⇄" / "仓库包 ⇄") + collapse chevron on the right.
		this.inventoryHeroTabRect.set(invX + tabInnerPad, tabY, switchW, tabH);
		this.inventoryCollapseBtn.set((invX + invW) - collapseW - tabInnerPad, tabY, collapseW, tabH);
		for (int i = 0; i < 6; i++) {
			final int row = i / invColumns;
			final int col = i % invColumns;
			final float sx = invX + invPad + (col * (slotSize + slotGap));
			final float sy = (invTop - invHeaderH - (invPad * 0.7f)) - ((row + 1) * slotSize) - (row * slotGap);
			this.itemSlotRects[i].set(sx, sy, slotSize, slotSize);
		}
		final float footerY = invY + (invPad * 0.5f);
		final float halfFootW = (invW - (invPad * 2f) - slotGap) * 0.5f;
		this.inventoryFooterTransferBtn.set(invX + invPad, footerY, halfFootW, invFooterH);
		this.inventoryFooterQuickBtn.set(invX + invPad + halfFootW + slotGap, footerY, halfFootW, invFooterH);
		final RpgHudLayout.ModuleConfig mCombat = layout.module(RpgHudLayout.MOD_COMBAT);
		final float cSc = mCombat.scale;
		final float atkR = s * 0.098f * cSc;
		final float atkCx = (w - (s * 0.195f * cSc)) + (mCombat.dx * w);
		final float atkCy = (s * 0.182f * cSc) + (mCombat.dy * h);
		this.attackCircle.set(atkCx, atkCy, atkR);
		final float microR = s * 0.042f * cSc;
		this.minionCircle.set(atkCx - (s * 0.132f * cSc), atkCy - (s * 0.095f * cSc), microR);
		this.gateCircle.set(atkCx + (s * 0.115f * cSc), atkCy + (s * 0.138f * cSc), microR);
		final float outerR = s * 0.44f * cSc;
		// Page navigation moves out to the top of the outer arc, clear of the Stop button it used to sit on.
		if (layout.module("pageAnchor").visible && !custom) {
			this.skillPageCircle.set(atkCx + s * .131f * cSc, atkCy + s * .294f * cSc, s * .045f * cSc);
		} else {
			this.skillPageCircle.set(atkCx + (float) Math.cos(Math.toRadians(100)) * outerR,
					atkCy + (float) Math.sin(Math.toRadians(100)) * outerR, s * .045f * cSc);
		}
		this.cancelCircle.set(atkCx - (s * 0.44f * cSc), atkCy + (s * 0.42f * cSc), s * 0.056f * cSc);
		final float showSkW = s * 0.118f * cSc;
		final float showSkH = s * 0.050f * cSc;
		this.skillShowPill.set(atkCx - atkR - showSkW - (s * 0.018f * cSc), atkCy + (s * 0.04f * cSc), showSkW, showSkH);
		layout.pickupGeometry(w, h, tmp);
		this.pickupBtn.set(tmp[0], tmp[1], tmp[2]);
		layout.lootToggleGeometry(w, h, tmp);
		this.lootListBtn.set(tmp[0], tmp[1], tmp[2], tmp[3]);
		for (int i = 0; i < 6; ++i) {
			layout.itemSkillCellGeometry(i, w, h, tmp);
			itemSkillCircles[i].set(tmp[0], tmp[1], tmp[2]);
		}
		for (int i = 0; i < 3; ++i) {
			layout.extraSkillGeometry(i, w, h, tmp);
			extra[i].set(tmp[0], tmp[1], tmp[2]);
		}
		if (!custom) {
			for (Map.Entry<String, Box> e : boxes.entrySet()) e.getValue().adjust(layout.module(e.getKey()), w, h);
		}
	}
}
