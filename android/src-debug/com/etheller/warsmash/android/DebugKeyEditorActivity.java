package com.etheller.warsmash.android;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.etheller.warsmash.input.touch.RtsKeyBinding;
import com.etheller.warsmash.input.touch.RtsKeyLayout;
import com.etheller.warsmash.input.touch.RtsLayoutBook;
import com.etheller.warsmash.input.touch.RtsOverlayState;

/**
 * Debug builds only: shows the key editor and the layout dialogs on their own, so they can be looked at without
 * loading a map. Nothing here reaches a release build, which takes its sources from {@code src/main} alone.
 */
public final class DebugKeyEditorActivity extends Activity {
	private final RtsOverlayState state = RtsOverlayState.get();
	private RtsKeyEditor editor;
	private RtsKeyBinding bound;
	private LinearLayout keyStrip;
	private TextView planChip;
	private TextView hintView;
	/** The whole page, so the icon picker can be laid over it the way the overlay does. */
	private FrameLayout root;

	/** The dialogs run against a book of their own, so a preview never touches the schemes of a real game. */
	private final RtsLayoutDialogs.Host layoutHost = new RtsLayoutDialogs.Host() {
		@Override
		public RtsLayoutBook book() {
			return DebugKeyEditorActivity.this.state.book();
		}

		@Override
		public void selectLayout(final String id) {
			DebugKeyEditorActivity.this.state.selectLayout(id);
			DebugKeyEditorActivity.this.rebuild();
			Toast.makeText(DebugKeyEditorActivity.this, "已切换：" + DebugKeyEditorActivity.this.state.activeLayoutName(),
					Toast.LENGTH_SHORT).show();
		}

		@Override
		public void layoutChanged() {
			DebugKeyEditorActivity.this.rebuild();
		}

		@Override
		public void say(final String text) {
			DebugKeyEditorActivity.this.hint(text);
		}
	};

	@Override
	protected void onCreate(final Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		final FrameLayout root = new FrameLayout(this);
		this.root = root;
		root.setBackgroundColor(0xFF0B1214);

		final TextView title = new TextView(this);
		title.setText("按键编辑面板预览（仅调试包）");
		title.setTextColor(0xFFE8F1F2);
		title.setTextSize(12);
		title.setPadding(dp(16), dp(12), dp(16), 0);
		root.addView(title, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));

		// The scheme chip sits where the overlay puts it, and opens the same dialog a match would.
		this.planChip = new TextView(this);
		this.planChip.setTextColor(0xFF2FD8CB);
		this.planChip.setTextSize(12);
		this.planChip.setPadding(dp(12), dp(8), dp(12), dp(8));
		this.planChip.setOnClickListener(v -> RtsLayoutDialogs.showList(this, this.layoutHost));
		final FrameLayout.LayoutParams chipParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		chipParams.gravity = Gravity.TOP | Gravity.END;
		chipParams.topMargin = dp(8);
		chipParams.rightMargin = dp(16);
		root.addView(this.planChip, chipParams);

