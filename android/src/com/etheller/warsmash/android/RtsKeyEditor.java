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
		addView(buildControls(), rowParams());
		this.lockHint = new TextView(context);
		this.lockHint.setTextColor(TEXT_DIM);
		this.lockHint.setTextSize(10);
		this.lockHint.setPadding(0, px(2), 0, px(2));
		this.lockHint.setVisibility(GONE);
		addView(this.lockHint, rowParams());

		final HorizontalScrollView tabs = buildTabs();
		addView(tabs, rowParams());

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
		addView(gridScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));

		addView(buildFooter(), rowParams());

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
		row.addView(close, closeParams);
		return row;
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
