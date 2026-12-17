package com.etheller.warsmash.android;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etheller.warsmash.android.hall.HallManager;
import com.etheller.warsmash.lan.LanSessions;
import com.etheller.warsmash.lan.hall.HallNodeBenchmark;
import com.etheller.warsmash.launcher.LauncherText;

/** Connection choices are applied to the next hall; an existing tunnel and game never change under the player. */
final class HallConnectionSettings extends LauncherViews {
	private final HallManager manager;
	private final ExecutorService probes = Executors.newFixedThreadPool(3, task -> {
		final Thread thread = new Thread(task, "hall-node-test");
		thread.setDaemon(true);
		return thread;
	});
	private boolean closed;

	HallConnectionSettings(final LauncherActivity activity) {
		super(activity);
		this.manager = HallManager.get(activity);
	}

	void close() {
		this.closed = true;
		this.probes.shutdownNow();
	}

	/** Both node pickers must allow returning to the default as well as choosing a named preset. */
	static List<String> builtInNodes() {
		final List<String> nodes = new ArrayList<>();
		nodes.add(HallManager.DEFAULT_NODE);
		for (final HallManager.NodePreset preset : HallManager.presetNodes()) {
			if (!nodes.contains(preset.address)) {
				nodes.add(preset.address);
			}
		}
		return nodes;
	}

	void show(final String currentNode, final Consumer<String> selectNode) {
		if (this.closed) {
			return;
		}
		final boolean tablet = this.activity.board.tablet;
		final float width = Math.min(this.activity.board.width - 40, tablet ? 1600 : 1240);
		final float height = Math.min(this.activity.board.height - 40, tablet ? 1250 : 650);
		final float edge = tablet ? 56 : 28;
		final FrameLayout box = this.activity.dialogs.dialogBox(width, height);
		if (box == null) {
			return;
		}
		place(box, text(LauncherText.get("hall_connection_settings"), tablet ? 42 : 28, this.activity.art.gold()),
				edge, edge, width - edge * 2, -1);
		final float top = edge + (tablet ? 80 : 50);
		final float buttonHeight = tablet ? 112 : 80;
		final LinearLayout rows = scrollList(box, edge, top, width - edge * 2,
				height - top - buttonHeight - edge * 2);
		final TextView selection = lines("", tablet ? 24 : 17, this.activity.art.gold(), 2);
		rows.addView(selection, new LinearLayout.LayoutParams(MATCH, -2));
		final boolean locked = locked();
		final View toggle = checkLine(LauncherText.get("hall_low_latency"), this.manager.isLowLatency(),
				tablet ? 96 : 64, tablet ? 30 : 22, value -> {
					if (!locked() && this.manager.setLowLatency(value)) {
						selection.setText(LauncherText.get(value ? "hall_mode_fast" : "hall_mode_standard"));
					}
					else {
						selection.setText(LauncherText.get("hall_mode_locked"));
					}
				});
		toggle.setEnabled(!locked);
		toggle.setAlpha(locked ? 0.5f : 1);
		rows.addView(toggle, new LinearLayout.LayoutParams(MATCH, px(tablet ? 96 : 64)));
		addText(rows, locked ? "hall_mode_locked" : "hall_mode_help", tablet ? 26 : 18,
				this.activity.art.text2(), 4);
		addText(rows, "hall_mode_host_rule", tablet ? 24 : 16, this.activity.art.text2(), 3);
		addText(rows, "hall_node_test_help", tablet ? 24 : 16, this.activity.art.text2(), 4);
		final List<String> nodes = builtInNodes();
		if (!nodes.contains(currentNode)) {
			nodes.add(currentNode);
		}
		final List<TextView> results = new ArrayList<>();
		for (final String node : nodes) {
			final TextView result = lines(node + "\n" + LauncherText.get("hall_node_untested"),
					tablet ? 24 : 17, this.activity.art.text(), 4);
			result.setPadding(px(10), px(12), px(10), px(12));
			result.setOnClickListener(v -> {
				if (locked()) {
					selection.setText(LauncherText.get("hall_mode_locked"));
					return;
				}
				selectNode.accept(node);
				selection.setText(LauncherText.get("hall_node_selected"));
				for (final TextView other : results) {
					markRow(other, other == result);
				}
			});
			markRow(result, node.equals(currentNode));
			rows.addView(result, new LinearLayout.LayoutParams(MATCH, -2));
			results.add(result);
		}
		final float bottom = height - edge - buttonHeight;
		place(box, button(glueLabel("OK", getString(R.string.game_ok)), buttonHeight, tablet ? 32 : 22,
				v -> this.activity.dialogs.closeDialog()), edge, bottom, tablet ? 420 : 290, buttonHeight);
		final LauncherKit.GlueButton test = button(LauncherText.get("hall_measure_nodes"), buttonHeight,
				tablet ? 32 : 22, null);
		test.setOnClickListener(v -> testNodes(box, nodes, results, test));
		if (new KxFeatures(this.activity).enabled(KxFeatures.Item.BENCHMARK)) place(box, test, width - edge - (tablet ? 520 : 370), bottom, tablet ? 520 : 370, buttonHeight);
		if (this.manager.state().status() == com.etheller.warsmash.lan.hall.HallStatus.FAILED) {
			final LauncherKit.GlueButton retry = button(LauncherText.get("hall_retry"), buttonHeight,
					tablet ? 30 : 20, v -> {
						this.activity.dialogs.closeDialog();
						this.activity.hallPage.retryConnection();
					});
			place(box, retry, width / 2 - (tablet ? 180 : 120), bottom, tablet ? 360 : 240, buttonHeight);
		}
	}

