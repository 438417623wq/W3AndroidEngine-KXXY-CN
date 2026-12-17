package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.launcher.KxRuntime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.commandbuttons.CommandButtonListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CItem;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.ItemUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.item.CItemPawn;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrderRpgPawn;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilityShopPurhaseItem;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.AbstractCAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityDisableType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CLevelingAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.inventory.CAbilityInventory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellItems;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellUnits;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.neutral.CAbilityWayGate;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.BooleanAbilityTargetCheckReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrderRpgShop;
import com.etheller.warsmash.input.touch.RpgHudLayout;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.ExternStringMsgAbilityActivationReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUIRpg.Rect;

/** RPG-only projection of the map's command card. Never borrows the hero's command card or changes game stock. */
final class MeleeUIRpgShop implements CommandButtonListener {
    /** Four rows of four: the space the old description block used now shows ten more goods. */
    static final int PAGE_SIZE = 16;
    private static final int NPC_PAGE_SIZE = 4;
    /** A finger resting on a row this long asks for its details without ordering anything. */
    private static final float HOLD_SECONDS = 0.45f;
    // No action button: a tap on the goods orders it, a resting finger only explains it.
    private static final int NONE = -1, CLOSE = -2, PREVIOUS = -3, NEXT = -4,
            NPC_PREVIOUS = -5, NPC_NEXT = -6, BACK = -7, BUY = -8, SELL = -9, PAWN = -10;
    private final MeleeUI ui;
    private final MeleeUIRpg hud;
    private final List<CUnit> nearby = new ArrayList<>();
    private final List<CUnit> discovered = new ArrayList<>();
    private final TreeMap<Integer, Entry> slots = new TreeMap<>();
    private final List<Entry> entries = new ArrayList<>();
    private final List<Integer> menus = new ArrayList<>();
    private final Set<Integer> captured = new HashSet<>();
    final Rect panel = new Rect();
    private final Rect close = new Rect(), previous = new Rect(), next = new Rect();
    private final Rect npcPrevious = new Rect(), npcNext = new Rect(), back = new Rect();
    private final Rect grid = new Rect(), npcList = new Rect(), status = new Rect();
    private final Rect buyTab = new Rect(), sellTab = new Rect(), pawnButton = new Rect();
    private boolean selling;
    private CUnit seller;
    private String armedKey;
    private CItem armedItem;
    private final Rect[] itemRects = rects(PAGE_SIZE), npcRects = rects(NPC_PAGE_SIZE);
    private boolean open;
    private CUnit npc;
    private CUnit buyer;
    private int page, npcPage, selectedIndex;
    private int pageSize = PAGE_SIZE;
    private boolean horizontal;
    int pageSize() { return this.pageSize; }

    static String kind(final CUnit target) {
        if (target.getFirstAbilityOfType(CAbilityWayGate.class) != null) return "传送门";
        if (target.getFirstAbilityOfType(CAbilitySellItems.class) != null) return "商店";
        if (target.getFirstAbilityOfType(CAbilitySellUnits.class) != null) return "招募";
        if (target.getFirstAbilityOfType(CAbilityShopPurhaseItem.class) != null) return "收购";
        return "NPC";
    }
    private float scanDelay, refreshDelay, unit;
    private float holdSeconds, holdX, holdY;
    private boolean held;
    private int pointer = Integer.MIN_VALUE, pressed = NONE;
    private float downX, downY;
    private boolean dragged;
    private String pressedKey;
    private int pressedOrder;
    private CUnit pressedNpc;
    private CUnit pressedBuyer;
    private CUnit pressedSeller;
    private CItem pressedItem;
    private final float[] geometry = new float[4];
    private float alpha = 1f;
    private long sentAt;

    static final class Entry {
        final int ability, order, gold, lumber, food, mana, stock;
        final boolean menu;
        final Texture icon;
        final String title, body, key;
        final float cooldown;
        CItem item;

        Entry(final int x, final int y, final Texture icon, final int ability, final int order,
                final boolean menu, final String title, final String body, final int gold, final int lumber,
                final int food, final int mana, final float cooldown, final int stock) {
            this.icon = icon;
            this.ability = ability;
            this.order = order;
            this.menu = menu;
            this.title = plain(title).isEmpty() ? "未命名" : plain(title);
            this.body = plain(body);
            // Order becomes zero when disabled. Keep the same selection as stock/requirements change.
            this.key = ability + ":" + x + ":" + y + ":" + this.title;
            this.gold = gold;
            this.lumber = lumber;
            this.food = food;
            this.mana = mana;
            this.cooldown = cooldown;
            this.stock = stock;
        }
    }

    MeleeUIRpgShop(final MeleeUI ui, final MeleeUIRpg hud) {
        this.ui = ui;
        this.hud = hud;
    }

    private static Rect[] rects(final int count) {
        final Rect[] result = new Rect[count];
        for (int i = 0; i < count; i++) result[i] = new Rect();
        return result;
    }

    static String plain(final String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\|[cC][0-9a-fA-F]{8}", "").replaceAll("\\|[rR]", "")
                .replace("|n", "\n").replace("|N", "\n").trim();
    }

    boolean isOpen() { return this.open; }
    int nearbyCount() { int count = 0; for (final CUnit c : this.nearby) if (inRange(c)) count++; return count; }
    CUnit nearest() { for (final CUnit c : this.nearby) if (inRange(c)) return c; return null; }
    List<Entry> entries() { return this.entries; }

    static boolean supported(final CUnit candidate, final CSimulation game) {
        if ((candidate == null) || candidate.isDead() || candidate.isHidden() || candidate.isRemovedFromGame()
                || (candidate.getFirstAbilityOfType(CAbilityWayGate.class) != null)) return false;
        if ((candidate.getFirstAbilityOfType(CAbilitySellItems.class) != null)
                || (candidate.getFirstAbilityOfType(CAbilityShopPurhaseItem.class) != null)
                || (candidate.getFirstAbilityOfType(CAbilitySellUnits.class) != null)
                || (candidate.getNeutralBuildingData() != null)) return true;
        // Passive NPCs can show quest/display abilities. Ordinary armies and hostile creeps are not shops.
        if ((game == null) || (candidate.getPlayerIndex() != game.getGameData().getMaxPlayers() - 1)) return false;
        for (final CAbility ability : candidate.getAbilities()) {
            if (displayable(ability)) return true;
        }
        return false;
    }

