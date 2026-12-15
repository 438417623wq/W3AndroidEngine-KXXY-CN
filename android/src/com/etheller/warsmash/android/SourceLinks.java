package com.etheller.warsmash.android;

import java.util.function.IntConsumer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etheller.warsmash.launcher.LauncherBoard;

/** The four source projects, sharing the About page's existing source-code row. */
final class SourceLinks extends LauncherViews {
	SourceLinks(final LauncherActivity activity) {
		super(activity);
	}

	FrameLayout create(final float width, final float height) {
		final LauncherBoard b = this.activity.board;
		final String[] urls = { ProjectLink.url(), "https://github.com/Retera/WarsmashModEngine",
				"https://github.com/Veigar890/Warsmash-Mobile-MOBA",
				"https://github.com/438417623wq/W3AndroidEngine-KXXY-CN" };
		final FrameLayout root = new FrameLayout(this.activity);
		final TextView[] dots = new TextView[urls.length];
		final FrameLayout[] links = new FrameLayout[urls.length];
		final float footer = b.tablet ? 44 : 28;
		final float dotWidth = b.tablet ? 64 : 44;
		final Pager pager = new Pager(px(width), urls.length, selected -> {
			for (int i = 0; i < dots.length; i++) {
				dots[i].setSelected(i == selected);
				dots[i].setAlpha(i == selected ? 1f : 0.35f);
				// Offscreen links must not receive accessibility or keyboard focus.
				links[i].setImportantForAccessibility(i == selected ? View.IMPORTANT_FOR_ACCESSIBILITY_YES
						: View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
			}
		});
		final LinearLayout pages = new LinearLayout(this.activity);
		pages.setOrientation(LinearLayout.HORIZONTAL);
		pager.addView(pages, new FrameLayout.LayoutParams(px(width) * urls.length, MATCH));
		for (int i = 0; i < urls.length; i++) {
			final int index = i;
			final String url = urls[i];
			final String name = url.substring(url.lastIndexOf('/') + 1);
			final FrameLayout link = new FrameLayout(this.activity);
			links[i] = link;
			final LinearLayout lines = new LinearLayout(this.activity);
			lines.setOrientation(LinearLayout.VERTICAL);
			lines.setGravity(Gravity.CENTER_VERTICAL);
			final TextView title = fitWidth(text(name, b.body * 0.9f, this.activity.art.gold()), 0.75f);
			final TextView address = fitWidth(text(url.replaceFirst("^https://", ""), b.small * 0.8f,
					this.activity.art.text()), 0.7f);
			title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
			address.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
			lines.addView(title, new LinearLayout.LayoutParams(MATCH, -2));
			final LinearLayout.LayoutParams addressParams = new LinearLayout.LayoutParams(MATCH, -2);
			addressParams.topMargin = px(b.tablet ? 8 : 4);
			lines.addView(address, addressParams);
			link.addView(lines, new FrameLayout.LayoutParams(MATCH, MATCH));
			link.setContentDescription(name + "\n" + url);
			onTap(link, false, v -> open(url));
			link.setOnFocusChangeListener((v, focused) -> {
				if (focused) {
					pager.showPage(index);
				}
			});
			pages.addView(link, new LinearLayout.LayoutParams(px(width), MATCH));

			final TextView dot = text("\u25CF", b.tablet ? 20 : 14, this.activity.art.gold());
			dots[i] = dot;
			dot.setGravity(Gravity.CENTER);
			dot.setContentDescription(getString(com.etheller.warsmash.android.R.string.options_source_code)
					+ " " + (i + 1) + "/" + urls.length + " · " + name);
			onTap(dot, false, v -> pager.showPage(index));
			place(root, dot, (width - urls.length * dotWidth) / 2 + i * dotWidth,
					height - footer, dotWidth, footer);
		}
		place(root, pager, 0, 0, width, height - footer);
		pager.showPage(0);
		return root;
	}

	private void open(final String url) {
		try {
			this.activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
		}
		catch (final RuntimeException e) {
			// The address remains readable when no browser is installed.
		}
	}

	/** Native horizontal drag handling cancels link clicks and leaves vertical scrolling to the options list. */
	private final class Pager extends HorizontalScrollView {
		private final int pageWidth;
		private final int count;
		private final int touchSlop;
		private final IntConsumer changed;
		private int selected;
		private int startPage;
		private boolean flung;

		Pager(final int pageWidth, final int count, final IntConsumer changed) {
			super(SourceLinks.this.activity);
			this.pageWidth = pageWidth;
			this.count = count;
			this.changed = changed;
			this.touchSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
			setHorizontalScrollBarEnabled(false);
			setOverScrollMode(View.OVER_SCROLL_NEVER);
			setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
			setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
		}

		void showPage(final int page) {
			this.selected = Math.max(0, Math.min(this.count - 1, page));
			smoothScrollTo(this.selected * this.pageWidth, 0);
			this.changed.accept(this.selected);
		}

		@Override
		public boolean dispatchTouchEvent(final MotionEvent event) {
			if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
				this.startPage = this.selected;
				this.flung = false;
			}
			final boolean handled = super.dispatchTouchEvent(event);
			if ((event.getActionMasked() == MotionEvent.ACTION_UP) && !this.flung) {
				final int offset = getScrollX() - this.startPage * this.pageWidth;
				final int threshold = Math.max(this.touchSlop, this.pageWidth / 5);
				showPage(this.startPage + (Math.abs(offset) > threshold ? Integer.signum(offset) : 0));
			}
			else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
				showPage(this.startPage);
			}
			return handled;
		}

		@Override
		public void fling(final int velocityX) {
			this.flung = true;
			showPage(this.startPage + Integer.signum(velocityX));
		}

		@Override
		public void onInitializeAccessibilityNodeInfo(final AccessibilityNodeInfo info) {
			super.onInitializeAccessibilityNodeInfo(info);
			info.setScrollable(true);
			if (this.selected < this.count - 1) {
				info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
			}
			if (this.selected > 0) {
				info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
			}
		}

		@Override
		public boolean performAccessibilityAction(final int action, final Bundle arguments) {
			if ((action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) && (this.selected < this.count - 1)) {
				showPage(this.selected + 1);
				return true;
			}
			if ((action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) && (this.selected > 0)) {
				showPage(this.selected - 1);
				return true;
			}
			return super.performAccessibilityAction(action, arguments);
		}
	}
}
