package com.etheller.warsmash.android;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import com.etheller.warsmash.input.touch.RtsKeyBinding;
import com.etheller.warsmash.input.touch.RtsOverlayState;

/**
 * Debug builds only: shows the layout editor on its own, so it can be looked at and pressed without loading a map.
 * Nothing here reaches a release build, which takes its sources from {@code src/main} alone.
 *
 * <p>
 * The page is assembled from the same pieces the overlay uses — the grid, the floating bar, the property card — so what
 * is being looked at here is what a match shows, not an approximation of it.
 * </p>
 */
public final class DebugKeyEditorActivity extends Activity {
	private final RtsOverlayState state = RtsOverlayState.get();
	private FrameLayout keyLayer;
	private FrameLayout root;
	private RtsKeyEditor editor;
	private RtsEditToolbar toolbar;
	private RtsKeyBinding chosen;
	private RtsKeyView chosenView;

	@Override
	protected void onCreate(final Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getIntent().getBooleanExtra("standalone", false)) {
			startActivity(new android.content.Intent(this, RpgEditorActivity.class));
			finish();
			return;
		}
		final FrameLayout root = new FrameLayout(this);
		this.root = root;
		if (getIntent().getBooleanExtra("rpg", false)) {
			root.setBackgroundColor(0xFF264135);
			root.addView(new RpgLayoutEditorView(this, this.state.rpgLayout(), new RpgLayoutEditorView.Callback() {
				@Override public void onLayoutChanged(com.etheller.warsmash.input.touch.RpgHudLayout layout) { }
				@Override public void onEditorClosed(com.etheller.warsmash.input.touch.RpgHudLayout layout) { finish(); }
			}));
			setContentView(root);
			return;
		}

		final RtsGridBackdrop grid = new RtsGridBackdrop(this);
		root.addView(grid, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		this.keyLayer = new FrameLayout(this);
		root.addView(this.keyLayer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT));

		// Same rule as the game's overlay: tapping empty canvas puts the card away, and a second tap lets the key go.
		this.keyLayer.setOnTouchListener(new android.view.View.OnTouchListener() {
			private float downX;
			private float downY;

			@Override
			public boolean onTouch(final android.view.View touched, final android.view.MotionEvent event) {
				switch (event.getActionMasked()) {
				case android.view.MotionEvent.ACTION_DOWN:
					this.downX = event.getRawX();
					this.downY = event.getRawY();
					return true;
				case android.view.MotionEvent.ACTION_UP:
					final float dx = event.getRawX() - this.downX;
					final float dy = event.getRawY() - this.downY;
					if ((dx * dx) + (dy * dy) < (dp(10) * dp(10))) {
						DebugKeyEditorActivity.this.onBlankTap();
					}
					return true;
				default:
					return true;
				}
			}
		});