    private boolean visible(final CUnit candidate) {
        return supported(candidate, game()) && candidate.isVisible(game(), this.ui.localPlayer.getId());
    }

    private CSimulation game() { return this.ui.war3MapViewer.simulation; }

    boolean inRange(final CUnit candidate) {
        return visible(candidate) && COrderRpgShop.inRange(candidate, this.buyer, this.ui.localPlayer.getId());
    }

    void update(final CUnit driven, final float dt) {
        if (this.buyer != driven) { this.armedKey = null; clearHold(); }
        this.buyer = driven;
        final CUnit holder = this.hud.inventoryOwnerUnit();
        if (this.seller != holder) {
            this.seller = holder;
            this.armedKey = null;
            clearHold();
            this.refreshDelay = 0;
        }
        if ((driven == null) || driven.isDead() || (this.ui.localPlayer == null)) {
            close();
            this.nearby.clear();
            return;
        }
        this.scanDelay -= dt;
        if (this.scanDelay <= 0f) {
            scan();
            this.scanDelay = 0.25f;
        }
        if (!this.open) return;
        if ((this.npc == null) || !visible(this.npc)) {
            close();
            return;
        }
        this.refreshDelay -= dt;
        if (this.refreshDelay <= 0f) {
            refresh();
            this.refreshDelay = 0.10f;
        }
        // Details are asked for by resting a finger, so the timer only runs while that finger stays put.
        if ((this.pointer != Integer.MIN_VALUE) && !this.dragged && !this.held && holdTarget()) {
            this.holdSeconds += dt;
            if (this.holdSeconds >= HOLD_SECONDS) this.held = true;
        }
    }

    /** True while the card of the pressed row is showing; it hides again the moment the finger moves or lifts. */
    boolean holding() {
        return this.open && this.held && !this.dragged && (this.pointer != Integer.MIN_VALUE);
    }

    /** The row under the resting finger, or null when it names no product or NPC. */
    private boolean holdTarget() {
        if ((this.pressed >= 0) && (this.pressed < this.pageSize)) {
            return (this.page * this.pageSize + this.pressed) < this.entries.size();
        }
        if (this.pressed >= 100) {
            return (this.npcPage * NPC_PAGE_SIZE + this.pressed - 100) < this.nearby.size();
        }
        return false;
    }

    private void clearHold() {
        this.holdSeconds = 0f;
        this.held = false;
    }

    /**
     * Details of the held row, in the same shape the HUD already draws for skills and carried items. The pressed key
     * is checked again because the card is rebuilt from the shop's own refresh every tenth of a second.
     */
    MeleeUIRpg.SkillInfo holdInfo() {
        if (!holding()) return null;
        if ((this.pressed >= 0) && (this.pressed < this.pageSize)) {
            final int index = this.page * this.pageSize + this.pressed;
            if (index >= this.entries.size()) return null;
            final Entry entry = this.entries.get(index);
            if ((this.pressedKey != null) && !entry.key.equals(this.pressedKey)) return null;
            final String body = entry.body.isEmpty() ? "该商品暂无详细介绍。" : entry.body;
            return new MeleeUIRpg.SkillInfo(entry.title, body + "\n" + entryDetail(entry), entry.icon, true,
                    this.holdX, this.holdY);
        }
        if (this.pressed >= 100) {
            final int index = this.npcPage * NPC_PAGE_SIZE + this.pressed - 100;
            if ((index < 0) || (index >= this.nearby.size())) return null;
            final CUnit target = this.nearby.get(index);
            if ((this.pressedNpc != null) && (target != this.pressedNpc)) return null;
            return new MeleeUIRpg.SkillInfo(plain(target.getName()), npcDetail(target), null, false,
                    this.holdX, this.holdY);
        }
        return null;
    }

    private String entryDetail(final Entry entry) {
        final StringBuilder out = new StringBuilder();
        if (entry.gold > 0) out.append("金 ").append(entry.gold).append("  ");
        if (entry.lumber > 0) out.append("木 ").append(entry.lumber).append("  ");
        if (entry.food > 0) out.append("人口 ").append(entry.food).append("  ");
        if (entry.mana > 0) out.append("法力 ").append(entry.mana).append("  ");
        if ((entry.stock >= 0) && sells(ability(entry))) out.append("库存 ").append(entry.stock).append("  ");
        if (this.selling && entry.stock > 0) out.append("数量／次数 ").append(entry.stock).append(" · 整件回收  ");
        out.append(actionLabel(entry));
        return out.toString().trim();
    }

    private String npcDetail(final CUnit target) {
        final StringBuilder out = new StringBuilder(!inRange(target) ? "距离过远"
                : target.getFirstAbilityOfType(CAbilitySellItems.class) != null ? "商店"
                        : target.getFirstAbilityOfType(CAbilitySellUnits.class) != null ? "招募"
                        : target.getFirstAbilityOfType(CAbilityShopPurhaseItem.class) != null ? "收购" : "NPC");
        if (target != this.npc) {
            return out.append(" · 点按切换到此 NPC").toString();
        }
        if (this.entries.isEmpty()) {
            return out.append(" · 暂无可交互内容").toString();
        }
        out.append(" · ").append(this.entries.size()).append(" 项\n");
        int shown = 0;
        for (final Entry entry : this.entries) {
            if (shown == 3) {
                out.append(" 等 ").append(this.entries.size()).append(" 项");
                break;
            }
            if (shown > 0) out.append(" · ");
            out.append(entry.title);
            shown++;
        }
        return out.toString();
    }

