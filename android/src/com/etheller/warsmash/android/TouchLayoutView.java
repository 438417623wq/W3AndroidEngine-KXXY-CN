package com.etheller.warsmash.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.etheller.warsmash.input.touch.TouchHudEditor;
import com.etheller.warsmash.input.touch.TouchHudGeometry;
import com.etheller.warsmash.input.touch.TouchHudLayout;
import com.etheller.warsmash.input.touch.TouchHudLayout.Element;

/**
 * A picture of the game screen on which the touch buttons are moved and resized, the same editor the game opens on its
 * own interface. The screen has the shape of this device and the interface size of the Options page.
 */
final class TouchLayoutView extends View {
	interface Listener {
		/** A gesture or a button has changed the layout. */
		void changed(TouchHudLayout layout);
	}

	private final TouchHudEditor editor;
	private final float[] screen;
	private final int gold;
	private final int text;
	private final Listener listener;
	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF area = new RectF();
	private final float[] handle = new float[2];
	private int activePointer = -1;

	TouchLayoutView(final Context context, final TouchHudEditor editor, final float[] screen, final int gold,
			final int text, final Listener listener) {
		super(context);
		this.editor = editor;
		this.screen = screen;
		this.gold = gold;
		this.text = text;
		this.listener = listener;
	}

	void mirror() {
		this.editor.mirror();
		this.listener.changed(this.editor.layout());
		invalidate();
	}

	void reset() {
		this.editor.reset();
		this.listener.changed(this.editor.layout());
		invalidate();
	}

	private float unit() {
		return this.area.height() / this.screen[2];
	}

	private void fit() {
		final float aspect = (this.screen[1] - this.screen[0]) / this.screen[2];
		float w = getWidth();
		float h = w / aspect;
		if (h > getHeight()) {
			h = getHeight();
			w = h * aspect;
		}
		this.area.set((getWidth() - w) / 2, (getHeight() - h) / 2, (getWidth() + w) / 2, (getHeight() + h) / 2);
	}

	private float px(final float designX) {
		return this.area.left + ((designX - this.screen[0]) * unit());
	}

	private float py(final float designY) {
		return this.area.bottom - (designY * unit());
	}

	@Override
	protected void onDraw(final Canvas canvas) {
		fit();
		this.paint.setStyle(Paint.Style.FILL);
		this.paint.setColor(0xFF263E22);
		canvas.drawRect(this.area, this.paint);
		// The console: its strip, the minimap and the command card stay where the original has them.
		this.paint.setColor(0xFF2A211B);
		canvas.drawRect(this.area.left, py(this.screen[3]), this.area.right, this.area.bottom, this.paint);
		this.paint.setColor(0xFF14281E);
		canvas.drawRect(px(0.01f), py(0.12f), px(0.15f), py(0.01f), this.paint);
		this.paint.setColor(0xFF1A1A1A);
		canvas.drawRect(px(0.60f), py(0.12f), px(0.79f), py(0.01f), this.paint);
		this.paint.setColor(0xFF463C32);
		for (int i = 0; i < 6; i++) {
			final float x = 0.28f + (i * 0.04f);
			canvas.drawRect(px(x), py(0.09f), px(x + 0.035f), py(0.05f), this.paint);
		}
		final Element selected = this.editor.selected();
		for (final Element element : Element.values()) {
			if (!this.editor.isEditable(element)) {
				continue;
			}
			drawElement(canvas, element, element == selected);
		}
	}

	private void drawElement(final Canvas canvas, final Element element, final boolean selected) {
		final float[] at = this.editor.rect(element);
		final float left = px(at[0]);
		final float right = px(at[0] + at[2]);
		final float top = py(at[1] + at[3]);
		final float bottom = py(at[1]);
		final int color = selected ? this.gold : this.text;
		final float line = Math.max(2, unit() * 0.003f);
		this.paint.setStyle(Paint.Style.FILL);
		this.paint.setColor((color & 0x00FFFFFF) | (selected ? 0x38000000 : 0x1E000000));
		canvas.drawRect(left, top, right, bottom, this.paint);
		this.paint.setStyle(Paint.Style.STROKE);
		this.paint.setStrokeWidth(line);
		this.paint.setColor(color);
		canvas.drawRect(left, top, right, bottom, this.paint);
		this.paint.setStyle(Paint.Style.FILL);
		this.paint.setTextAlign(Paint.Align.CENTER);
		this.paint.setTextSize(Math.max(12, unit() * 0.026f));
		switch (element) {
		case GROUPS: {
			final float row = (bottom - top) / (TouchHudGeometry.GROUP_SLOTS + 1);
			for (int i = 1; i <= TouchHudGeometry.GROUP_SLOTS; i++) {
				canvas.drawLine(left, top + (i * row), right, top + (i * row), this.paint);
			}
			break;
		}
		case HEROES: {
			final float step = (bottom - top) * TouchHudGeometry.HERO_BUTTON_STEP
					/ (((TouchHudGeometry.HERO_BAR_SIZE - 1) * TouchHudGeometry.HERO_BUTTON_STEP)
							+ TouchHudGeometry.HERO_BUTTON_SIZE);
			this.paint.setStyle(Paint.Style.STROKE);
			for (int i = 0; i < TouchHudGeometry.HERO_BAR_SIZE; i++) {
				final float y = top + (i * step);
				canvas.drawRect(left, y, right, y + (right - left), this.paint);
			}
			break;
		}
		case SHIFT:
			canvas.drawText("Shift", (left + right) / 2, ((top + bottom) / 2) + (this.paint.getTextSize() * 0.35f),
					this.paint);
			break;
		default:
			canvas.drawText("Idle", (left + right) / 2, ((top + bottom) / 2) + (this.paint.getTextSize() * 0.35f),
					this.paint);
			break;
		}
		this.editor.handle(element, this.handle);
		final float half = TouchHudEditor.HANDLE_REACH * unit() / 2;
		this.paint.setStyle(Paint.Style.FILL);
		this.paint.setColor(color);
		canvas.drawRect(px(this.handle[0]) - half, py(this.handle[1]) - half, px(this.handle[0]) + half,
				py(this.handle[1]) + half, this.paint);
		this.paint.setStyle(Paint.Style.STROKE);
		this.paint.setColor(0xFF000000);
		canvas.drawRect(px(this.handle[0]) - half, py(this.handle[1]) - half, px(this.handle[0]) + half,
				py(this.handle[1]) + half, this.paint);
	}

	private float designX(final float x) {
		return this.screen[0] + ((x - this.area.left) / unit());
	}

	private float designY(final float y) {
		return (this.area.bottom - y) / unit();
	}

	@Override
	public boolean onTouchEvent(final MotionEvent event) {
		switch (event.getActionMasked()) {
		case MotionEvent.ACTION_DOWN:
			getParent().requestDisallowInterceptTouchEvent(true);
			this.activePointer = event.getPointerId(0);
			this.editor.press(designX(event.getX()), designY(event.getY()));
			invalidate();
			return true;
		case MotionEvent.ACTION_MOVE: {
			final int index = event.findPointerIndex(this.activePointer);
			if (index >= 0) {
				this.editor.drag(designX(event.getX(index)), designY(event.getY(index)));
				invalidate();
			}
			return true;
		}
		case MotionEvent.ACTION_UP:
		case MotionEvent.ACTION_CANCEL:
			this.activePointer = -1;
			this.editor.release();
			this.listener.changed(this.editor.layout());
			invalidate();
			return true;
		default:
			return true;
		}
	}
}