		this.toolbar = new RtsEditToolbar(this, new RtsEditToolbar.Host() {
			@Override
			public void onAdd() {
				final RtsKeyBinding key = new RtsKeyBinding("key-" + System.nanoTime(), "Q",
						RtsKeyBinding.KEY_PREFIX + "Q", 0.5f, 0.5f, 46, false);
				DebugKeyEditorActivity.this.state.layout().add(key);
				DebugKeyEditorActivity.this.rebuild();
				DebugKeyEditorActivity.this.select(key);
			}

			@Override
			public void onRemove() {
				DebugKeyEditorActivity.this.removeChosen();
			}

			@Override
			public void onSettings() {
				if (DebugKeyEditorActivity.this.editor.getVisibility() == android.view.View.VISIBLE) {
					DebugKeyEditorActivity.this.editor.unbind();
				}
				else if (DebugKeyEditorActivity.this.chosen != null) {
					DebugKeyEditorActivity.this.editor.bind(DebugKeyEditorActivity.this.chosen);
					DebugKeyEditorActivity.this.placeEditor();
				}
				DebugKeyEditorActivity.this.syncToolbar();
			}

			@Override
			public void onIcons() {
				if (DebugKeyEditorActivity.this.chosen == null) {
					return;
				}
				if (DebugKeyEditorActivity.this.editor.getVisibility() != android.view.View.VISIBLE) {
					DebugKeyEditorActivity.this.editor.bind(DebugKeyEditorActivity.this.chosen);
					DebugKeyEditorActivity.this.editor.showIconPage();
				}
				else if (DebugKeyEditorActivity.this.editor.showsIcons()) {
					// The same switch as the game's toolbar: a second press puts the card away.
					DebugKeyEditorActivity.this.editor.unbind();
				}
				else {
					DebugKeyEditorActivity.this.editor.showIconPage();
				}
				DebugKeyEditorActivity.this.syncToolbar();
			}

			@Override
			public void onUndo() {
				Toast.makeText(DebugKeyEditorActivity.this, "撤销在游戏里的编辑栏里可用", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onRedo() {
				Toast.makeText(DebugKeyEditorActivity.this, "重做在游戏里的编辑栏里可用", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onDone() {
				finish();
			}

			@Override
			public void onPlan() {
				RtsLayoutDialogs.showList(DebugKeyEditorActivity.this, DebugKeyEditorActivity.this.layoutHost);
			}
		});
		this.toolbar.setPlanName(this.state.activeLayoutName());
		this.toolbar.makeDraggable();
		final FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		barParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
		barParams.topMargin = dp(8);
		root.addView(this.toolbar, barParams);

		this.editor = new RtsKeyEditor(this, new RtsKeyEditor.Host() {
			@Override
			public void onKeyChanged() {
				if (DebugKeyEditorActivity.this.chosenView != null) {
					DebugKeyEditorActivity.this.chosenView.invalidate();
				}
			}

			@Override
			public void onDelete(final RtsKeyBinding key) {
				DebugKeyEditorActivity.this.removeChosen();
			}

			@Override
			public void onDuplicate(final RtsKeyBinding key) {
				final RtsKeyBinding copy = DebugKeyEditorActivity.this.state.layout().duplicate(key);
				DebugKeyEditorActivity.this.rebuild();
				DebugKeyEditorActivity.this.select(copy);
			}

			@Override
			public void onClose() {
				DebugKeyEditorActivity.this.editor.unbind();
			}

			@Override
			public void onPickImage(final RtsKeyBinding key, final int slot) {
				Toast.makeText(DebugKeyEditorActivity.this, "相册只在游戏里的覆盖层可用", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onIconDeleted(final String icon) {
				Toast.makeText(DebugKeyEditorActivity.this, "图标库在游戏里的覆盖层里管理", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onResized() {
				DebugKeyEditorActivity.this.placeEditor();
			}
		});
		final FrameLayout.LayoutParams editorParams = new FrameLayout.LayoutParams(dp(300),
				ViewGroup.LayoutParams.WRAP_CONTENT);
		root.addView(this.editor, editorParams);

		setContentView(root);
		rebuild();
		select(this.state.layout().keys().isEmpty() ? null : this.state.layout().keys().get(0));
	}

	/** The same dialogs the overlay opens, so a scheme switch can be looked at here too. */
	private final RtsLayoutDialogs.Host layoutHost = new RtsLayoutDialogs.Host() {
		@Override
		public com.etheller.warsmash.input.touch.RtsLayoutBook book() {
			return DebugKeyEditorActivity.this.state.book();
		}

		@Override
		public void selectLayout(final String id) {
			DebugKeyEditorActivity.this.state.selectLayout(id);
			DebugKeyEditorActivity.this.toolbar.setPlanName(DebugKeyEditorActivity.this.state.activeLayoutName());
			DebugKeyEditorActivity.this.rebuild();
		}

		@Override
		public void layoutChanged() {
			DebugKeyEditorActivity.this.rebuild();
		}

		@Override
		public void say(final String text) {
			Toast.makeText(DebugKeyEditorActivity.this, text, Toast.LENGTH_SHORT).show();
		}
	};

	/** Drops the key the card is showing, and takes the card away with it. */
	private void removeChosen() {
		if (this.chosen == null) {
			return;
		}
		this.state.layout().remove(this.chosen);
		this.chosen = null;
		this.chosenView = null;
		this.editor.unbind();
		this.toolbar.setSelection(false);
		rebuild();
	}

	private void rebuild() {
		this.keyLayer.removeAllViews();
		for (final RtsKeyBinding binding : this.state.layout().keys()) {
			final RtsKeyView view = new RtsKeyView(this, binding);
			view.setEditing(true);
			final int size = Math.round(binding.sizeDp * getResources().getDisplayMetrics().density);
			final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);
			view.setOnTouchListener(new android.view.View.OnTouchListener() {
				private float downX;
				private float downY;
				private boolean moved;
				private boolean resizing;

				@Override
				public boolean onTouch(final android.view.View touched, final android.view.MotionEvent event) {
					final RtsKeyView key = (RtsKeyView) touched;
					switch (event.getActionMasked()) {
					case android.view.MotionEvent.ACTION_DOWN:
						DebugKeyEditorActivity.this.select(binding);
						this.downX = event.getRawX();
						this.downY = event.getRawY();
						this.moved = false;
						this.resizing = nearCorner(key, event.getX(), event.getY());
						return true;
					case android.view.MotionEvent.ACTION_MOVE:
						final float dx = event.getRawX() - this.downX;
						final float dy = event.getRawY() - this.downY;
						if (!this.moved && (Math.abs(dx) + Math.abs(dy) < 6)) {
							return true;
						}
						this.moved = true;
						if (this.resizing) {
							resizeTo(key, event.getRawX(), event.getRawY());
						}
						else {
							moveTo(key, event.getRawX(), event.getRawY());
						}
						placeEditor();
						return true;
					case android.view.MotionEvent.ACTION_UP:
					case android.view.MotionEvent.ACTION_CANCEL:
						return true;
					default:
						return false;
					}
				}
			});
			this.keyLayer.addView(view, params);
			this.keyLayer.post(() -> placeKey(view, params));
		}
	}

	private void placeKey(final RtsKeyView view, final FrameLayout.LayoutParams params) {
		final float width = Math.max(1, this.keyLayer.getWidth());
		final float height = Math.max(1, this.keyLayer.getHeight());
		params.leftMargin = Math.round((view.binding().x * width) - (params.width / 2f));
		params.topMargin = Math.round((view.binding().y * height) - (params.height / 2f));
		view.setLayoutParams(params);
	}

	/** The same generous corner zone the key view draws its handles in. */
	private static boolean nearCorner(final RtsKeyView view, final float x, final float y) {
		final float reach = Math.max(view.getWidth() * 0.30f,
				view.getResources().getDisplayMetrics().density * 14f);
		final float nearX = Math.min(Math.abs(x - (view.getWidth() - 2f)), Math.abs(x - 2f));
		final float nearY = Math.min(Math.abs(y - (view.getHeight() - 2f)), Math.abs(y - 2f));
		return (nearX <= reach) && (nearY <= reach);
	}

	private void moveTo(final RtsKeyView view, final float rawX, final float rawY) {
		final float width = Math.max(1, this.keyLayer.getWidth());
		final float height = Math.max(1, this.keyLayer.getHeight());
		view.binding().x = rawX / width;
		view.binding().y = rawY / height;
		com.etheller.warsmash.input.touch.RtsKeyLayout.clamp(view.binding());
		final FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
		params.leftMargin = Math.round((view.binding().x * width) - (params.width / 2f));
		params.topMargin = Math.round((view.binding().y * height) - (params.height / 2f));
		view.setLayoutParams(params);
	}

	private void resizeTo(final RtsKeyView view, final float rawX, final float rawY) {
		final float width = Math.max(1, this.keyLayer.getWidth());
		final float height = Math.max(1, this.keyLayer.getHeight());
		final float centerX = view.binding().x * width;
		final float centerY = view.binding().y * height;
		final float side = 2f * Math.max(Math.abs(rawX - centerX), Math.abs(rawY - centerY));
		final float density = view.getResources().getDisplayMetrics().density;
		final float toEdge = Math.min(Math.min(centerX, width - centerX), Math.min(centerY, height - centerY));
		final int ceiling = (int) Math.min(101, (toEdge * 2f) / density);
		final int wanted = Math.max(25, Math.min(ceiling, Math.round(side / density)));
		if (wanted == Math.round(view.binding().sizeDp)) {
			return;
		}
		view.binding().sizeDp = wanted;
		final int size = Math.round(wanted * density);
		final FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
		params.width = size;
		params.height = size;
		params.leftMargin = Math.round(centerX - (size / 2f));
		params.topMargin = Math.round(centerY - (size / 2f));
		view.setLayoutParams(params);
		this.editor.syncSize();
	}

	private void select(final RtsKeyBinding binding) {
		this.chosen = binding;
		this.chosenView = null;
		if (binding == null) {
			this.toolbar.setSelection(false);
			this.editor.unbind();
			return;
		}
		for (int i = 0; i < this.keyLayer.getChildCount(); i++) {
			final RtsKeyView view = (RtsKeyView) this.keyLayer.getChildAt(i);
			view.setChosen(view.binding() == binding);
			if (view.binding() == binding) {
				this.chosenView = view;
			}
		}
		this.toolbar.setSelection(true);
		this.editor.bind(binding);
		placeEditor();
	}

	/** Puts the card beside the selected key, on the side that has room, exactly as the overlay does. */
	/** First tap puts the card away, a second one lets go of the key entirely. */
	private void onBlankTap() {
		if (this.editor.getVisibility() == android.view.View.VISIBLE) {
			this.editor.unbind();
		}
		else {
			this.chosen = null;
			this.chosenView = null;
			for (int i = 0; i < this.keyLayer.getChildCount(); i++) {
				final android.view.View child = this.keyLayer.getChildAt(i);
				if (child instanceof RtsKeyView) {
					((RtsKeyView) child).setChosen(false);
				}
			}
			this.toolbar.setSelection(false);
		}
		syncToolbar();
	}

	/** Lights the two bar buttons that own the card, exactly as the overlay does. */
	private void syncToolbar() {
		final boolean card = this.editor.getVisibility() == android.view.View.VISIBLE;
		this.toolbar.setPanelOpen(card, card && this.editor.showsIcons());
	}

	private void placeEditor() {
		syncToolbar();
		if ((this.chosen == null) || (this.editor.getVisibility() != android.view.View.VISIBLE)) {
			return;
		}
		final int width = Math.min(dp(300), Math.round(getResources().getDisplayMetrics().widthPixels * 0.46f));
		final int cap = Math.round(getResources().getDisplayMetrics().heightPixels * 0.82f);
		this.editor.setMaxHeight(cap);
		this.editor.measure(android.view.View.MeasureSpec.makeMeasureSpec(width,
				android.view.View.MeasureSpec.EXACTLY),
				android.view.View.MeasureSpec.makeMeasureSpec(cap, android.view.View.MeasureSpec.AT_MOST));
		final int height = Math.min(cap, Math.max(dp(120), this.editor.getMeasuredHeight()));
		final float screenWidth = getResources().getDisplayMetrics().widthPixels;
		final float screenHeight = getResources().getDisplayMetrics().heightPixels;
		final float keyX = this.chosen.x * screenWidth;
		final float keyY = this.chosen.y * screenHeight;
		final float half = (this.chosen.sizeDp * getResources().getDisplayMetrics().density) / 2f;
		final int top = Math.round(Math.max(dp(56), Math.min(screenHeight - height - dp(8), keyY - (height / 2f))));
		final int[] candidates = { dp(8), Math.round(screenWidth - width - dp(8)),
				Math.round(keyX + half + dp(12)), Math.round(keyX - half - dp(12) - width) };
		int left = dp(8);
		int best = Integer.MAX_VALUE;
		for (final int candidate : candidates) {
			final int x = Math.round(Math.max(dp(8), Math.min(screenWidth - width - dp(8), candidate)));
			final int score = (this.keysUnder(x, top, width, height) * 100)
					+ Math.round(Math.abs(x - (keyX - (width / 2f))) / dp(60));
			if (score < best) {
				best = score;
				left = x;
			}
		}
		final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, height);
		params.leftMargin = left;
		params.topMargin = top;
		this.editor.setLayoutParams(params);
	}

	private int keysUnder(final int left, final int top, final int width, final int height) {
		int count = 0;
		for (int i = 0; i < this.keyLayer.getChildCount(); i++) {
			final RtsKeyView view = (RtsKeyView) this.keyLayer.getChildAt(i);
			if (view.binding() == this.chosen) {
				continue;
			}
			final float half = (view.binding().sizeDp * getResources().getDisplayMetrics().density) / 2f;
			final float screenWidth = getResources().getDisplayMetrics().widthPixels;
			final float screenHeight = getResources().getDisplayMetrics().heightPixels;
			final float cx = view.binding().x * screenWidth;
			final float cy = view.binding().y * screenHeight;
			final boolean overlaps = (cx + half > (left - dp(6))) && ((cx - half) < (left + width + dp(6)))
					&& ((cy + half) > (top - dp(6))) && ((cy - half) < (top + height + dp(6)));
			if (overlaps) {
				count++;
			}
		}
		return count;
	}

	private int dp(final float value) {
		return Math.round(value * getResources().getDisplayMetrics().density);
	}

	/** The same picker the overlay shows, laid over the preview so the icons can be looked at without a match. */
}