    private void scan() {
        this.discovered.clear();
        for (final CUnit candidate : game().getUnits()) {
            if ((candidate != this.buyer) && inRange(candidate)) {
                this.discovered.add(candidate);
            }
        }
        this.discovered.sort(Comparator.comparingDouble(c -> distanceSquared(c, this.buyer)));
        if (!this.open) this.nearby.clear();
        // Keep a selected out-of-range shop, disabled, without jumping to another shop under a finger.
        this.nearby.removeIf(c -> !visible(c) || ((c != this.npc) && !this.discovered.contains(c)));
        for (final CUnit c : this.discovered) if (!this.nearby.contains(c)) this.nearby.add(c);
        this.npcPage = Math.min(this.npcPage, lastPage(this.nearby.size(), NPC_PAGE_SIZE));
    }

    private static double distanceSquared(final CUnit a, final CUnit b) {
        final double dx = a.getX() - b.getX(), dy = a.getY() - b.getY();
        return dx * dx + dy * dy;
    }

    boolean open(final CUnit target, final CUnit driven) {
        if (!KxRuntime.SHOP.enabled()) return false;
        this.buyer = driven;
        this.seller = this.hud.inventoryOwnerUnit();
        if ((driven == null) || driven.isDead() || !visible(target)) return false;
        scan();
        this.open = true;
        if (!this.nearby.contains(target)) this.nearby.add(target);
        selectNpc(target);
        this.npcPage = this.nearby.indexOf(target) / NPC_PAGE_SIZE;
        return true;
    }

    void close() {
        this.open = false;
        this.selling = false;
        this.armedKey = null;
        this.npc = null;
        this.menus.clear();
        this.entries.clear();
        this.slots.clear();
        clearHold();
        this.refreshDelay = 0;
        this.scanDelay = 0;
        // Captured fingers stay captured until release, even if the shop closes in the meantime.
    }

    void cancelPointers() {
        this.captured.clear();
        this.pointer = Integer.MIN_VALUE;
        this.pressed = NONE;
        clearHold();
    }

    private void selectNpc(final CUnit target) {
        this.npc = target;
        this.selling = target.getFirstAbilityOfType(CAbilityShopPurhaseItem.class) != null
                && target.getFirstAbilityOfType(CAbilitySellItems.class) == null
                && target.getFirstAbilityOfType(CAbilitySellUnits.class) == null;
        this.armedKey = null;
        this.menus.clear();
        this.page = 0;
        this.selectedIndex = 0;
        clearHold();
        this.entries.clear();
        refresh();
    }

    private void refresh() {
        final Entry previousEntry = selected();
        this.slots.clear();
        if (this.selling) {
            refreshCarried();
            finishRefresh(previousEntry == null ? null : previousEntry.key);
            if (selected() == null || selected().item != this.armedItem || !selected().key.equals(this.armedKey)) this.armedKey = null;
            return;
        }
        final RenderUnit render = this.ui.war3MapViewer.getRenderPeer(this.npc);
        if (render != null) {
            render.populateCommandCard(game(), this.ui.rootFrame, this, this.ui.war3MapViewer.getAbilityDataUI(),
                    this.menus.isEmpty() ? 0 : this.menus.get(this.menus.size() - 1), false, this.ui.localPlayer.getId());
        }
        // Neutral display NPCs have no shared control. Expose only their public spell/passive descriptions,
        // never grant permission to execute a command suppressed by the native visitor.
        if (this.menus.isEmpty() && (this.npc.getPlayerIndex() == game().getGameData().getMaxPlayers() - 1)) {
            for (final CAbility a : this.npc.getAbilities()) {
                if (!displayable(a) || this.slots.values().stream().anyMatch(e -> e.ability == a.getHandleId())) continue;
                final AbilityUI data = this.ui.war3MapViewer.getAbilityDataUI().getUI(a.getAlias());
                if ((data == null) || (data.getLevelCount() == 0)) continue;
                final int level = a instanceof CLevelingAbility ? ((CLevelingAbility) a).getLevel() : 1;
                final IconUI icon = data.getOnIconUI(Math.max(0, level - 1));
                if (icon == null) continue;
                commandButton(icon.getButtonPositionX(), icon.getButtonPositionY(), icon.getIcon(), a.getHandleId(),
                        0, 0, false, false, false, icon.getToolTip(), icon.getUberTip(), icon.getHotkey(),
                        0, 0, 0, 0, 0, 0, -1);
            }
        }
        finishRefresh(previousEntry == null ? null : previousEntry.key);
    }

    private void refreshCarried() {
        final CAbilityInventory bag = this.seller == null ? null : this.seller.getInventoryData();
        if (bag == null) return;
        for (int i = 0; i < bag.getItemCapacity(); i++) {
            final CItem item = bag.getItemInSlot(i);
            if (item == null) continue;
            final ItemUI data = this.ui.war3MapViewer.getAbilityDataUI() == null ? null
                    : this.ui.war3MapViewer.getAbilityDataUI().getItemUI(item.getTypeId());
            final String title = item.getNameOverride() != null ? item.getNameOverride()
                    : data == null ? item.getTypeId().toString() : data.getName();
            final IconUI icon = data == null ? null : data.getIconUI();
            final Entry e = new Entry(i, item.getHandleId(), icon == null ? null : icon.getIcon(),
                    bag.getHandleId(), item.getHandleId(), false, title,
                    item.getDescriptionOverride() != null ? item.getDescriptionOverride() : icon == null ? "" : icon.getUberTip(),
                    game().getGameplayConstants().getPawnItemValue(item.getItemType().getGoldCost()),
                    game().getGameplayConstants().getPawnItemValue(item.getItemType().getLumberCost()),
                    0, 0, 0, item.getCharges());
            e.item = item;
            this.slots.put(i, e);
        }
    }

    private String pawnError(final Entry e) {
        final CAbilityInventory bag = this.seller == null ? null : this.seller.getInventoryData();
        return COrderRpgPawn.rejection(game(), this.seller, bag, e == null ? null : e.item,
                this.npc, this.ui.localPlayer.getId());
    }

