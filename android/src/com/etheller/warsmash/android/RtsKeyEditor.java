package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.View.OnTouchListener;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.etheller.warsmash.input.touch.RtsKeyBinding;
import com.etheller.warsmash.input.touch.RtsKeyCatalog;
import com.etheller.warsmash.input.touch.RtsKeySkin;

import java.util.List;

/**
 * The panel that edits one button: which modifiers it carries, how a resting finger behaves, which key it sends and how
 * big it is. It sits along the bottom of the screen during layout mode, so the key it changes stays visible above it.
 *
 * <p>
 * The controls share a single row so the key grid keeps the room that is left; the grid alone scrolls, which means the
 * size slider and the copy and delete buttons stay in reach whatever group is open.
 * </p>
 */
final class RtsKeyEditor extends LinearLayout {
	interface Host {
		/** The button changed and the layer should be redrawn and saved. */
		void onKeyChanged();

		void onDelete(RtsKeyBinding key);

		void onDuplicate(RtsKeyBinding key);

		/** The player put the panel away without leaving layout mode. */
		void onClose();

		/** The player wants one of the built-in pictures on this key. */
		void onPickIcon(RtsKeyBinding key);

		/** The player wants a picture of their own on this key. */
		void onPickImage(RtsKeyBinding key);

		/** The player wants the last change to the layer taken back. */
		void onUndo();

		/** The player wants the change that was taken back put in place again. */
		void onRedo();
	}

	private static final int CARD = 0xFF141C1F;
	private static final int ACCENT = 0xFF2FD8CB;
	private static final int TEXT = 0xFFE8F1F2;
	private static final int TEXT_DIM = 0xFF8FA3A8;
	private static final int PANEL_BORDER = 0x772FD8CB;

	private final Host host;
	private final float density;
	private RtsKeyBinding binding;

	private TextView preview;
	private TextView previewCaption;
	private LinearLayout modRow;
	private LinearLayout triggerRow;
	private LinearLayout holdStepper;
	private TextView holdValue;
	private LinearLayout tabRow;
	private GridLayout grid;
	private TextView sizeValue;
	private SeekBar sizeBar;
	private TextView actionValue;
	private TextView lockHint;
	private LinearLayout pageTabs;
	private LinearLayout behaviorPage;
	private LinearLayout lookPage;
	private LinearLayout iconPage;
	private TextView undoButton;
	private TextView redoButton;
	private String page = "behavior";
	private LinearLayout shapeRow;
	private LinearLayout radiusRow;
	private SeekBar radiusBar;
	private TextView radiusValue;
	private LinearLayout displayRow;
	private LinearLayout themeRow;
	private LinearLayout backgroundRow;
	private LinearLayout pressedRow;
	private TextView iconValue;

	private String group = RtsKeyCatalog.COMMON;
	/** How large the panel is drawn, set by a pinch so the keys can be placed on a small screen. */
	private float panelScale = 1f;
	private final ScaleGestureDetector pinches;
	private final GestureDetector taps;