		final HorizontalScrollView scroll = new HorizontalScrollView(this);
		scroll.setHorizontalScrollBarEnabled(false);
		this.keyStrip = new LinearLayout(this);
		this.keyStrip.setOrientation(LinearLayout.HORIZONTAL);
		scroll.addView(this.keyStrip, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT));
		final FrameLayout.LayoutParams stripParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		stripParams.topMargin = dp(40);
		root.addView(scroll, stripParams);

		this.editor = new RtsKeyEditor(this, new RtsKeyEditor.Host() {
			@Override
			public void onKeyChanged() {
				// Nothing to redraw here; the panel is what is being looked at.
			}

			@Override
			public void onDelete(final RtsKeyBinding key) {
				Toast.makeText(DebugKeyEditorActivity.this, "删除 " + key.label, Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onDuplicate(final RtsKeyBinding key) {
				Toast.makeText(DebugKeyEditorActivity.this, "复制 " + key.label, Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onPickIcon(final RtsKeyBinding key) {
				DebugKeyEditorActivity.this.showIcons(key);
			}

			@Override
			public void onPickImage(final RtsKeyBinding key) {
				Toast.makeText(DebugKeyEditorActivity.this, "相册只在游戏里的覆盖层可用", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onClose() {
				DebugKeyEditorActivity.this.editor.unbind();
			}

			@Override
			public void onUndo() {
				Toast.makeText(DebugKeyEditorActivity.this, "撤销在游戏里的编辑面板里可用", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onRedo() {
				Toast.makeText(DebugKeyEditorActivity.this, "重做在游戏里的编辑面板里可用", Toast.LENGTH_SHORT).show();
			}
		});
		final FrameLayout.LayoutParams editorParams = new FrameLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		editorParams.gravity = Gravity.BOTTOM;
		root.addView(this.editor, editorParams);

		setContentView(root);
		rebuild();
	}

	/** The same line of feedback the overlay draws, so the preview looks like a match. */
	private void hint(final String text) {
		if (this.hintView != null) {
			((ViewGroup) this.hintView.getParent()).removeView(this.hintView);
		}
		final TextView view = new TextView(this);
		view.setText(text);
		view.setTextColor(0xFF2FD8CB);
		view.setTextSize(12);
		view.setPadding(dp(14), dp(8), dp(14), dp(8));
		final android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
		card.setColor(0xE6141C1F);
		card.setCornerRadius(dp(14));
		card.setStroke(Math.max(1, dp(1)), 0x772FD8CB);
		view.setBackground(card);
		final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
		params.topMargin = dp(26);
		((ViewGroup) this.planChip.getParent()).addView(view, params);
		view.animate().alpha(0f).setStartDelay(1200).setDuration(420)
				.withEndAction(() -> ((ViewGroup) view.getParent()).removeView(view)).start();
		this.hintView = view;
	}

	/** Draws the keys of the scheme in force, so a switch can be seen to change them. */
	private void rebuild() {
		this.planChip.setText("方案：" + this.state.activeLayoutName() + "  ›");
		this.keyStrip.removeAllViews();
		final RtsKeyLayout layout = this.state.layout();
		int index = 0;
		for (final RtsKeyBinding binding : layout.keys()) {
			if (index++ >= 10) {
				break;
			}
			final RtsKeyView view = new RtsKeyView(this, binding);
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(46), dp(46));
			params.leftMargin = dp(8);
			view.setOnClickListener(v -> {
				this.bound = binding;
				this.editor.bind(binding);
			});
			this.keyStrip.addView(view, params);
		}
		this.bound = layout.keys().isEmpty() ? null : layout.keys().get(0);
		if (this.bound != null) {
			this.editor.bind(this.bound);
		}
	}

	private int dp(final float value) {
		return Math.round(value * getResources().getDisplayMetrics().density);
	}

	/** The same picker the overlay shows, laid over the preview so the icons can be looked at without a match. */
	private void showIcons(final RtsKeyBinding key) {
		final RtsIconPicker picker = new RtsIconPicker(this, RtsIcons.iconOf(key), new RtsIconPicker.Sink() {
			@Override
			public void onPicked(final String icon) {
				key.icon = icon;
				key.textMode = RtsKeyBinding.TextMode.ICON;
				DebugKeyEditorActivity.this.root.removeAllViews();
				DebugKeyEditorActivity.this.recreate();
			}

			@Override
			public void onClosed() {
				DebugKeyEditorActivity.this.recreate();
			}

			@Override
			public void onImport() {
				// The gallery is reached through the game's own overlay, which owns the activity result.
				Toast.makeText(DebugKeyEditorActivity.this, "相册只在游戏里的覆盖层可用", Toast.LENGTH_SHORT).show();
			}

			@Override
			public void onDeleted(final String icon) {
				if (RtsIcons.delete(DebugKeyEditorActivity.this, icon)) {
					DebugKeyEditorActivity.this.recreate();
				}
			}
		});
		final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(360),
				ViewGroup.LayoutParams.WRAP_CONTENT);
		params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
		params.bottomMargin = dp(24);
		this.root.addView(picker, params);
	}
}