    void switchTab(final boolean sell) {
        this.selling = sell;
        this.armedKey = null;
        this.menus.clear();
        this.page = 0;
        this.entries.clear();
        clearHold();
        refresh();
    }

    boolean sellSelected() {
        final CUnit holder = this.hud.inventoryOwnerUnit();
        final Entry before = selected();
        if (!this.open || !this.selling || holder != this.seller || before == null
                || before.item != this.armedItem || !before.key.equals(this.armedKey)) return false;
        final CItem expected = before.item;
        refresh();
        final Entry e = selected();
        if (e == null || e.item != expected || !e.key.equals(this.armedKey)) return false;
        final String error = pawnError(e);
        if (error != null) { this.hud.showToast(localMessage(error)); return false; }
        if (this.sentAt != 0 && System.nanoTime() - this.sentAt < 300_000_000L) return false;
        this.sentAt = System.nanoTime();
        this.armedKey = null;
        this.hud.yieldJoystickToItemOrder(this.seller);
        this.ui.unitOrderListener.issueDropItemAtTargetOrder(this.seller.getHandleId(),
                COrderRpgShop.encodeAbility(e.ability), OrderIds.dropitem, e.item.getHandleId(), this.npc.getHandleId(), false);
        return true;
    }

    static boolean displayable(final CAbility a) {
        return a.isIconShowing() && (a.getContainerMenuOrderId() == 0)
                && ((a.getAbilityCategory() == CAbilityCategory.PASSIVE) || (a.getAbilityCategory() == CAbilityCategory.SPELL))
                && (!(a instanceof AbstractCAbility) || (!((AbstractCAbility) a).isDisabled(CAbilityDisableType.PLAYER)
                && !((AbstractCAbility) a).isDisabled(CAbilityDisableType.REQUIREMENTS)));
    }

    void finishRefresh(final String selectedKey) {
        this.entries.clear();
        this.entries.addAll(this.slots.values());
        this.page = Math.min(this.page, lastPage(this.entries.size(), this.pageSize));
        int match = -1;
        for (int i = 0; i < this.entries.size(); i++) {
            if (this.entries.get(i).key.equals(selectedKey)) { match = i; break; }
        }
        this.selectedIndex = match >= 0 ? match : Math.min(this.page * this.pageSize, this.entries.size() - 1);
        if (match < 0) clearHold();
        else this.page = match / this.pageSize;
    }

    static int lastPage(final int size, final int pageSize) { return Math.max(0, (size - 1) / pageSize); }

    Entry selected() {
        return (this.selectedIndex >= 0) && (this.selectedIndex < this.entries.size())
                ? this.entries.get(this.selectedIndex) : null;
    }

    @Override
    public void commandButton(final int x, final int y, final Texture icon, final int ability, final int order,
            final int autoCast, final boolean active, final boolean autoCastActive, final boolean menu,
            final String title, final String body, final char hotkey, final int gold, final int lumber,
            final int food, final int mana, final float cooldown, final float cooldownMax, final int stock) {
        if ((x < 0) || (y < 0)) return;
        int slot = Math.min(2, y) * 4 + Math.min(3, x);
        // Same collision resolution as the native card. Excess script entries remain available on extra pages.
        while ((slot >= 0) && this.slots.containsKey(slot)) slot--;
        if (slot < 0) {
            slot = 0;
            while (this.slots.containsKey(slot)) slot++;
        }
        this.slots.put(slot, new Entry(x, y, icon, ability, order, menu, title, body, gold, lumber,
                food, mana, cooldown, stock));
    }

    @Override public void buff(final Texture icon, final int level, final String tip, final String uberTip,
            final boolean positive, final boolean leveled) { }
    @Override public void timedLifeBar(final int level, final String tip, final float remaining, final float max) { }

    private CAbility ability(final Entry entry) {
        if ((this.npc != null) && (entry != null)) {
            for (final CAbility a : this.npc.getAbilities()) if (a.getHandleId() == entry.ability) return a;
        }
        return null;
    }

    private static boolean sells(final CAbility ability) {
        return (ability instanceof CAbilitySellItems) || (ability instanceof CAbilitySellUnits);
    }

    private String constraint(final Entry entry) {
        return COrderRpgShop.rejection(game(), this.npc, this.buyer, this.ui.localPlayer.getId(),
                ability(entry), entry.order);
    }

    private String localMessage(final String key) {
        final String text = this.ui.rootFrame == null ? null : this.ui.rootFrame.getErrorString(key);
        return text == null || text.isEmpty() ? key : plain(text);
    }

    String actionLabel(final Entry entry) {
        if (this.selling) {
            if (entry == null) return "背包中没有物品";
            final String error = pawnError(entry);
            return error == null ? "出售" : localMessage(error);
        }
        if (!inRange(this.npc)) return "请靠近商店";
        if (entry == null) return "暂无内容";
        if (entry.menu) return "进入";
        final CAbility a = ability(entry);
        if ((entry.stock == 0) && sells(a)) return "等待补货";
        if (entry.cooldown > 0) return "冷却 " + (int) Math.ceil(entry.cooldown) + "s";
        if (this.ui.localPlayer.getGold() < entry.gold) return "金币不足";
        if (this.ui.localPlayer.getLumber() < entry.lumber) return "木材不足";
        if (entry.order == 0 && !sells(a)) return "仅供展示";
        final String error = constraint(entry);
        if (error != null) return localMessage(error);
        if (entry.order == 0) return "条件不足";
        return a instanceof CAbilitySellItems ? "购买" : a instanceof CAbilitySellUnits ? "招募" : "执行";
    }

