package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import com.etheller.warsmash.input.touch.RtsKeyBinding;

/**
 * One button of the RTS key layer. It draws itself, so a key can look pressed while the finger rests on it and can show
 * whether it sends a left or a right click; in layout mode it is dragged around instead of pressed.
 *
 * <p>
 * A button whose trigger is a long press shows a ring filling up while the finger rests, and the overlay fires it only
 * once the ring is complete, so brushing past a key sends nothing.
 * </p>
 */
final class RtsKeyView extends View {
	private static final int BACKGROUND = 0xC8121A1D;
	private static final int BORDER = 0x662FD8CB;
	private static final int PRESSED = 0xF22FD8CB;
	private static final int TEXT = 0xFFE8F1F2;
	private static final int TEXT_PRESSED = 0xFF06181A;
	private static final int EDIT_BORDER = 0xFFFFB74D;
	private static final int SELECTED_BORDER = 0xFFFF7043;
	private static final int MODIFIER_TINT = 0xFFB98CFF;

	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF rect = new RectF();
	private final RtsKeyBinding binding;
	private RtsOverlay overlay;
	private boolean pressed;
	private boolean latched;
	private boolean editing;
	private boolean selected;
	private boolean rightMode;
	private float downRawX;
	private float downRawY;
	private boolean dragging;
	private boolean moved;
	private Runnable longPressTask;
	private long longPressAt;
	private int longPressMs;
	private boolean longArmed;

	RtsKeyView(final Context context, final RtsKeyBinding binding) {
		super(context);
		this.binding = binding;
		setClickable(true);
		setFocusable(false);
	}

	void setOverlay(final RtsOverlay overlay) {
		this.overlay = overlay;
	}

	RtsKeyBinding binding() {
		return this.binding;
	}

	void setEditing(final boolean editing) {
		this.editing = editing;
		this.selected = false;
		if (editing) {
			disarmLongPress();
		}
		invalidate();
	}

	void setChosen(final boolean selected) {
		this.selected = selected;
		invalidate();
	}

	boolean chosen() {
		return this.selected;
	}

	/** A locking key stays lit after the finger lifts, so the player can see what is still held. */
	void setLatched(final boolean latched) {
		if (this.latched != latched) {
			this.latched = latched;
			invalidate();
		}
	}

	boolean latched() {
		return this.latched;
	}

	void setRightMode(final boolean rightMode) {
		if (this.rightMode != rightMode) {
			this.rightMode = rightMode;
			invalidate();
		}
	}

	/** The size in pixels this key wants; the overlay turns dp into pixels once. */
	int sizePx(final float density) {
		return Math.round(this.binding.sizeDp * density);
	}

	/** Starts the wait of a long press button; the overlay fires it when the ring closes. */
	void armLongPress(final int ms, final Runnable fire) {
		disarmLongPress();
		this.longPressMs = Math.max(1, ms);
		this.longPressAt = SystemClock.uptimeMillis();
		this.longArmed = true;
		this.longPressTask = () -> {
			this.longPressTask = null;
			this.longArmed = false;
			fire.run();
			invalidate();
		};
		postDelayed(this.longPressTask, this.longPressMs);
		invalidate();
	}

	void disarmLongPress() {
		if (this.longPressTask != null) {
			removeCallbacks(this.longPressTask);
			this.longPressTask = null;
		}
		if (this.longArmed) {
			this.longArmed = false;
			invalidate();
		}
	}

	@Override
	protected void onDetachedFromWindow() {
		disarmLongPress();
		super.onDetachedFromWindow();
	}

	private String text() {
		final String label = this.binding.displayLabel(this.rightMode);
		return (label == null) ? "?" : label;
	}