	RtsKeyEditor(final Context context, final Host host) {
		super(context);
		this.host = host;
		this.density = context.getResources().getDisplayMetrics().density;
		this.pinches = new ScaleGestureDetector(context, new Pinch());
		this.taps = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
			@Override
			public boolean onDoubleTap(final MotionEvent event) {
				resetView();
				return true;
			}
		});
		setOrientation(VERTICAL);
		setBackground(rounded(CARD, PANEL_BORDER, 18, 1));
		setPadding(px(12), px(6), px(12), px(20));

		// Every row is as wide as the panel: a row added without params would measure to its children and run past the
		// right edge, which cut the close and delete buttons in half.
		addView(buildHeader(), rowParams());
		addView(buildPageTabs(), rowParams());

		// One page at a time, the way a desktop control editor groups a button's properties: what it does, how it
		// looks, and what picture it wears. Stacking every row made a panel taller than the phone.
		this.behaviorPage = new LinearLayout(context);
		this.behaviorPage.setOrientation(VERTICAL);
		this.behaviorPage.addView(buildControls(), rowParams());

		this.lockHint = new TextView(context);
		this.lockHint.setTextColor(TEXT_DIM);
		this.lockHint.setTextSize(10);
		this.lockHint.setPadding(0, px(2), 0, px(2));
		this.lockHint.setVisibility(GONE);
		this.behaviorPage.addView(this.lockHint, rowParams());

		this.behaviorPage.addView(buildTabs(), rowParams());

		// Two rows that scroll sideways: the whole keyboard stays one fixed height above the slider.
		final HorizontalScrollView gridScroll = new HorizontalScrollView(context);
		gridScroll.setVerticalScrollBarEnabled(false);
		gridScroll.setHorizontalScrollBarEnabled(false);
		gridScroll.setPadding(0, px(2), 0, 0);
		this.grid = new GridLayout(context);
		this.grid.setRowCount(2);
		this.grid.setOrientation(GridLayout.VERTICAL);
		gridScroll.addView(this.grid, new HorizontalScrollView.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		this.behaviorPage.addView(gridScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		addView(this.behaviorPage, rowParams());

		this.lookPage = buildLook();
		addView(this.lookPage, rowParams());

		this.iconPage = buildIconPage();
		addView(this.iconPage, rowParams());

		addView(buildFooter(), rowParams());

		showPage("behavior");
		setVisibility(GONE);
	}

	/** A row that fills the panel from side to side. */
	private static LinearLayout.LayoutParams rowParams() {
		return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
	}

	// ------------------------------------------------------------------ header

	private View buildHeader() {
		final LinearLayout row = new LinearLayout(getContext());
		row.setOrientation(HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);

		// A grip, because the panel covers the lower part of a phone screen: it has to be movable for a button that
		// sits under it to be reached at all.
		final TextView grip = new TextView(getContext());
		grip.setText("≡");
		grip.setTextColor(TEXT_DIM);
		grip.setTextSize(16);
		grip.setGravity(Gravity.CENTER);
		grip.setPadding(0, 0, px(8), 0);
		grip.setOnTouchListener(new DragListener());
		row.addView(grip, new LinearLayout.LayoutParams(px(24), px(40)));

		this.preview = new TextView(getContext());
		this.preview.setGravity(Gravity.CENTER);
		this.preview.setTextColor(0xFF06181A);
		this.preview.setTextSize(15);
		this.preview.setTypeface(Typeface.DEFAULT_BOLD);
		this.preview.setBackground(rounded(ACCENT, 0, 12, 0));
		final LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(px(40), px(40));
		previewParams.rightMargin = px(10);
		row.addView(this.preview, previewParams);

		final LinearLayout titles = new LinearLayout(getContext());
		titles.setOrientation(VERTICAL);
		final TextView title = new TextView(getContext());
		title.setText("编辑按键");
		title.setTextColor(TEXT);
		title.setTextSize(13);
		title.setTypeface(Typeface.DEFAULT_BOLD);
		titles.addView(title);
		this.previewCaption = new TextView(getContext());
		this.previewCaption.setTextColor(TEXT_DIM);
		this.previewCaption.setTextSize(10);
		titles.addView(this.previewCaption);
		row.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		this.actionValue = new TextView(getContext());
		this.actionValue.setTextColor(ACCENT);
		this.actionValue.setTextSize(11);
		this.actionValue.setGravity(Gravity.END);
		row.addView(this.actionValue);

		final TextView close = pill("收回", false);
		final LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		closeParams.leftMargin = px(10);
		close.setOnClickListener(v -> this.host.onClose());

		// Undo and redo stand before the close button: a key is easy to move by accident while the panel is open.
		this.undoButton = pill("↶", false);
		this.undoButton.setTag("history:undo");
		this.undoButton.setPadding(px(10), px(4), px(10), px(4));
		this.undoButton.setOnClickListener(v -> this.host.onUndo());
		this.redoButton = pill("↷", false);
		this.redoButton.setTag("history:redo");
		this.redoButton.setPadding(px(10), px(4), px(10), px(4));
		this.redoButton.setOnClickListener(v -> this.host.onRedo());
		final LinearLayout.LayoutParams undoParams = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		undoParams.rightMargin = px(2);
		row.addView(this.undoButton, undoParams);
		final LinearLayout.LayoutParams redoParams = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		redoParams.rightMargin = px(6);
		row.addView(this.redoButton, redoParams);

		row.addView(close, closeParams);
		setHistoryState(false, false);
		return row;
	}

	/**
	 * The strip that swaps the panel between what the key does, how it looks and what picture it wears. A desktop control
	 * editor keeps those apart for the same reason: three short pages beat one page that hangs past the bottom edge.
	 */
	private HorizontalScrollView buildPageTabs() {
		final HorizontalScrollView scroll = new HorizontalScrollView(getContext());
		scroll.setHorizontalScrollBarEnabled(false);
		this.pageTabs = new LinearLayout(getContext());
		this.pageTabs.setOrientation(HORIZONTAL);
		this.pageTabs.setPadding(0, px(2), 0, px(2));
		final String[] ids = { "behavior", "look", "icon" };
		final String[] names = { "行为", "外观", "图标" };
		for (int i = 0; i < ids.length; i++) {
			final String id = ids[i];
			final TextView tab = pill(names[i], false);
			tab.setTag("page:" + id);
			tab.setPadding(px(14), px(5), px(14), px(5));
			tab.setOnClickListener(v -> showPage(id));
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			params.rightMargin = px(4);
			this.pageTabs.addView(tab, params);
		}
		scroll.addView(this.pageTabs, new HorizontalScrollView.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		return scroll;
	}

	private void showPage(final String id) {
		this.page = id;
		if (this.behaviorPage != null) {
			this.behaviorPage.setVisibility("behavior".equals(id) ? VISIBLE : GONE);
		}
		if (this.lookPage != null) {
			this.lookPage.setVisibility("look".equals(id) ? VISIBLE : GONE);
		}
		if (this.iconPage != null) {
			this.iconPage.setVisibility("icon".equals(id) ? VISIBLE : GONE);
		}
		if (this.pageTabs != null) {
			for (int i = 0; i < this.pageTabs.getChildCount(); i++) {
				final View child = this.pageTabs.getChildAt(i);
				final Object tag = child.getTag();
				if (tag instanceof String) {
					stylePill((TextView) child, ((String) tag).equals("page:" + id));
				}
			}
		}
		// The panel is measured to its content, so the swap has to be followed by a fresh measure.
		this.requestLayout();
	}

	/** Undo and redo read as available only when there is something to step back to. */
	void setHistoryState(final boolean undo, final boolean redo) {
		if (this.undoButton != null) {
			this.undoButton.setAlpha(undo ? 1f : 0.35f);
			this.undoButton.setEnabled(undo);
		}
		if (this.redoButton != null) {
			this.redoButton.setAlpha(redo ? 1f : 0.35f);
			this.redoButton.setEnabled(redo);
		}
	}

	// ---------------------------------------------------------------- controls

	/** One row for the modifiers and the trigger, so the grid below keeps the vertical room. */
	private View buildControls() {
		final LinearLayout row = new LinearLayout(getContext());
		row.setOrientation(HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, px(6), 0, px(4));

		this.modRow = new LinearLayout(getContext());
		this.modRow.setOrientation(HORIZONTAL);
		this.modRow.setGravity(Gravity.CENTER_VERTICAL);
		final String[] mods = { RtsKeyBinding.SHIFT, RtsKeyBinding.CTRL, RtsKeyBinding.ALT };
		final String[] names = { "Shift", "Ctrl", "Alt" };
		for (int i = 0; i < mods.length; i++) {
			final String mod = mods[i];
			final TextView chip = pill(names[i], false);
			chip.setTag("mod:" + mod);
			chip.setOnClickListener(v -> toggleMod(mod));
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (i > 0) {
				params.leftMargin = px(4);
			}
			this.modRow.addView(chip, params);
		}
		row.addView(this.modRow);

		// A one pixel spacer: a plain wrap_content view would measure itself to the whole remaining height.
		row.addView(new View(getContext()),
				new LinearLayout.LayoutParams(0, px(1), 1f));

		this.triggerRow = new LinearLayout(getContext());
		this.triggerRow.setOrientation(HORIZONTAL);
		this.triggerRow.setGravity(Gravity.CENTER_VERTICAL);
		final RtsKeyBinding.Trigger[] triggers = { RtsKeyBinding.Trigger.TAP, RtsKeyBinding.Trigger.LATCH,
				RtsKeyBinding.Trigger.LONG_PRESS };
		final String[] triggerNames = { "点按", "长按", "延时" };
		for (int i = 0; i < triggers.length; i++) {
			final RtsKeyBinding.Trigger trigger = triggers[i];
			final TextView chip = pill(triggerNames[i], false);
			chip.setTag("trigger:" + trigger.id);
			chip.setOnClickListener(v -> {
				if (this.binding == null) {
					return;
				}
				// A click or the left/right switch happens at once, so only 点按 means anything for it.
				if ((trigger != RtsKeyBinding.Trigger.TAP) && RtsKeyBinding.isInstant(this.binding.action)) {
					return;
				}
				this.binding.setTrigger(trigger);
				refresh();
				this.host.onKeyChanged();
			});
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			if (i > 0) {
				params.leftMargin = px(4);
			}
			this.triggerRow.addView(chip, params);
		}
		row.addView(this.triggerRow);

		// The hold time rides in the same row and only shows for a long press: a row of its own pushed the size, copy
		// and delete controls below the bottom of the panel, where they could not be pressed.
		this.holdStepper = new LinearLayout(getContext());
		this.holdStepper.setOrientation(HORIZONTAL);
		this.holdStepper.setGravity(Gravity.CENTER_VERTICAL);
		final LinearLayout.LayoutParams stepperParams = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		stepperParams.leftMargin = px(8);
		row.addView(this.holdStepper, stepperParams);

		final TextView less = pill("−", false);
		less.setTag("hold:-");
		less.setOnClickListener(v -> nudgeHold(-RtsKeyBinding.HOLD_STEP_MS));
		this.holdStepper.addView(less);

		this.holdValue = pill("400", true);
		this.holdValue.setTag("hold:value");
		this.holdValue.setTextColor(ACCENT);
		this.holdStepper.addView(this.holdValue);

		final TextView more = pill("+", false);
		more.setTag("hold:+");
		more.setOnClickListener(v -> nudgeHold(RtsKeyBinding.HOLD_STEP_MS));
		this.holdStepper.addView(more);
		return row;
	}

	private void nudgeHold(final int delta) {
		if (this.binding == null) {
			return;
		}
		this.binding.holdMs = RtsKeyBinding.clampHoldMs(this.binding.holdMs + delta);
		refresh();
		this.host.onKeyChanged();
	}

	private void toggleMod(final String mod) {
		if (this.binding == null) {
			return;
		}
		if (this.binding.mods.contains(mod)) {
			this.binding.mods.remove(mod);
		}
		else {
			this.binding.mods.add(mod);
		}
		refresh();
		this.host.onKeyChanged();
	}

	private HorizontalScrollView buildTabs() {
		final HorizontalScrollView scroll = new HorizontalScrollView(getContext());
		scroll.setHorizontalScrollBarEnabled(false);
		this.tabRow = new LinearLayout(getContext());
		this.tabRow.setOrientation(HORIZONTAL);
		scroll.addView(this.tabRow, new HorizontalScrollView.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		for (final String id : RtsKeyCatalog.groups()) {
			final TextView tab = pill(RtsKeyCatalog.groupLabel(id), false);
			tab.setTag("tab:" + id);
			tab.setOnClickListener(v -> {
				this.group = id;
				refresh();
			});
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
			params.rightMargin = px(4);
			this.tabRow.addView(tab, params);
		}
		return scroll;
	}

	/** Size, copy and delete share the last row, so they never scroll away. */
	private View buildFooter() {
		final LinearLayout row = new LinearLayout(getContext());
		row.setOrientation(HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(0, px(4), 0, 0);

		final TextView label = new TextView(getContext());
		label.setText("大小");
		label.setTextColor(TEXT_DIM);
		label.setTextSize(10);
		row.addView(label);

		final SeekBar bar = new SeekBar(getContext());
		bar.setMax(60);
		this.sizeBar = bar;
		bar.setOnSeekBarChangeListener(new SimpleSeek() {
			@Override
			public void onProgressChanged(final SeekBar seekBar, final int progress, final boolean fromUser) {
				if ((RtsKeyEditor.this.binding == null) || !fromUser) {
					return;
				}
				RtsKeyEditor.this.binding.sizeDp = 36 + progress;
				RtsKeyEditor.this.sizeValue.setText(Math.round(RtsKeyEditor.this.binding.sizeDp) + "dp");
				RtsKeyEditor.this.host.onKeyChanged();
			}
		});
		row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

		this.sizeValue = new TextView(getContext());
		this.sizeValue.setTextColor(TEXT);
		this.sizeValue.setTextSize(10);
		this.sizeValue.setMinWidth(px(48));
		this.sizeValue.setGravity(Gravity.END);
		row.addView(this.sizeValue);

		final TextView duplicate = pill("复制", false);
		final LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(px(66), px(36));
		copyParams.leftMargin = px(8);
		duplicate.setOnClickListener(v -> {
			if (this.binding != null) {
				this.host.onDuplicate(this.binding);
			}
		});
		row.addView(duplicate, copyParams);

		final TextView delete = pill("删除", false);
		delete.setTextColor(0xFFFF9E5E);
		final LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(px(66), px(36));
		deleteParams.leftMargin = px(4);
		delete.setOnClickListener(v -> {
			if (this.binding != null) {
				this.host.onDelete(this.binding);
			}
		});
		row.addView(delete, deleteParams);
		return row;
	}

	// ------------------------------------------------------------------- bind

	/** Shows the panel for a button; the controls then follow its values. */
	void bind(final RtsKeyBinding binding) {
		setTranslationY(0);
		setPanelScale(this.panelScale);
		this.binding = binding;
		this.group = groupFor(binding.action);
		refresh();
		setVisibility(VISIBLE);
	}

	/** Opens the group the current key belongs to, so the key that is being changed is already on screen. */
	private static String groupFor(final String action) {
		if (action == null) {
			return RtsKeyCatalog.COMMON;
		}
		if (action.startsWith(RtsKeyBinding.GROUP_PREFIX)) {
			return RtsKeyCatalog.GROUP;
		}
		if (action.startsWith(RtsKeyBinding.KEY_PREFIX)) {
			final String name = action.substring(RtsKeyBinding.KEY_PREFIX.length());
			for (final String group : RtsKeyCatalog.groups()) {
				for (final RtsKeyCatalog.Entry entry : RtsKeyCatalog.of(group)) {
					if (entry.action.equals(action)) {
						return group;
					}
				}
			}
			if (RtsKeyCatalog.codeFor(name) != 0) {
				return RtsKeyCatalog.LETTER;
			}
		}
		if (RtsKeyBinding.MOUSE_LEFT.equals(action) || RtsKeyBinding.MOUSE_RIGHT.equals(action)
				|| RtsKeyBinding.MOUSE_MIDDLE.equals(action) || RtsKeyBinding.TOGGLE_LR.equals(action)) {
			return RtsKeyCatalog.MOUSE;
		}
		return RtsKeyCatalog.COMMON;
	}

	void unbind() {
		this.binding = null;
		setVisibility(GONE);
	}

	boolean bound() {
		return this.binding != null;
	}

	RtsKeyBinding boundKey() {
		return this.binding;
	}

	private void refresh() {
		if (this.binding == null) {
			return;
		}
		this.preview.setText(this.binding.displayLabel(false));
		final StringBuilder caption = new StringBuilder(RtsKeyCatalog.describe(this.binding.action));
		caption.append(" · ").append(triggerName(this.binding.trigger));
		this.previewCaption.setText(caption.toString());
		this.actionValue.setText(modifierText() + RtsKeyCatalog.describe(this.binding.action));

		for (int i = 0; i < this.modRow.getChildCount(); i++) {
			final View child = this.modRow.getChildAt(i);
			final Object tag = child.getTag();
			if ((tag instanceof String) && ((String) tag).startsWith("mod:")) {
				stylePill((TextView) child, this.binding.mods.contains(((String) tag).substring(4)));
			}
		}

		final boolean instant = RtsKeyBinding.isInstant(this.binding.action);
		for (int i = 0; i < this.triggerRow.getChildCount(); i++) {
			final TextView chip = (TextView) this.triggerRow.getChildAt(i);
			final Object tag = chip.getTag();
			if (tag instanceof String) {
				final boolean on = ((String) tag).endsWith(this.binding.trigger.id);
				stylePill(chip, on);
				// A click or the left/right switch happens at once, so it has nothing to keep held.
				final boolean usable = !instant || ((String) tag).endsWith(RtsKeyBinding.Trigger.TAP.id);
				chip.setEnabled(usable);
				chip.setAlpha(usable ? 1f : 0.35f);
			}
		}
		final boolean longPress = this.binding.trigger == RtsKeyBinding.Trigger.LONG_PRESS;
		this.holdStepper.setVisibility(longPress ? VISIBLE : GONE);
		this.holdValue.setText(this.binding.holdMs + "ms");
		final boolean locks = this.binding.trigger == RtsKeyBinding.Trigger.LATCH && !instant;
		this.lockHint.setVisibility(locks ? VISIBLE : GONE);
		this.lockHint.setText("长按：点一下锁定（常亮），再点一下取消");

		for (int i = 0; i < this.tabRow.getChildCount(); i++) {
			final TextView tab = (TextView) this.tabRow.getChildAt(i);
			final Object tag = tab.getTag();
			stylePill(tab, (tag instanceof String) && ((String) tag).equals("tab:" + this.group));
		}
		fillGrid();

		this.sizeBar.setProgress(Math.round(this.binding.sizeDp) - 36);
		this.sizeValue.setText(Math.round(this.binding.sizeDp) + "dp");
		refreshAppearance();
	}

	private String modifierText() {
		if (this.binding.mods.isEmpty()) {
			return "";
		}
		final StringBuilder text = new StringBuilder();
		for (final String mod : this.binding.mods) {
			if (RtsKeyBinding.SHIFT.equals(mod)) {
				text.append("Shift+");
			}
			else if (RtsKeyBinding.CTRL.equals(mod)) {
				text.append("Ctrl+");
			}
			else if (RtsKeyBinding.ALT.equals(mod)) {
				text.append("Alt+");
			}
		}
		return text.toString();
	}

	private void fillGrid() {
		this.grid.removeAllViews();
		final List<RtsKeyCatalog.Entry> entries = RtsKeyCatalog.of(this.group);
		for (int i = 0; i < entries.size(); i++) {
			final RtsKeyCatalog.Entry entry = entries.get(i);
			final TextView cell = new TextView(getContext());
			cell.setText(entry.label);
			cell.setGravity(Gravity.CENTER);
			cell.setTextSize(11);
			cell.setPadding(px(2), px(6), px(2), px(6));
			final boolean chosen = entry.action.equals(this.binding.action);
			cell.setTextColor(chosen ? 0xFF06181A : TEXT);
			cell.setBackground(rounded(chosen ? ACCENT : 0xFF1E282C, chosen ? 0 : 0x33FFFFFF, 8, 1));
			final GridLayout.LayoutParams params = new GridLayout.LayoutParams();
			params.width = px(54);
			params.height = px(34);
			params.setMargins(px(2), px(2), px(2), px(2));
			cell.setLayoutParams(params);
			cell.setOnClickListener(v -> chooseEntry(entry));
			this.grid.addView(cell);
		}
	}

	private void chooseEntry(final RtsKeyCatalog.Entry entry) {
		if (this.binding == null) {
			return;
		}
		this.binding.action = entry.action;
		this.binding.label = entry.label;
		refresh();
		this.host.onKeyChanged();
	}

	// --------------------------------------------------------------- appearance

	/** The colours a key can be given in one tap; the panel is small, so a palette beats a colour wheel. */
	private static final int[] PALETTE = { 0xC8121A1D, 0xE61B2529, 0xFF223034, 0xFF0E5A52, 0xFF2FD8CB, 0xFF7FE9DF,
			0xD2201710, 0xFFFFB74D, 0xD21B1426, 0xFFB98CFF, 0xFF121F18, 0xFF73D68C, 0xFF3A1A1A, 0xFFE24B4A,
			(int) 0xFFFFFFFFL, 0x00000000 };

	private LinearLayout buildLook() {
		final LinearLayout column = new LinearLayout(getContext());
		column.setOrientation(VERTICAL);
		column.setPadding(0, px(4), 0, px(2));

		this.shapeRow = new LinearLayout(getContext());
		this.shapeRow.setOrientation(HORIZONTAL);
		this.shapeRow.setGravity(Gravity.CENTER_VERTICAL);
		this.shapeRow.addView(tag("形状"));
		final com.etheller.warsmash.input.touch.RtsKeySkin.Shape[] shapes = {
				com.etheller.warsmash.input.touch.RtsKeySkin.Shape.CIRCLE,
				com.etheller.warsmash.input.touch.RtsKeySkin.Shape.ROUNDED,
				com.etheller.warsmash.input.touch.RtsKeySkin.Shape.CAPSULE,
				com.etheller.warsmash.input.touch.RtsKeySkin.Shape.SQUARE };
		final String[] shapeNames = { "圆", "圆角", "胶囊", "方" };
		for (int i = 0; i < shapes.length; i++) {
			final com.etheller.warsmash.input.touch.RtsKeySkin.Shape shape = shapes[i];
			final TextView chip = pill(shapeNames[i], false);
			chip.setTag("shape:" + shape.id);
			chip.setOnClickListener(v -> {
				if (this.binding == null) {
					return;
				}
				this.binding.skin.shape = shape;
				refresh();
				this.host.onKeyChanged();
			});
			this.shapeRow.addView(chip, gap(i));
		}
		column.addView(this.shapeRow, rowParams());

		this.radiusRow = new LinearLayout(getContext());
		this.radiusRow.setOrientation(HORIZONTAL);
		this.radiusRow.setGravity(Gravity.CENTER_VERTICAL);
		this.radiusRow.addView(tag("圆角"));
		this.radiusBar = new SeekBar(getContext());
		this.radiusBar.setMax(50);
		this.radiusBar.setOnSeekBarChangeListener(new SimpleSeek() {
			@Override
			public void onProgressChanged(final SeekBar seekBar, final int progress, final boolean fromUser) {
				if (fromUser && (RtsKeyEditor.this.binding != null)) {
					RtsKeyEditor.this.binding.skin.radiusPercent = progress;
					RtsKeyEditor.this.binding.skin.shape = com.etheller.warsmash.input.touch.RtsKeySkin.Shape.ROUNDED;
					RtsKeyEditor.this.radiusValue.setText(progress + "%");
					RtsKeyEditor.this.host.onKeyChanged();
				}
			}
		});
		this.radiusRow.addView(this.radiusBar, new LinearLayout.LayoutParams(0, px(30), 1f));
		this.radiusValue = tag("32%");
		this.radiusValue.setTextColor(ACCENT);
		this.radiusRow.addView(this.radiusValue);
		column.addView(this.radiusRow, rowParams());

		this.themeRow = new LinearLayout(getContext());
		this.themeRow.setOrientation(HORIZONTAL);
		this.themeRow.setGravity(Gravity.CENTER_VERTICAL);
		this.themeRow.addView(tag("主题"));
		for (int i = 0; i < com.etheller.warsmash.input.touch.RtsKeySkin.THEMES.length; i++) {
			final com.etheller.warsmash.input.touch.RtsKeySkin.Theme theme =
					com.etheller.warsmash.input.touch.RtsKeySkin.THEMES[i];
			final TextView chip = pill(theme.label, false);
			chip.setTag("theme:" + theme.id);
			chip.setOnClickListener(v -> {
				if (this.binding == null) {
					return;
				}
				this.binding.skin.applyTheme(theme.id);
				refresh();
				this.host.onKeyChanged();
			});
			this.themeRow.addView(chip, gap(i));
		}
		column.addView(this.themeRow, rowParams());

		this.backgroundRow = paletteRow("底色", color -> {
			if (this.binding == null) {
				return;
			}
			this.binding.skin.setBackground(color);
			this.binding.skin.setText(contrastOf(color));
			this.binding.skin.setPressed(brighten(color, 0.55f));
			this.binding.skin.setPressedText(contrastOf(brighten(color, 0.55f)));
			refresh();
			this.host.onKeyChanged();
		});
		column.addView(this.backgroundRow, rowParams());

		this.pressedRow = paletteRow("按下", color -> {
			if (this.binding == null) {
				return;
			}
			this.binding.skin.setPressed(color);
			this.binding.skin.setPressedText(contrastOf(color));
			refresh();
			this.host.onKeyChanged();
		});
		column.addView(this.pressedRow, rowParams());
		return column;
	}

	/**
	 * What the key wears: whether it shows text, a picture or both, and where the picture comes from. The library itself
	 * opens over the panel, so importing a picture and picking one are the same visit.
	 */
	private LinearLayout buildIconPage() {
		final LinearLayout column = new LinearLayout(getContext());
		column.setOrientation(VERTICAL);
		column.setPadding(0, px(4), 0, px(2));

		this.displayRow = new LinearLayout(getContext());
		this.displayRow.setOrientation(HORIZONTAL);
		this.displayRow.setGravity(Gravity.CENTER_VERTICAL);
		this.displayRow.addView(tag("显示"));
		final RtsKeyBinding.TextMode[] modes = { RtsKeyBinding.TextMode.TEXT, RtsKeyBinding.TextMode.ICON,
				RtsKeyBinding.TextMode.BOTH };
		final String[] modeNames = { "文字", "图标", "两者" };
		for (int i = 0; i < modes.length; i++) {
			final RtsKeyBinding.TextMode mode = modes[i];
			final TextView chip = pill(modeNames[i], false);
			chip.setTag("display:" + mode.id);
			chip.setOnClickListener(v -> {
				if (this.binding == null) {
					return;
				}
				this.binding.textMode = mode;
				refresh();
				this.host.onKeyChanged();
			});
			this.displayRow.addView(chip, gap(i));
		}
		this.displayRow.addView(new View(getContext()), new LinearLayout.LayoutParams(px(4), px(1), 1f));

		this.iconValue = pill("图标库 ›", true);
		this.iconValue.setTag("icon:pick");
		this.iconValue.setPadding(px(12), px(5), px(12), px(5));
		this.iconValue.setOnClickListener(v -> {
			if ((this.binding != null) && (this.host != null)) {
				this.host.onPickIcon(this.binding);
			}
		});
		this.displayRow.addView(this.iconValue);
		column.addView(this.displayRow, rowParams());

		final LinearLayout second = new LinearLayout(getContext());
		second.setOrientation(HORIZONTAL);
		second.setGravity(Gravity.CENTER_VERTICAL);
		second.setPadding(0, px(6), 0, 0);
		final TextView auto = pill("自动图标", false);
		auto.setTag("icon:auto");
		auto.setOnClickListener(v -> {
			if (this.binding == null) {
				return;
			}
			this.binding.icon = "";
			this.binding.textMode = RtsKeyBinding.TextMode.ICON;
			refresh();
			this.host.onKeyChanged();
		});
		second.addView(auto);
		final TextView album = pill("从相册选", false);
		album.setTag("icon:image");
		album.setOnClickListener(v -> {
			if ((this.binding != null) && (this.host != null)) {
				this.host.onPickImage(this.binding);
			}
		});
		second.addView(album, gap(0));
		column.addView(second, rowParams());

		final TextView hint = new TextView(getContext());
		hint.setText("图标库里是内置图标和你导入的图片：点一张就换上，长按你自己的图片可以删除。");
		hint.setTextColor(TEXT_DIM);
		hint.setTextSize(10);
		hint.setPadding(0, px(6), 0, 0);
		column.addView(hint, rowParams());
		return column;
	}

	private LinearLayout paletteRow(final String label, final IntSink sink) {
		final LinearLayout row = new LinearLayout(getContext());
		row.setOrientation(HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.addView(tag(label));
		final HorizontalScrollView scroll = new HorizontalScrollView(getContext());
		scroll.setHorizontalScrollBarEnabled(false);
		final LinearLayout palette = new LinearLayout(getContext());
		palette.setOrientation(HORIZONTAL);
		palette.setTag("palette:" + label);
		for (int i = 0; i < PALETTE.length; i++) {
			final int color = PALETTE[i];
			final View swatch = new View(getContext());
			final GradientDrawable drawable = new GradientDrawable();
			drawable.setColor(color);
			drawable.setCornerRadius(px(5));
			drawable.setStroke(px(1), 0x66FFFFFF);
			swatch.setBackground(drawable);
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(px(26), px(20));
			params.rightMargin = px(3);
			swatch.setOnClickListener(v -> sink.accept(color));
			palette.addView(swatch, params);
		}
		scroll.addView(palette, new HorizontalScrollView.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		row.addView(scroll, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
		return row;
	}

	private interface IntSink {
		void accept(int value);
	}

	private TextView tag(final String text) {
		final TextView view = new TextView(getContext());
		view.setText(text);
		view.setTextColor(TEXT_DIM);
		view.setTextSize(10);
		view.setPadding(0, 0, px(6), 0);
		view.setMinWidth(px(30));
		return view;
	}

	private LinearLayout.LayoutParams gap(final int index) {
		final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		if (index > 0) {
			params.leftMargin = px(4);
		}
		return params;
	}

	/** Black or white, whichever reads on the colour: a palette change never leaves the label invisible. */
	static int contrastOf(final int color) {
		final float luminance = (0.299f * ((color >> 16) & 0xFF)) + (0.587f * ((color >> 8) & 0xFF))
				+ (0.114f * (color & 0xFF));
		return (luminance > 150f) ? 0xFF06181A : 0xFFF2F7F7;
	}

	private static int brighten(final int color, final float amount) {
		final int a = (color >>> 24) & 0xFF;
		final int r = Math.min(255, (int) (((color >> 16) & 0xFF) + ((255 - ((color >> 16) & 0xFF)) * amount)));
		final int g = Math.min(255, (int) (((color >> 8) & 0xFF) + ((255 - ((color >> 8) & 0xFF)) * amount)));
		final int b = Math.min(255, (int) ((color & 0xFF) + ((255 - (color & 0xFF)) * amount)));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private void refreshAppearance() {
		if (this.binding == null) {
			return;
		}
		final com.etheller.warsmash.input.touch.RtsKeySkin skin = this.binding.skin;
		if (this.displayRow != null) {
			for (int i = 0; i < this.displayRow.getChildCount(); i++) {
				final View child = this.displayRow.getChildAt(i);
				final Object tag = child.getTag();
				if ((tag instanceof String) && ((String) tag).startsWith("display:")) {
					stylePill((TextView) child, ((String) tag).endsWith(":" + this.binding.textMode.id));
				}
			}
		}
		for (int i = 0; i < this.shapeRow.getChildCount(); i++) {
			final View child = this.shapeRow.getChildAt(i);
			final Object tag = child.getTag();
			if ((tag instanceof String) && ((String) tag).startsWith("shape:")) {
				stylePill((TextView) child, ((String) tag).endsWith(":" + skin.shape.id));
			}
		}
		for (int i = 0; i < this.themeRow.getChildCount(); i++) {
			final View child = this.themeRow.getChildAt(i);
			final Object tag = child.getTag();
			if ((tag instanceof String) && ((String) tag).startsWith("theme:")) {
				stylePill((TextView) child, ((String) tag).endsWith(":" + skin.theme));
			}
		}
		this.radiusRow.setVisibility(skin.shape == com.etheller.warsmash.input.touch.RtsKeySkin.Shape.ROUNDED
				? VISIBLE
				: GONE);
		this.radiusBar.setProgress(skin.radiusPercent);
		this.radiusValue.setText(skin.radiusPercent + "%");
		// The button opens the library, where both the built-in set and the player's own pictures live; the key itself
		// already shows what is on it, so naming the picture here only ate the room the other chips need.
		if (this.iconValue != null) {
			this.iconValue.setText("图标库 ›");
		}
		for (int i = 0; i < this.lookPage.getChildCount(); i++) {
			final View row = this.lookPage.getChildAt(i);
			if (!(row instanceof LinearLayout)) {
				continue;
			}
			for (int j = 0; j < ((LinearLayout) row).getChildCount(); j++) {
				final View scroller = ((LinearLayout) row).getChildAt(j);
				if (scroller instanceof HorizontalScrollView) {
					final View content = ((HorizontalScrollView) scroller).getChildAt(0);
					if (content != null) {
						styleSwatches(content, skin);
					}
				}
			}
		}
	}

	private void styleSwatches(final View palette, final com.etheller.warsmash.input.touch.RtsKeySkin skin) {
		final Object tag = palette.getTag();
		final boolean pressed = (tag instanceof String) && ((String) tag).contains("按下");
		if (!(palette instanceof LinearLayout)) {
			return;
		}
		final LinearLayout row = (LinearLayout) palette;
		for (int i = 0; i < row.getChildCount(); i++) {
			final View swatch = row.getChildAt(i);
			final GradientDrawable drawable = new GradientDrawable();
			final int color = PALETTE[i];
			drawable.setColor(color);
			drawable.setCornerRadius(px(5));
			final boolean chosen = (color == (pressed ? skin.pressed : skin.background));
			drawable.setStroke(px(chosen ? 2 : 1), chosen ? ACCENT : 0x66FFFFFF);
			swatch.setBackground(drawable);
		}
	}

	private static String iconName(final String id) {
		for (final RtsIcons.Icon icon : RtsIcons.ALL) {
			if (icon.id.equals(id)) {
				return icon.label;
			}
		}
		return "图标";
	}

	// ------------------------------------------------------------------ chrome

	private static String triggerName(final RtsKeyBinding.Trigger trigger) {
		switch (trigger) {
		case LATCH:
			return "长按";
		case LONG_PRESS:
			return "延时";
		default:
			return "点按";
		}
	}

	private TextView pill(final String text, final boolean accent) {
		final TextView view = new TextView(getContext());
		view.setText(text);
		view.setTextSize(11);
		view.setGravity(Gravity.CENTER);
		view.setSingleLine(true);
		view.setPadding(px(9), px(5), px(9), px(5));
		view.setMinWidth(px(46));
		stylePill(view, false);
		if (accent) {
			view.setTextColor(TEXT);
		}
		return view;
	}

	private void stylePill(final TextView view, final boolean on) {
		if (on) {
			view.setTextColor(0xFF06181A);
			view.setBackground(rounded(ACCENT, 0, 8, 0));
			view.setTypeface(Typeface.DEFAULT_BOLD);
		}
		else {
			view.setTextColor(TEXT);
			view.setBackground(rounded(0xFF1B2529, 0x55FFFFFF, 8, 1));
			view.setTypeface(Typeface.DEFAULT);
		}
	}

	private GradientDrawable rounded(final int fill, final int stroke, final int radiusDp, final int strokeDp) {
		final GradientDrawable drawable = new GradientDrawable();
		drawable.setColor(fill);
		drawable.setCornerRadius(px(radiusDp));
		if (stroke != 0) {
			drawable.setStroke(Math.max(1, px(Math.max(1, strokeDp))), stroke);
		}
		return drawable;
	}

	private int px(final float dp) {
		return Math.round(dp * this.density);
	}

	/** Lets the panel be pushed up or down by its grip, so a button under it can still be reached. */
	private final class DragListener implements OnTouchListener {
		private float startRaw;
		private float startShift;

		@Override
		public boolean onTouch(final View view, final MotionEvent event) {
			RtsKeyEditor.this.taps.onTouchEvent(event);
			switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				this.startRaw = event.getRawY();
				this.startShift = getTranslationY();
				return true;
			case MotionEvent.ACTION_MOVE:
				shiftTo(this.startShift + (event.getRawY() - this.startRaw));
				return true;
			default:
				return true;
			}
		}
	}

	/**
	 * A pinch on the panel itself makes it larger or smaller. The touch is taken here rather than from the buttons, so
	 * a gesture that starts on a button still scales instead of pressing it.
	 */
	@Override
	public boolean dispatchTouchEvent(final MotionEvent event) {
		this.pinches.onTouchEvent(event);
		if ((event.getPointerCount() > 1) || this.pinches.isInProgress()) {
			if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) {
				// Tell whatever was pressed that the gesture is no longer a tap.
				final MotionEvent cancel = MotionEvent.obtain(event);
				cancel.setAction(MotionEvent.ACTION_CANCEL);
				super.dispatchTouchEvent(cancel);
				cancel.recycle();
			}
			return true;
		}
		return super.dispatchTouchEvent(event);
	}

	private final class Pinch extends ScaleGestureDetector.SimpleOnScaleGestureListener {
		@Override
		public boolean onScale(final ScaleGestureDetector detector) {
			setPanelScale(RtsKeyEditor.this.panelScale * detector.getScaleFactor());
			return true;
		}
	}

	/** Sets how large the panel is drawn, within what the screen can hold. */
	void setPanelScale(final float wanted) {
		final View parent = (View) getParent();
		float largest = 1.6f;
		float smallest = 0.7f;
		if ((parent != null) && (getWidth() > 0) && (getHeight() > 0)) {
			largest = Math.min(largest, Math.min(parent.getWidth() / (float) getWidth(),
					parent.getHeight() / (float) getHeight()));
			smallest = Math.min(smallest, largest);
		}
		this.panelScale = Math.max(smallest, Math.min(largest, wanted));
		// Growing from the bottom edge keeps the panel against the edge the keys are placed above.
		setPivotX(getWidth() / 2f);
		setPivotY(getHeight());
		setScaleX(this.panelScale);
		setScaleY(this.panelScale);
		shiftTo(getTranslationY());
	}

	/** Puts the panel back where it started, at its own size. */
	void resetView() {
		setTranslationY(0);
		setPanelScale(1f);
	}

	/** Moves the panel by the given amount, keeping it inside its parent. */
	private void shiftTo(final float shift) {
		final View parent = (View) getParent();
		if (parent == null) {
			return;
		}
		// The panel is laid out against the bottom edge, so the room to go up is its own height and the room to go down
		// is usually none; the two are measured from the laid out edges, not from the shift already applied.
		final float up = -getTop();
		final float down = parent.getHeight() - getBottom();
		setTranslationY(Math.max(up, Math.min(down, shift)));
	}

	/** A seek bar listener without the boilerplate. */
	private abstract static class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
		@Override
		public void onStartTrackingTouch(final SeekBar seekBar) {
		}

		@Override
		public void onStopTrackingTouch(final SeekBar seekBar) {
		}
	}
}