    boolean activate(final String expectedKey, final CUnit expectedNpc, final int expectedOrder) {
        if (!this.open || (this.npc != expectedNpc)) return false;
        if (!inRange(this.npc)) {
            this.hud.showToast("请靠近商店");
            return false;
        }
        refresh();
        final Entry e = selected();
        if ((e == null) || !e.key.equals(expectedKey) || (e.order != expectedOrder)) {
            this.hud.showToast(e != null && e.key.equals(expectedKey) && e.order == 0 ? actionLabel(e) : "商品或指令已变化，请重新选择");
            return false;
        }
        if (e.menu) {
            if (e.order == 0) return false;
            this.menus.add(e.order);
            this.entries.clear();
            this.page = 0;
            clearHold();
            refresh();
            return true;
        }
        final CAbility a = ability(e);
        if ((this.sentAt != 0) && (System.nanoTime() - this.sentAt < 300_000_000L)) return false;
        if ((e.order == 0) || (a == null)) {
            this.hud.showToast(actionLabel(e));
            return false;
        }
        final String error = constraint(e);
        if (error != null) {
            this.hud.showToast(localMessage(error));
            return false;
        }
        final ExternStringMsgAbilityActivationReceiver receiver = new ExternStringMsgAbilityActivationReceiver();
        a.checkCanUse(game(), this.npc, this.ui.localPlayer.getId(), e.order, false, receiver.reset());
        if (!receiver.isUseOk()) {
            if ((receiver.getExternStringKey() != null) && !receiver.getExternStringKey().isEmpty())
                this.hud.showToast(localMessage(receiver.getExternStringKey()));
            else this.hud.showToast("当前条件不满足，请查看介绍");
            return false;
        }
        final BooleanAbilityTargetCheckReceiver<Void> target = new BooleanAbilityTargetCheckReceiver<>();
        a.checkCanTargetNoTarget(game(), this.npc, this.ui.localPlayer.getId(), e.order, false, target.reset());
        if (target.isTargetable() && !a.needsTargetFromCommandCard(e.order)) {
            this.sentAt = System.nanoTime();
            // A synchronous simulation rejection must not be overwritten by a dispatch toast.
            if (!sells(a)) this.hud.showToast("指令已提交");
            this.ui.unitOrderListener.issueTargetOrder(this.npc.getHandleId(), COrderRpgShop.encodeAbility(a.getHandleId()),
                    e.order, this.buyer.getHandleId(), false);
        }
        else {
            this.ui.activeCommand = a;
            this.ui.activeCommandUnit = this.ui.war3MapViewer.getRenderPeer(this.npc);
            this.ui.activeCommandOrderId = e.order;
            this.ui.commands.clearAndRepopulateCommandCard();
            close();
            this.hud.showToast("请选择目标");
        }
        return true;
    }

    void layout(final float width, final float height) {
        layout(width, height, RtsOverlayState.get().rpgLayout());
    }

    void layout(final float width, final float height, final RpgHudLayout layout) {
        layout.shopGeometry(width, height, this.geometry);
        this.unit = Math.min(width, height) * (this.geometry[3] / (height * 0.65f));
        this.alpha = layout.module(RpgHudLayout.MOD_SHOP).alpha;
        final float s = this.unit;
        final float x = this.geometry[0], w = this.geometry[2];
        this.panel.set(x, this.geometry[1], w, this.geometry[3]);
        final float pad = s * .010f, header = s * .075f;
        final float top = this.panel.y + this.panel.h - header;
        this.close.set(x + w - header, top, header, header);
        this.back.set(x + pad, top + pad, s * .105f, header - 2 * pad);
        // The threshold follows usable panel space, including the player's chosen scale.
        this.horizontal = w < 530 || this.panel.h < 365;
        final int cols = this.horizontal ? 3 : 4;
        if (this.pageSize != cols * cols) {
            // A resize during a tap must never purchase the item now under that finger.
            this.pointer = Integer.MIN_VALUE;
            this.pressed = NONE;
            this.armedKey = null;
            clearHold();
            this.pageSize = cols * cols;
            this.page = Math.max(0, this.selectedIndex) / this.pageSize;
        }
        final float leftW = this.horizontal ? 0 : Math.min(w * .22f, s * .22f);
        final float strip = this.horizontal ? s * .085f : 0;
        if (this.horizontal) {
            final float arrow = s * .062f;
            this.npcList.set(x, top - strip, w, strip);
            this.npcPrevious.set(x + pad, top - strip + pad, arrow, strip - pad);
            this.npcNext.set(x + w - pad - arrow, this.npcPrevious.y, arrow, strip - pad);
            final float stride = (w - 2 * arrow - 3 * pad) / NPC_PAGE_SIZE;
            for (int i = 0; i < NPC_PAGE_SIZE; i++) this.npcRects[i].set(x + 2 * pad + arrow + i * stride,
                    this.npcPrevious.y, stride - pad, strip - pad);
        }
        else {
            this.npcList.set(x, this.panel.y, leftW, top - this.panel.y);
            this.npcPrevious.set(x + pad, this.panel.y + pad, (leftW - pad * 3) / 2, s * .06f);
            this.npcNext.set(this.npcPrevious.x + this.npcPrevious.w + pad, this.npcPrevious.y,
                    this.npcPrevious.w, this.npcPrevious.h);
            final float rowH = (this.npcList.h - s * .13f) / NPC_PAGE_SIZE;
            for (int i = 0; i < NPC_PAGE_SIZE; i++) this.npcRects[i].set(x + pad, top - s * .05f - (i + 1) * rowH,
                    leftW - 2 * pad, rowH - pad);
        }
        final float gx = x + leftW + pad, gw = w - leftW - 2 * pad;
        final float navH = s * .062f, navY = top - strip - navH;
        this.next.set(x + w - pad - s * .11f, navY, s * .11f, navH - pad * .5f);
        this.previous.set(this.next.x - s * .075f, navY, s * .065f, this.next.h);
        this.buyTab.set(gx, navY, s * .103f, this.next.h);
        this.sellTab.set(gx + s * .113f, navY, s * .103f, this.next.h);
        this.status.set(gx, this.panel.y + pad, gw, s * .062f);
        this.pawnButton.set(gx + gw - s * .17f, this.status.y, s * .17f, this.status.h);
        final float bottom = this.status.y + this.status.h;
        this.grid.set(gx, bottom, gw, navY - pad - bottom);
        final float cellW = (gw + pad) / cols - pad, cellH = (this.grid.h + pad) / cols - pad;
        for (int i = 0; i < this.pageSize; i++) this.itemRects[i].set(gx + (i % cols) * (cellW + pad),
                this.grid.y + this.grid.h - cellH - (i / cols) * (cellH + pad), cellW, cellH);
    }

