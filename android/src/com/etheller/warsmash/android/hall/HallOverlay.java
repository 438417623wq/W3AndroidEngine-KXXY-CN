package com.etheller.warsmash.android.hall;

import java.util.List;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etheller.warsmash.lan.hall.HallMember;
import com.etheller.warsmash.lan.hall.HallState;
import com.etheller.warsmash.lan.hall.HallStatus;
import com.etheller.warsmash.launcher.LauncherText;

/**
 * The hall over a running game and over the launcher: a small dot, coloured by the connection's state, which the player
 * can drag anywhere and tap for the hall's members and their latency. It is a plain view of the activity it is added
 * to, like the RTS overlay, so it needs no overlay permission and goes away with the activity; the hall itself stays
 * up in its service.
 * <p>
 * The view covers its parent so the dot can be dragged without being cut off, but only the dot and the card take
 * touches: a touch anywhere else falls through to the page beneath.
 */
public final class HallOverlay extends FrameLayout {
	private static final int CARD = 0xF2101820;
	private static final int ACCENT = 0xFF2FD8CB;
	private static final int TEXT = 0xFFE8F4F4;
	private static final int TEXT2 = 0xFF9FB4B4;
	private static final int GREEN = 0xFF6FDD7A;
	private static final int YELLOW = 0xFFF5C542;
	private static final int RED = 0xFFFF6E6E;
	private static final String PREFS = "hall_ball";
	private static final String KEY_X = "x";
	private static final String KEY_Y = "y";
	/** Side of the visible dot, in dp: small enough to stay out of the way of the game's interface. */
	private static final float DOT_DP = 16;
	/** Side of the area that takes touches, in dp: a finger is much wider than the dot, which stays small. */
	private static final float TOUCH_DP = 36;
	private static final float CARD_WIDTH_DP = 250;
	private static final float GAP_DP = 8;
	private static final float MARGIN_DP = 4;

	private final HallManager manager;
	private final float density;
	private final boolean managedVisibility;
	private final int touchSize;
	private final int dotSize;
	private final FrameLayout touch;
	private final View dot;
	private final LinearLayout card;
	private final TextView title;
	private final TextView status;
	private final TextView mode;
	private final TextView gameQuality;
	private final LinearLayout memberBox;
	private final TextView note;
	private HallState lastState;
	private int dotColor;
	private final Runnable qualityClock = new Runnable() {
		@Override
		public void run() {
			if (HallOverlay.this.cardOpen && HallOverlay.this.lastState != null) {
				refreshCard(HallOverlay.this.lastState);
				postDelayed(this, 1000);
			}
		}
	};
	private final HallManager.Listener listener = this::render;

	private boolean cardOpen;
	private boolean dragging;
	private float downRawX;
	private float downRawY;
	private float downDotX;
	private float downDotY;
	/** Where the dot and the card stand, in the overlay's coordinates; kept apart from their views' layout. */
	private float dotX;
	private float dotY;
	private float cardX;
	private float cardY;
	private final int touchSlop;
	private boolean placed;

	public HallOverlay(final Context context) {
		this(context, false);
	}