	private boolean locked() {
		return this.manager.state().active() || LanSessions.current() != null;
	}

	private void addText(final LinearLayout rows, final String key, final float size, final int color,
			final int maxLines) {
		final TextView value = lines(LauncherText.get(key), size, color, maxLines);
		value.setPadding(0, px(4), 0, px(10));
		rows.addView(value, new LinearLayout.LayoutParams(MATCH, -2));
	}

	private void testNodes(final FrameLayout box, final List<String> nodes, final List<TextView> labels,
			final LauncherKit.GlueButton test) {
		if (this.closed) {
			return;
		}
		test.setEnabled(false);
		final AtomicInteger remaining = new AtomicInteger(nodes.size());
		final HallNodeBenchmark.Result[] results = new HallNodeBenchmark.Result[nodes.size()];
		for (int i = 0; i < nodes.size(); i++) {
			final int index = i;
			labels.get(i).setText(nodes.get(i) + "\n" + LauncherText.get("hall_testing"));
			this.probes.execute(() -> {
				try {
					results[index] = HallNodeBenchmark.measure(nodes.get(index));
				}
				catch (final RuntimeException ignored) {
					// An invalid custom address stays unavailable; another node may still be usable.
				}
				this.activity.runOnUiThread(() -> {
					if (this.closed || box.getParent() == null || this.activity.isDestroyed()) {
						return;
					}
					labels.get(index).setText(resultText(nodes.get(index), results[index]));
					if (remaining.decrementAndGet() == 0) {
						int best = -1;
						for (int j = 0; j < results.length; j++) {
							if (results[j] != null && results[j].recommended()
									&& (best < 0 || results[j].score() > results[best].score())) {
								best = j;
							}
						}
						if (best >= 0) {
							labels.get(best).append("\n" + LauncherText.get("hall_node_recommended"));
						}
						test.setEnabled(true);
					}
				});
			});
		}
	}

	private String resultText(final String address, final HallNodeBenchmark.Result result) {
		if (result == null || result.supported() && !result.reachable()) {
			return address + "\n" + LauncherText.get("hall_node_unreachable");
		}
		if (!result.supported()) {
			return address + "\n" + LauncherText.get("hall_node_udp_test");
		}
		final int failed = result.attemptCount == 0 ? 100
				: Math.round(100f * (result.attemptCount - result.successes) / result.attemptCount);
		return address + "\n" + LauncherText.get("hall_node_connect_result", Math.round(result.medianMs),
				Math.round(Math.max(0, result.jitterMs)), failed);
	}
}