    private int hit(final float x, final float y) {
        if (this.close.contains(x, y)) return CLOSE;
        if (this.buyTab.contains(x, y)) return BUY;
        if (this.sellTab.contains(x, y)) return SELL;
        if (this.selling && this.pawnButton.contains(x, y)) return PAWN;
        if (!this.menus.isEmpty() && this.back.contains(x, y)) return BACK;
        if (this.previous.contains(x, y)) return PREVIOUS;
        if (this.next.contains(x, y)) return NEXT;
        if (this.npcPrevious.contains(x, y)) return NPC_PREVIOUS;
        if (this.npcNext.contains(x, y)) return NPC_NEXT;
        for (int i = 0; i < NPC_PAGE_SIZE; i++) if (this.npcRects[i].contains(x, y)) return 100 + i;
        for (int i = 0; i < this.pageSize; i++) if (this.itemRects[i].contains(x, y)) return i;
        return NONE;
    }

    boolean pointerDown(final int id, final float x, final float y) {
        if (!this.open || !this.panel.contains(x, y)) return false;
        this.captured.add(id);
        if (this.pointer != Integer.MIN_VALUE) return true;
        this.pointer = id;
        this.pressed = hit(x, y);
        this.downX = x;
        this.downY = y;
        this.dragged = false;
        clearHold();
        this.pressedNpc = this.npc;
        this.pressedBuyer = this.buyer;
        this.pressedSeller = this.seller;
        this.pressedItem = selected() == null ? null : selected().item;
        final Entry e = selected();
        this.pressedKey = e == null ? null : e.key;
        this.pressedOrder = e == null ? 0 : e.order;
        if ((this.pressed >= 0) && (this.pressed < this.pageSize)) {
            final int index = this.page * this.pageSize + this.pressed;
            final Entry cell = index < this.entries.size() ? this.entries.get(index) : null;
            this.pressedKey = cell == null ? null : cell.key;
            this.pressedOrder = cell == null ? 0 : cell.order;
            this.pressedItem = cell == null ? null : cell.item;
            final Rect r = this.itemRects[this.pressed];
            this.holdX = r.cx();
            this.holdY = r.cy();
        }
        if (this.pressed >= 100) {
            final int index = this.npcPage * NPC_PAGE_SIZE + this.pressed - 100;
            this.pressedNpc = index < this.nearby.size() ? this.nearby.get(index) : null;
            final Rect row = this.npcRects[this.pressed - 100];
            this.holdX = row.cx();
            this.holdY = row.cy();
        }
        return true;
    }

    boolean pointerMoved(final int id, final float x, final float y) {
        if (!this.captured.contains(id)) return false;
        if (this.pointer == id) {
            this.dragged |= Math.hypot(x - this.downX, y - this.downY) > this.unit * 0.018f;
            if (this.dragged) clearHold();
        }
        return true;
    }

    boolean pointerUp(final int id, final float x, final float y, final boolean cancelled) {
        if (!this.captured.remove(id)) return false;
        if (this.pointer != id) return true;
        pointerMovedBeforeRelease(x, y);
        this.pointer = Integer.MIN_VALUE;
        // Lifting the finger closes the details card; the tap itself is handled below exactly as before.
        final boolean wasHeld = this.held;
        clearHold();
        if (cancelled || !this.open) return true;
        // A finger that rested long enough to read the card did not mean to order anything.
        if (wasHeld) return true;
        if (this.dragged) {
            final float swipe = this.horizontal ? this.downX - x : y - this.downY;
            if (this.npcList.contains(this.downX, this.downY) && Math.abs(swipe) > this.unit * .04f)
                changeNpcPage(swipe > 0 ? 1 : -1);
            else if (this.grid.contains(this.downX, this.downY) && Math.abs(x - this.downX) > this.unit * 0.06f)
                changePage(x < this.downX ? 1 : -1);
            return true;
        }
        if (hit(x, y) != this.pressed) return true;
        switch (this.pressed) {
        case CLOSE: close(); break;
        case PREVIOUS: changePage(-1); break;
        case NEXT: changePage(1); break;
        case NPC_PREVIOUS: changeNpcPage(-1); break;
        case NPC_NEXT: changeNpcPage(1); break;
        case BACK:
            if (!this.menus.isEmpty()) this.menus.remove(this.menus.size() - 1);
            this.entries.clear(); this.page = 0; clearHold(); refresh(); break;
        case BUY: switchTab(false); break;
        case SELL: switchTab(true); break;
        case PAWN:
            if (this.npc == this.pressedNpc && this.buyer == this.pressedBuyer && this.seller == this.pressedSeller && selected() != null
                    && selected().item == this.pressedItem && selected().key.equals(this.pressedKey)) sellSelected();
            break;
        default:
            if ((this.pressed >= 100) && (this.pressedNpc != null) && this.nearby.contains(this.pressedNpc))
                selectNpc(this.pressedNpc);
            else if ((this.pressed >= 0) && (this.pressed < this.pageSize) && (this.npc == this.pressedNpc)) {
                final int index = this.page * this.pageSize + this.pressed;
                if ((index < this.entries.size()) && this.entries.get(index).key.equals(this.pressedKey)) {
                    this.selectedIndex = index;
                    // One tap on a product is the whole purchase: no separate button to press afterwards.
                    if (this.selling) {
                        if (this.seller == this.pressedSeller && this.entries.get(index).item == this.pressedItem) {
                            this.armedKey = this.entries.get(index).key;
                            this.armedItem = this.entries.get(index).item;
                        }
                    }
                    else if ((this.npc != null) && (this.buyer == this.pressedBuyer))
                        activate(this.pressedKey, this.pressedNpc, this.pressedOrder);
                }
            }
            break;
        }
        return true;
    }