	/**
	 * @param managedVisibility the owner shows and hides the whole overlay (the launcher does, the game lets the hall's
	 *                          state decide)
	 */
	public HallOverlay(final Context context, final boolean managedVisibility) {
		super(context);
		this.manager = HallManager.get(context);
		this.managedVisibility = managedVisibility;
		this.density = context.getResources().getDisplayMetrics().density;
		this.dotSize = Math.max(1, px(DOT_DP));
		this.touchSize = Math.max(this.dotSize, px(TOUCH_DP));
		this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
		setClipChildren(false);
		setClipToPadding(false);
		setClickable(false);

		// The visible dot is a small circle centred in a wider transparent area, so a finger finds it easily.
		this.touch = new FrameLayout(context);
		this.touch.setContentDescription(LauncherText.get("hall_title"));
		final LayoutParams touchParams = new LayoutParams(this.touchSize, this.touchSize);
		touchParams.gravity = Gravity.TOP | Gravity.START;
		addView(this.touch, touchParams);
		this.touch.setOnTouchListener(this::onDotTouch);
		this.dot = new View(context);
		this.dot.setBackground(circle(Color.WHITE, 0xFF000000));
		// No elevation: an elevated view gets a render layer of its own, and over the game's surface a moving one
		// could stop being drawn where it landed until something else redrew that part of the window.
		this.dot.setElevation(0);
		final int inset = (this.touchSize - this.dotSize) / 2;
		final LayoutParams dotParams = new LayoutParams(this.dotSize, this.dotSize);
		dotParams.leftMargin = inset;
		dotParams.topMargin = inset;
		this.touch.addView(this.dot, dotParams);

		this.card = new LinearLayout(context);
		this.card.setOrientation(LinearLayout.VERTICAL);
		this.card.setBackground(rounded(CARD, 12));
		this.card.setPadding(px(12), px(9), px(12), px(10));
		this.card.setVisibility(GONE);
		this.card.setClickable(true);
		final LayoutParams cardParams = new LayoutParams(px(CARD_WIDTH_DP), LayoutParams.WRAP_CONTENT);
		cardParams.gravity = Gravity.TOP | Gravity.START;
		addView(this.card, cardParams);
		// The card can overlap the dot on a small screen. Keep both drawing and touch dispatch above it.
		this.touch.bringToFront();

		final LinearLayout header = new LinearLayout(context);
		header.setOrientation(LinearLayout.HORIZONTAL);
		header.setGravity(Gravity.CENTER_VERTICAL);
		this.card.addView(header);

		this.title = new TextView(context);
		this.title.setTextColor(TEXT);
		this.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
		this.title.setTypeface(Typeface.DEFAULT_BOLD);
		this.title.setMaxLines(2);
		this.title.setEllipsize(android.text.TextUtils.TruncateAt.END);
		header.addView(this.title, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
		final TextView close = new TextView(context);
		close.setText("×");
		close.setTextColor(TEXT);
		close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
		close.setGravity(Gravity.CENTER);
		close.setContentDescription(LauncherText.get("import_close"));
		close.setOnClickListener(view -> closeCard());
		header.addView(close, new LinearLayout.LayoutParams(px(48), px(48)));

		this.status = new TextView(context);
		this.status.setTextColor(TEXT2);
		this.status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		this.status.setPadding(0, px(3), 0, px(5));
		this.card.addView(this.status);

		this.mode = new TextView(context);
		this.mode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		this.mode.setTextColor(ACCENT);
		this.card.addView(this.mode);
		this.gameQuality = new TextView(context);
		this.gameQuality.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		this.gameQuality.setTextColor(TEXT);
		this.gameQuality.setPadding(0, px(3), 0, px(4));
		this.card.addView(this.gameQuality);

		this.memberBox = new LinearLayout(context);
		this.memberBox.setOrientation(LinearLayout.VERTICAL);
		final android.widget.ScrollView members = new android.widget.ScrollView(context) {
			@Override
			protected void onMeasure(final int widthSpec, final int heightSpec) {
				super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(px(150), MeasureSpec.AT_MOST));
			}
		};
		members.addView(this.memberBox);
		this.card.addView(members);

		this.note = new TextView(context);
		this.note.setTextColor(TEXT2);
		this.note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
		this.note.setPadding(0, px(4), 0, 0);
		this.card.addView(this.note);

		this.manager.addListener(this.listener);
		render(this.manager.state());
	}

	/** Stops hearing the hall; the activity is going away. */
	public void dispose() {
		this.manager.removeListener(this.listener);
		removeCallbacks(this.qualityClock);
		this.lastState = null;
	}