	@Override
	protected void onDraw(final Canvas canvas) {
		super.onDraw(canvas);
		final float inset = 2f;
		this.rect.set(inset, inset, getWidth() - inset, getHeight() - inset);
		final float radius = Math.min(getWidth(), getHeight()) * 0.32f;
		final boolean lit = this.pressed || this.longArmed || this.latched
				|| (this.editing && this.selected);
		this.paint.setStyle(Paint.Style.FILL);
		this.paint.setColor(lit ? PRESSED : BACKGROUND);
		canvas.drawRoundRect(this.rect, radius, radius, this.paint);

		this.paint.setStyle(Paint.Style.STROKE);
		this.paint.setStrokeWidth(Math.max(2f, getWidth() * 0.035f));
		if (this.editing) {
			this.paint.setColor(this.selected ? SELECTED_BORDER : EDIT_BORDER);
		}
		else if (this.binding.hasModifiers()) {
			this.paint.setColor(MODIFIER_TINT);
		}
		else {
			this.paint.setColor(BORDER);
		}
		canvas.drawRoundRect(this.rect, radius, radius, this.paint);

		if (this.longArmed) {
			final float progress = Math.min(1f,
					(SystemClock.uptimeMillis() - this.longPressAt) / (float) this.longPressMs);
			this.paint.setStyle(Paint.Style.STROKE);
			this.paint.setStrokeWidth(Math.max(3f, getWidth() * 0.06f));
			this.paint.setColor(SELECTED_BORDER);
			canvas.drawArc(this.rect, -90f, 360f * progress, false, this.paint);
			postInvalidateOnAnimation();
		}

		if (this.latched && !this.editing) {
			// A dot marks a key that stays down, so it is not mistaken for a finger resting on it.
			this.paint.setStyle(Paint.Style.FILL);
			this.paint.setColor(0xFF06181A);
			canvas.drawCircle(getWidth() - (getWidth() * 0.22f), getWidth() * 0.22f, getWidth() * 0.06f,
					this.paint);
		}

		this.paint.setStyle(Paint.Style.FILL);
		this.paint.setTextAlign(Paint.Align.CENTER);
		final String label = text();
		float textSize = getWidth() * 0.36f;
		if (label.length() >= 3) {
			textSize = getWidth() * 0.27f;
		}
		else if (label.length() == 2) {
			textSize = getWidth() * 0.32f;
		}
		this.paint.setTextSize(textSize);
		final boolean toggle = RtsKeyBinding.TOGGLE_LR.equals(this.binding.action);
		this.paint.setColor(lit ? TEXT_PRESSED
				: (toggle ? (this.rightMode ? 0xFFFF9E5E : 0xFF2FD8CB)
						: (this.binding.hasModifiers() ? 0xFFEADAFF : TEXT)));
		this.paint.setFakeBoldText(true);
		final float baseline = (getHeight() / 2f) - ((this.paint.descent() + this.paint.ascent()) / 2f);
		canvas.drawText(label, getWidth() / 2f, baseline, this.paint);
		this.paint.setFakeBoldText(false);
	}

	@Override
	public boolean onTouchEvent(final MotionEvent event) {
		switch (event.getActionMasked()) {
		case MotionEvent.ACTION_DOWN:
			this.downRawX = event.getRawX();
			this.downRawY = event.getRawY();
			this.moved = false;
			if (this.editing) {
				this.dragging = true;
				this.selected = true;
				if (this.overlay != null) {
					this.overlay.selectKey(this);
				}
				invalidate();
			}
			else {
				this.pressed = true;
				invalidate();
				performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
				if (this.overlay != null) {
					this.overlay.pressKey(this);
				}
			}
			return true;
		case MotionEvent.ACTION_MOVE:
			if (this.editing && this.dragging) {
				if (Math.abs(event.getRawX() - this.downRawX) + Math.abs(event.getRawY() - this.downRawY) > 4) {
					this.moved = true;
				}
				if (this.overlay != null) {
					this.overlay.dragKey(this, event.getRawX(), event.getRawY());
				}
			}
			else if (this.pressed) {
				if (Math.abs(event.getRawX() - this.downRawX) + Math.abs(event.getRawY() - this.downRawY) > getWidth()) {
					this.pressed = false;
					invalidate();
					if (this.overlay != null) {
						this.overlay.releaseKey(this);
					}
				}
			}
			return true;
		case MotionEvent.ACTION_UP:
			if (this.editing) {
				this.dragging = false;
				if (!this.moved && (this.overlay != null)) {
					this.overlay.editKey(this);
				}
				else if (this.overlay != null) {
					this.overlay.saveLayout();
				}
			}
			else if (this.pressed) {
				this.pressed = false;
				invalidate();
				if (this.overlay != null) {
					this.overlay.releaseKey(this);
				}
			}
			return true;
		case MotionEvent.ACTION_CANCEL:
			this.dragging = false;
			if (this.pressed) {
				this.pressed = false;
				invalidate();
				if (this.overlay != null) {
					this.overlay.releaseKey(this);
				}
			}
			return true;
		default:
			return super.onTouchEvent(event);
		}
	}

	@Override
	public boolean performClick() {
		return super.performClick();
	}

	@Override
	public CharSequence getAccessibilityClassName() {
		return "android.widget.Button";
	}

	static int labelColor(final boolean right) {
		return right ? Color.rgb(255, 158, 94) : Color.rgb(47, 216, 203);
	}
}