    private void pointerMovedBeforeRelease(final float x, final float y) {
        this.dragged |= Math.hypot(x - this.downX, y - this.downY) > this.unit * 0.018f;
    }

    private void changePage(final int delta) {
        this.page = Math.max(0, Math.min(lastPage(this.entries.size(), this.pageSize), this.page + delta));
        this.selectedIndex = this.page * this.pageSize;
        clearHold();
    }

    private void changeNpcPage(final int delta) {
        this.npcPage = Math.max(0, Math.min(lastPage(this.nearby.size(), NPC_PAGE_SIZE), this.npcPage + delta));
        clearHold();
    }

    void render(final SpriteBatch batch) {
        if (!this.open) return;
        final float s = this.unit, pad = s * 0.012f, titleY = this.close.cy();
        panel(batch, this.panel, false, false);
        final float left = this.panel.x + pad;
        final float titleStart = left + s * (this.menus.isEmpty() ? .072f : .12f);
        if (this.menus.isEmpty()) this.hud.emblem(batch, "NPC".equals(kind(this.npc)) ? 2 : 1,
                left + .033f * s, titleY, s * .056f, this.alpha);
        else nav(batch, this.back, "返回", true);
        final float end = this.close.x - s * .36f;
        label(batch, compact(plain(this.npc.getName()), 12), (titleStart + end) / 2, titleY,
                s * .025f, end - titleStart, 1, .9f, .65f);
        label(batch, "金 " + this.ui.localPlayer.getGold() + "    木 " + this.ui.localPlayer.getLumber(),
                this.close.x - s * .18f, titleY, s * .021f, s * .34f, 1, .84f, .46f);
        this.hud.drawRectText(batch, this.close, "×", s * .034f, pad, .96f, .87f, .7f, this.alpha);
        this.hud.drawRect(batch, left, this.close.y, this.panel.w - 2 * pad, Math.max(1, s * .0015f),
                .82f, .67f, .36f, .75f * this.alpha);
        if (!this.horizontal) label(batch, "附近  ·  " + nearbyCount(), this.npcList.cx(),
                this.npcList.y + this.npcList.h - s * .025f, s * .017f, this.npcList.w - 2 * pad, .65f, .79f, .83f);
        for (int i = 0; i < NPC_PAGE_SIZE; i++) {
            final int index = this.npcPage * NPC_PAGE_SIZE + i;
            if (index >= this.nearby.size()) break;
            final CUnit c = this.nearby.get(index);
            final Rect r = this.npcRects[i];
            panel(batch, r, c == this.npc, true);
            final String type = kind(c);
            final float size = this.horizontal ? 0 : s * .051f;
            if (size > 0) this.hud.emblem(batch, "NPC".equals(type) ? 2 : 1, r.x + pad + size / 2, r.cy(), size, this.alpha);
            final boolean near = inRange(c);
            label(batch, compact(plain(c.getName()), this.horizontal ? 7 : 5), r.cx() + size / 2, r.y + r.h * .68f,
                    s * .0185f, r.w - size - pad * 1.5f, .92f, .98f, 1);
            label(batch, near ? type : "距离过远", r.cx() + size / 2, r.y + r.h * .292f, s * .015f,
                    r.w - size - pad * 1.5f, near ? .62f : 1, near ? .83f : .65f, near ? .84f : .56f);
        }
        if (this.nearby.size() > NPC_PAGE_SIZE) {
            nav(batch, this.npcPrevious, this.horizontal ? "‹" : "上页", this.npcPage > 0);
            nav(batch, this.npcNext, this.horizontal ? "›" : "下页", this.npcPage < lastPage(this.nearby.size(), NPC_PAGE_SIZE));
        }
        nav(batch, this.buyTab, "购买", !this.selling);
        nav(batch, this.sellTab, "出售", this.selling);
        label(batch, this.selling ? "点选物品 · 确认出售" : "点按购买 · 长按看介绍", (this.sellTab.x + this.sellTab.w + this.previous.x) * 0.5f,
                this.next.cy(), s * 0.018f, Math.max(1, this.previous.x - this.sellTab.x - this.sellTab.w - pad), 0.84f, 0.91f, 0.96f);
        if (this.entries.size() > this.pageSize) {
            nav(batch, this.previous, "‹", this.page > 0);
            nav(batch, this.next, (this.page + 1) + "/" + (lastPage(this.entries.size(), this.pageSize) + 1) + " ›",
                    this.page < lastPage(this.entries.size(), this.pageSize));
        }
        for (int i = 0; i < this.pageSize; i++) {
            final int index = this.page * this.pageSize + i;
            if (index >= this.entries.size()) break;
            final Entry e = this.entries.get(index);
            final Rect r = this.itemRects[i];
            final boolean soldOut = (e.stock == 0) && sells(ability(e));
            final boolean affordable = (this.ui.localPlayer.getGold() >= e.gold)
                    && (this.ui.localPlayer.getLumber() >= e.lumber);
            final boolean sellable = !this.selling || pawnError(e) == null;
            panel(batch, r, index == this.selectedIndex, false);
            final float iconSize = Math.min(r.h * .70f, r.w * .35f);
            final float iconX = r.x + pad * .72f, iconY = r.cy() - iconSize / 2;
            final float textX = iconX + iconSize + pad * .55f, textW = r.x + r.w - textX - pad * .55f;
            this.hud.drawRect(batch, iconX - 1, iconY - 1, iconSize + 2, iconSize + 2, .77f, .62f, .37f, .7f * this.alpha);
            this.hud.drawRect(batch, iconX, iconY, iconSize, iconSize, .04f, .09f, .13f, this.alpha);
            if (e.icon != null) {
                batch.setColor(1, 1, 1, (soldOut || !sellable ? .32f : 1) * this.alpha);
                batch.draw(e.icon, iconX, iconY, iconSize, iconSize);
                batch.setColor(1, 1, 1, 1);
            }
            else this.hud.emblem(batch, e.menu ? 1 : 2, iconX + iconSize / 2, r.cy(), iconSize * .88f, this.alpha);
            label(batch, compact(e.title, this.horizontal ? 7 : 5), textX + textW / 2, r.y + r.h * .685f,
                    s * (this.horizontal ? .020f : .0175f), textW, soldOut ? .64f : 1, soldOut ? .69f : .94f, soldOut ? .72f : .81f);
            final String cost = (e.gold > 0 ? e.gold + "金" : "") + (e.lumber > 0 ? " " + e.lumber + "木" : "");
            final String price = this.selling ? !sellable ? "不可出售" : cost.isEmpty() ? "0金" : cost
                    : e.menu ? "进入 ›" : soldOut ? "售罄" : !affordable ? (this.ui.localPlayer.getGold() < e.gold ? e.gold + " 缺金" : e.lumber + " 缺木")
                    : !cost.isEmpty() ? cost : e.order == 0 ? "查看" : "免费";
            final boolean lit = this.selling ? sellable : !soldOut && (e.menu || affordable);
            label(batch, price, textX + textW / 2, r.y + r.h * .315f, s * (this.horizontal ? .018f : .0155f),
                    textW, 1, lit ? .82f : .56f, lit ? .42f : .49f);
            if (e.stock > 1 && !e.menu) {
                this.hud.drawRect(batch, iconX, iconY, iconSize, iconSize * .37f, .01f, .05f, .07f, .85f * this.alpha);
                label(batch, "×" + e.stock, iconX + iconSize / 2, iconY + iconSize * .185f,
                        s * .013f, iconSize, .99f, .91f, .68f);
            }
        }
        // No action button and no description block: one tap orders, a resting finger explains.
        final Entry e = selected();
        if (this.selling) {
            final float textW = this.status.w - this.pawnButton.w - pad;
            label(batch, e == null ? "背包中没有物品" : e.title + " · " + actionLabel(e),
                    this.status.x + textW * 0.5f, this.status.y + this.status.h * 0.70f,
                    s * 0.0145f, textW, 0.65f, 0.76f, 0.83f);
            label(batch, this.seller == null ? "请选择携带物品的单位" : "出售：" + plain(this.seller.getName()) + " · 按整件出售",
                    this.status.x + textW * 0.5f, this.status.y + this.status.h * 0.26f,
                    s * 0.014f, textW, 0.65f, 0.76f, 0.83f);
            nav(batch, this.pawnButton, "确认出售", e != null && e.key.equals(this.armedKey) && pawnError(e) == null);
            return;
        }
        final CUnit recipient = COrderRpgShop.recipient(game(), this.npc, this.ui.localPlayer.getId(), ability(e), this.buyer);
        final CAbilityInventory inventory = recipient == null ? null : recipient.getInventoryData();
        String status = e == null ? "" : e.menu ? "进入下一级" : actionLabel(e);
        if ((e != null) && (e.stock >= 0) && sells(ability(e))) status += "  库存 " + e.stock;
        if ((e != null) && (e.gold > 0)) status += "  金 " + e.gold;
        if ((e != null) && (e.lumber > 0)) status += "  木 " + e.lumber;
        if ((e != null) && (e.food > 0)) status += "  人口 " + e.food;
        if ((e != null) && (e.mana > 0)) status += "  法力 " + e.mana;
        if (inventory != null) {
            int carried = 0;
            for (int i = 0; i < inventory.getItemCapacity(); i++) if (inventory.getItemInSlot(i) != null) carried++;
            status += "  背包 " + carried + "/" + inventory.getItemCapacity();
        }
        label(batch, status, this.status.cx(), this.status.y + this.status.h * 0.70f,
                s * 0.0145f, this.status.w, 0.65f, 0.76f, 0.83f);
        label(batch, recipient == null ? "等待购买单位靠近" : "接收：" + plain(recipient.getName()),
                this.status.cx(), this.status.y + this.status.h * 0.26f, s * 0.014f, this.status.w,
                0.65f, 0.76f, 0.83f);
    }