	/** Whether this screen position lies on the dot or on the open card; other touches belong to the page below. */
	public boolean hitTest(final float x, final float y) {
		if (getVisibility() != VISIBLE) {
			return false;
		}
		// Asked of the recorded places: during a drag the layout may still be a frame behind the finger.
		if ((x >= this.dotX) && (x < (this.dotX + this.touchSize)) && (y >= this.dotY)
				&& (y < (this.dotY + this.touchSize))) {
			return true;
		}
		return this.cardOpen && (x >= this.cardX) && (x < (this.cardX + this.card.getWidth())) && (y >= this.cardY)
				&& (y < (this.cardY + this.card.getHeight()));
	}

	@Override
	protected void onSizeChanged(final int width, final int height, final int oldWidth, final int oldHeight) {
		super.onSizeChanged(width, height, oldWidth, oldHeight);
		if ((width > 0) && (height > 0)) {
			this.placed = true;
			placeFromSaved(width, height);
		}
	}

	@Override
	protected void onLayout(final boolean changed, final int left, final int top, final int right, final int bottom) {
		super.onLayout(changed, left, top, right, bottom);
		// A view that was hidden is laid out only once it is shown: this is where its stored place is taken up.
		if (!this.placed && (getWidth() > 0) && (getHeight() > 0)) {
			this.placed = true;
			placeFromSaved(getWidth(), getHeight());
		}
	}

	/** The dot's place is kept as a part of the screen, so it stays in reach when the screen changes. */
	private void placeFromSaved(final float width, final float height) {
		final SharedPreferences preferences = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
		final float x = preferences.getFloat(KEY_X, 1f);
		final float y = preferences.getFloat(KEY_Y, 0.68f);
		setDotPosition(clamp(x * (width - this.touchSize), 0, width - this.touchSize),
				clamp(y * (height - this.touchSize), 0, height - this.touchSize));
	}

	private void savePosition(final float width, final float height) {
		if ((width <= this.touchSize) || (height <= this.touchSize)) {
			return;
		}
		getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
				.putFloat(KEY_X, this.dotX / (width - this.touchSize))
				.putFloat(KEY_Y, this.dotY / (height - this.touchSize)).apply();
	}

	/**
	 * Puts the dot at a place by its layout margins rather than by a translation: a moved view must be laid out again
	 * to be drawn there, or over the game's surface it can keep showing at its old place until something else happens.
	 */
	private void setDotPosition(final float x, final float y) {
		this.dotX = clamp(x, 0, Math.max(0, getWidth() - this.touchSize));
		this.dotY = clamp(y, 0, Math.max(0, getHeight() - this.touchSize));
		final ViewGroup.LayoutParams params = this.touch.getLayoutParams();
		if (params instanceof MarginLayoutParams) {
			final MarginLayoutParams margins = (MarginLayoutParams) params;
			margins.leftMargin = Math.round(this.dotX);
			margins.topMargin = Math.round(this.dotY);
			this.touch.setLayoutParams(margins);
		}
		this.touch.invalidate();
		invalidate();
		final ViewParent parent = getParent();
		if (parent instanceof View) {
			((View) parent).invalidate();
		}
		if (this.cardOpen) {
			positionCard();
		}
	}

	/**
	 * Drags the dot with the finger; a tap without dragging opens or closes the card. The card's buttons keep their
	 * own touches because the card is a sibling of the dot, not its child.
	 */
	private boolean onDotTouch(final View view, final MotionEvent event) {
		switch (event.getActionMasked()) {
			case MotionEvent.ACTION_DOWN:
				this.dragging = false;
				this.downRawX = event.getRawX();
				this.downRawY = event.getRawY();
				this.downDotX = view.getX();
				this.downDotY = view.getY();
				return true;
			case MotionEvent.ACTION_MOVE: {
				final float dx = event.getRawX() - this.downRawX;
				final float dy = event.getRawY() - this.downRawY;
				if (!this.dragging && ((Math.abs(dx) > this.touchSlop) || (Math.abs(dy) > this.touchSlop))) {
					this.dragging = true;
				}
				if (this.dragging) {
					setDotPosition(clamp(this.downDotX + dx, 0, getWidth() - this.touchSize),
							clamp(this.downDotY + dy, 0, getHeight() - this.touchSize));
				}
				return true;
			}
			case MotionEvent.ACTION_UP:
				if (this.dragging) {
					savePosition(getWidth(), getHeight());
				}
				else {
					toggleCard();
				}
				this.dragging = false;
				return true;
			case MotionEvent.ACTION_CANCEL:
				if (this.dragging) {
					savePosition(getWidth(), getHeight());
				}
				this.dragging = false;
				return true;
			default:
				return false;
		}
	}