    static String compact(final String text, final int max) {
        final String line = text.replace((char)10, ' ').replace((char)13, ' ');
        return line.codePointCount(0, line.length()) <= max ? line : line.substring(0, line.offsetByCodePoints(0, max - 1)) + "…";
    }

    private void panel(final SpriteBatch batch, final Rect r, final boolean selected, final boolean teal) {
        if (r == this.panel) {
            this.hud.drawPanel(batch, r, .04f, .105f, .15f, .99f * this.alpha, .89f, .72f, .42f, this.alpha);
            return;
        }
        final boolean gold = selected && (r == this.buyTab || r == this.sellTab || r == this.pawnButton);
        this.hud.drawPanel(batch, r, gold ? .25f : .075f, selected ? (gold ? .21f : .29f) : .17f,
                selected ? (gold ? .13f : .30f) : .225f, .97f * this.alpha, gold ? .98f : .32f,
                selected ? (gold ? .77f : .95f) : .45f, gold ? .38f : selected ? .84f : .52f,
                (selected ? 1 : .55f) * this.alpha);
        if (teal && selected) this.hud.drawRect(batch, r.x + r.w * .07f, r.y, r.w * .86f,
                Math.max(1, this.unit * .0025f), gold ? 1 : .44f, gold ? .82f : .98f, gold ? .44f : .87f, this.alpha);
    }

    private void nav(final SpriteBatch batch, final Rect r, final String title, final boolean enabled) {
        panel(batch, r, enabled && (r == this.buyTab || r == this.sellTab || r == this.pawnButton), true);
        this.hud.drawRectText(batch, r, title, this.unit * 0.016f, this.unit * 0.003f,
                0.77f, 0.87f, 0.94f, (enabled ? 1f : 0.4f) * this.alpha);
    }

    private void label(final SpriteBatch batch, final String value, final float x, final float y,
            final float size, final float width, final float r, final float g, final float b) {
        this.hud.drawCenteredText(batch, value, x, y, size, Math.max(1f, width), r, g, b, this.alpha);
    }
}