	private void toggleCard() {
		if (this.cardOpen) {
			closeCard();
			return;
		}
		this.cardOpen = true;
		this.card.setVisibility(VISIBLE);
		removeCallbacks(this.qualityClock);
		if (this.cardOpen) {
			if (this.lastState != null) {
				refreshCard(this.lastState);
			}
			postDelayed(this.qualityClock, 1000);
			this.card.post(this::positionCard);
		}
	}

	private void closeCard() {
		this.cardOpen = false;
		this.card.setVisibility(GONE);
		removeCallbacks(this.qualityClock);
	}

	/** The card opens on the side of the dot that has room, so it is never cut off by the screen's edge. */
	private void positionCard() {
		if (!this.cardOpen || (getWidth() <= 0) || (getHeight() <= 0)) {
			return;
		}
		final int margin = px(MARGIN_DP);
		final int gap = px(GAP_DP);
		final int cardWidth = Math.max(1, Math.min(px(CARD_WIDTH_DP), getWidth() - (2 * margin)));
		this.card.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.EXACTLY),
				MeasureSpec.makeMeasureSpec(Math.max(1, getHeight() - (2 * margin)), MeasureSpec.AT_MOST));
		final int cardHeight = this.card.getMeasuredHeight();
		final HallOverlayPlacement position = HallOverlayPlacement.calculate(getWidth(), getHeight(),
				this.dotX, this.dotY, this.touchSize, cardWidth, cardHeight, margin, gap);
		this.cardX = position.x;
		this.cardY = position.y;
		// Laid out at its place like the dot, so it is drawn there over the game's surface.
		final ViewGroup.LayoutParams params = this.card.getLayoutParams();
		if (params instanceof MarginLayoutParams) {
			final MarginLayoutParams margins = (MarginLayoutParams) params;
			margins.width = cardWidth;
			margins.leftMargin = Math.round(this.cardX);
			margins.topMargin = Math.round(this.cardY);
			this.card.setLayoutParams(margins);
		}
		this.card.invalidate();
	}

	private void render(final HallState state) {
		this.lastState = state;
		final boolean active = state.active();
		final int color = statusColor(state.status());
		if (color != this.dotColor) {
			this.dotColor = color;
			this.dot.setBackground(circle(color, 0x66000000));
		}
		if (!active) {
			if (!this.managedVisibility) {
				setVisibility(GONE);
			}
			closeCard();
			return;
		}
		if (!this.managedVisibility) {
			setVisibility(VISIBLE);
		}
		if (!this.placed && (getWidth() > 0)) {
			this.placed = true;
			placeFromSaved(getWidth(), getHeight());
		}
		if (this.cardOpen) {
			refreshCard(state);
		}
	}

	private void refreshCard(final HallState state) {
		if (!state.active()) {
			return;
		}
		this.title.setText(state.invite().lobbyName());
		this.status.setVisibility(com.etheller.warsmash.android.KxFeatures.status(getContext()) ? VISIBLE : GONE);
		this.status.setText(statusText(state.status()) + "  ·  " + state.members().size() + " "
				+ LauncherText.get("hall_members"));
		this.status.setTextColor(statusColor(state.status()));
		this.mode.setText(HallQualityText.mode(this.manager));
		final String gameText = com.etheller.warsmash.android.KxFeatures.quality(getContext()) ? HallQualityText.game() : "";
		this.gameQuality.setText(gameText);
		this.gameQuality.setVisibility(gameText.isEmpty() ? GONE : VISIBLE);
		this.memberBox.removeAllViews();
		final List<HallMember> members = state.members();
		for (int i = 0; (i < members.size()) && (i < 8); i++) {
			this.memberBox.addView(memberRow(members.get(i)));
		}
		if (members.size() > 8) {
			final TextView more = new TextView(getContext());
			more.setText("+" + (members.size() - 8));
			more.setTextColor(TEXT2);
			more.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
			this.memberBox.addView(more);
		}
		final String message = this.manager.isLowLatency() && !this.manager.isLowLatencyRecommended()
				? LauncherText.get("hall_quality_poor") : state.note();
		this.note.setText(message == null ? "" : message);
		this.note.setVisibility((message == null) || message.isEmpty() ? GONE : VISIBLE);
		if (this.cardOpen) {
			this.card.post(this::positionCard);
		}
	}

	private View memberRow(final HallMember member) {
		final LinearLayout container = new LinearLayout(getContext());
		container.setOrientation(LinearLayout.VERTICAL);
		container.setPadding(0, px(3), 0, px(3));
		final LinearLayout row = new LinearLayout(getContext());
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		final TextView name = new TextView(getContext());
		name.setText(member.name() + (member.self() ? "  (" + LauncherText.get("hall_you") + ")" : ""));
		name.setTextColor(member.self() ? ACCENT : TEXT);
		name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
		name.setSingleLine(true);
		name.setEllipsize(android.text.TextUtils.TruncateAt.END);
		row.addView(name, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
		final TextView latency = new TextView(getContext());
		latency.setText(HallQualityText.latency(member));
		latency.setTextColor(HallQualityText.color(member));
		latency.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
		latency.setPadding(px(6), 0, 0, 0);
		if (com.etheller.warsmash.android.KxFeatures.quality(getContext())) row.addView(latency);
		container.addView(row);
		if (!member.self() && com.etheller.warsmash.android.KxFeatures.quality(getContext())) {
			final TextView detail = new TextView(getContext());
			detail.setText(HallQualityText.detail(member));
			detail.setTextColor(TEXT2);
			detail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
			detail.setMaxLines(3);
			container.addView(detail);
		}
		return container;
	}

	public static String latencyText(final HallMember member) {
		return HallQualityText.latency(member);
	}

	@Override
	public boolean onTouchEvent(final MotionEvent event) {
		// A touch outside the dot and the card belongs to the page underneath.
		return false;
	}

	private int statusColor(final HallStatus status) {
		switch (status) {
			case ONLINE:
				return GREEN;
			case FAILED:
				return RED;
			default:
				return YELLOW;
		}
	}

	private String statusText(final HallStatus status) {
		switch (status) {
			case CONNECTING:
				return LauncherText.get("hall_status_connecting");
			case ONLINE:
				return LauncherText.get("hall_status_online");
			case RECONNECTING:
				return LauncherText.get("hall_status_reconnecting");
			case FAILED:
				return LauncherText.get("hall_status_failed");
			default:
				return "";
		}
	}

	private GradientDrawable circle(final int color, final int stroke) {
		final GradientDrawable shape = new GradientDrawable();
		shape.setShape(GradientDrawable.OVAL);
		shape.setColor(color);
		shape.setStroke(Math.max(1, px(1.5f)), stroke);
		return shape;
	}

	private GradientDrawable rounded(final int color, final float radiusDp) {
		final GradientDrawable shape = new GradientDrawable();
		shape.setColor(color);
		shape.setCornerRadius(px(radiusDp));
		return shape;
	}

	private int px(final float value) {
		return Math.round(value * this.density);
	}

	private static float clamp(final float value, final float min, final float max) {
		return Math.max(min, Math.min(max, value));
	}
}
