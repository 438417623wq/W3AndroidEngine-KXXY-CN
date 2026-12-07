package com.etheller.warsmash.android;

import java.util.List;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.etheller.warsmash.android.hall.HallManager;
import com.etheller.warsmash.android.hall.HallQualityText;
import com.etheller.warsmash.lan.hall.HallInvite;
import com.etheller.warsmash.lan.hall.HallMember;
import com.etheller.warsmash.lan.hall.HallNode;
import com.etheller.warsmash.lan.hall.HallState;
import com.etheller.warsmash.lan.hall.HallStatus;
import com.etheller.warsmash.launcher.CustomGame;
import com.etheller.warsmash.launcher.LauncherBoard;
import com.etheller.warsmash.launcher.LauncherText;

/**
 * The hall page of the LAN screen: creating a hall or joining one by invitation, and, once in one, the members, the
 * invitation to hand on and the way into the game's own LAN pages. The page only draws and asks; the
 * {@link HallManager} owns the tunnel.
 * <p>
 * Before a hall exists the page shows one of two forms, Create Hall or Join a Hall, chosen by a small switch; the form's
 * one action sits on the page's bottom row as the game's pages do. This keeps the phone's short content area free of
 * crowded controls.
 */
final class HallPage extends LauncherViews {
	static final int REQUEST_VPN = 6114;
	private static final int RED = Color.rgb(0xFF, 0x60, 0x60);
	private static final int YELLOW = Color.rgb(0xFC, 0xD3, 0x12);
	private static final int GREEN = Color.rgb(0x7A, 0xD9, 0x7A);
	/** Where the chosen node is kept between visits to the page. */
	private static final String KEY_HALL_NODE = "hall_node";

	private final HallManager manager;
	private final HallManager.Listener hallListener = state -> {
		if (this.activity.shown == LauncherActivity.PAGE_LAN) {
			render(state);
		}
	};
	/** What to do once the system grants the VPN permission. */
	private Runnable afterVpn;
	/** The entry form shown while there is no hall: creating one, or joining one. */
	private boolean joining;
	private TextView noteLine;
	private TextView statusLine;
	private TextView modeLine;
	private TextView gameLine;
	private LinearLayout memberRows;
	private String shownSignature = "";
	private boolean shown;
	private HallConnectionSettings connectionSettings;

	void dispose() {
		hide();
		if (this.connectionSettings != null) {
			this.connectionSettings.close();
		}
	}

	private void showConnectionSettings() {
		if (this.connectionSettings == null) {
			this.connectionSettings = new HallConnectionSettings(this.activity);
		}
		this.connectionSettings.show();
	}

	void retryConnection() {
		withVpn(this.manager::retry);
	}

	/** Whether this page is the one on screen, as the lobby page tells it. */
	boolean isShown() {
		return this.shown;
	}

	HallPage(final LauncherActivity activity) {
		super(activity);
		this.manager = HallManager.get(activity);
	}

	/** The name this phone joins halls as follows the profile. */
	void refreshName() {
		this.manager.setPlayerName(this.activity.lan().playerName());
	}

	/**
	 * Asks the system for the VPN permission the tunnel needs, once, and then runs what the button asked. A permission
	 * granted before returns no prompt at all.
	 */
	private void withVpn(final Runnable action) {
		final android.content.Intent prepare = this.manager.prepareVpn();
		if (prepare == null) {
			action.run();
			return;
		}
		this.afterVpn = action;
		this.activity.startActivityForResult(prepare, REQUEST_VPN);
	}

	/** The system's answer to the VPN prompt. */
	void onVpnResult(final boolean granted) {
		final Runnable action = this.afterVpn;
		this.afterVpn = null;
		if (granted && (action != null)) {
			action.run();
			return;
		}
		this.activity.dialogs.showMessage(LauncherText.get("hall_title"), LauncherText.get("hall_vpn_denied"));
	}

	void showHall() {
		refreshName();
		this.shown = true;
		// The page was rebuilt when it was left; the next state always draws it again.
		this.shownSignature = "";
		this.manager.addListener(this.hallListener);
		render(this.manager.state());
	}

	/** The page is left: it stops hearing the manager, which goes on with its hall. */
	void hide() {
		this.shown = false;
		this.manager.removeListener(this.hallListener);
	}

	private void render(final HallState state) {
		if (!this.shown || this.activity.isDestroyed()) {
			return;
		}
		// Keep the page in place as live measurements arrive; only rows and status text change.
		final String signature = signature(state);
		if (signature.equals(this.shownSignature)) {
			if (state.active()) {
				refreshActive(state);
			}
			return;
		}
		this.shownSignature = signature;
		this.noteLine = null;
		this.modeLine = null;
		this.gameLine = null;
		this.activity.lobbyPage.hide();
		final FrameLayout view = this.activity.homePage.shell(LauncherActivity.RAIL_LAN);
		final FrameLayout content = content(view, 0);
		final float top = this.activity.lanPage.tabsHeading(content, false);
		if (state.active()) {
			showActive(view, content, top, state);
		}
		else {
			showEntry(view, content, top);
		}
		this.activity.setPage(view, LauncherActivity.PAGE_LAN);
	}

	private String signature(final HallState state) {
		return state.active() + "|" + this.joining + "|" + (state.invite() == null ? "" : state.invite().hallId());
	}

	private void refreshActive(final HallState state) {
		this.statusLine.setText(statusText(state.status()));
		this.statusLine.setTextColor(statusColor(state.status()));
		this.noteLine.setText(noteText(state));
		this.noteLine.setVisibility(noteText(state).isEmpty() ? View.GONE : View.VISIBLE);
		this.modeLine.setText(HallQualityText.mode(this.manager));
		this.gameLine.setText(HallQualityText.game());
		this.gameLine.setVisibility(HallQualityText.game().isEmpty() ? View.GONE : View.VISIBLE);
		fillMembers(state, this.activity.board.tablet);
	}

	/** The invitation is copied into the page; the tunnel's next report redraws the note away. */
	private void showNotice(final String message) {
		if (this.noteLine != null) {
			this.noteLine.setText(message);
			this.noteLine.setTextColor(GREEN);
			this.noteLine.setVisibility(View.VISIBLE);
		}
	}

	// ------------------------------------------------------------------- entry

	private void showEntry(final FrameLayout view, final FrameLayout content, final float top) {
		final LauncherBoard b = this.activity.board;
		final boolean t = b.tablet;
		final float frame = b.pageInset;
		final float h = b.contentH - top;
		final float panelW = t ? 1500 : b.contentW;
		final FrameLayout panel = framed(content, 0, top, panelW, h);
		place(panel, text(LauncherText.get("hall_title"), t ? 46 : 26, this.activity.art.gold()), frame,
				t ? 24 : 2, panelW - (2 * frame), -1);
		place(panel, lines(LauncherText.get("hall_intro"), t ? 26 : 14, this.activity.art.text2(), 2),
				frame, t ? 92 : 34, panelW - (2 * frame), -1);

		// The two forms' names stand as a small switch under the introduction.
		final float switchY = t ? 150 : 74;
		final float switchW = t ? 340 : 210;
		final float switchH = t ? 84 : 48;
		final String[] forms = { LauncherText.get("hall_create"), LauncherText.get("hall_join_title") };
		for (int i = 0; i < forms.length; i++) {
			final boolean create = i == 0;
			final LauncherKit.GlueButton tab = button(forms[i], switchH, t ? 30 : 18, v -> {
				if (this.joining == create) {
					this.joining = !create;
					showHall();
				}
			});
			tab.setSelected(create != this.joining);
			place(panel, tab, frame + (i * (switchW + (t ? 16 : 8))), switchY, switchW, switchH);
		}
		final float formY = switchY + switchH + (t ? 40 : 14);
		final LauncherKit.GlueButton connection = button(LauncherText.get("hall_connection_settings"), switchH,
				t ? 28 : 18, v -> showConnectionSettings());
		place(panel, connection, panelW - frame - (t ? 420 : 290), switchY, t ? 420 : 290, switchH);
		if (!HallManager.supported()) {
			final TextView problem = lines(LauncherText.get("hall_engine_missing"), t ? 26 : 15, RED, 2);
			place(panel, problem, frame, formY, panelW - (2 * frame), -1);
		}

		if (this.joining) {
			joinForm(view, panel, frame, formY, panelW, t);
		}
		else {
			createForm(view, panel, frame, formY, panelW, t);
		}
	}

	/**
	 * The create form. On a phone the three controls stand one under the other with their names as hints, since the
	 * page's content area is a phone's short one; the tablet has room for labels above each.
	 */
	private void createForm(final FrameLayout view, final FrameLayout panel, final float frame, final float y,
			final float panelW, final boolean t) {
		final float labelH = t ? 34 : 0;
		final float fieldH = t ? 96 : 48;
		final float gap = t ? 28 : 8;
		float row = y;
		if (t) {
			place(panel, text(LauncherText.get("hall_node"), 26, this.activity.art.text2()), frame, row,
					panelW - (2 * frame), -1);
			row += labelH;
		}
		final String node = this.activity.preferences.getString(KEY_HALL_NODE, HallManager.DEFAULT_NODE);
		final LauncherKit.GlueButton nodeButton = button(HallManager.nodeLabel(node), fieldH, t ? 30 : 18, null);
		nodeButton.setOnClickListener(v -> chooseNode(nodeButton));
		place(panel, nodeButton, frame, row, t ? 700 : panelW - (2 * frame), fieldH);
		row += fieldH + gap;
		if (t) {
			place(panel, text(LauncherText.get("hall_name"), 26, this.activity.art.text2()), frame, row,
					panelW - (2 * frame), -1);
			row += labelH;
		}
		final EditText name = nameField(t ? 32 : 20);
		name.setHint(LauncherText.get("hall_name"));
		name.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(HallInvite.MAX_NAME) });
		place(panel, name, frame, row, t ? 900 : panelW - (2 * frame), fieldH);
		row += fieldH + gap;
		if (t) {
			place(panel, text(LauncherText.get("hall_password"), 26, this.activity.art.text2()), frame, row,
					panelW - (2 * frame), -1);
			row += labelH;
		}
		final EditText password = nameField(t ? 32 : 20);
		password.setHint(LauncherText.get("hall_password_hint"));
		password.setInputType(android.text.InputType.TYPE_CLASS_TEXT
				| android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
		password.setFilters(new android.text.InputFilter[] {
				new android.text.InputFilter.LengthFilter(HallInvite.MAX_PASSWORD) });
		place(panel, password, frame, row, t ? 900 : panelW - (2 * frame), fieldH);

		final LauncherKit.GlueButton create = action(view, 2, LauncherText.get("hall_create"), v -> {
			if (!HallManager.supported()) {
				return;
			}
			withVpn(() -> {
				// Read at the tap: the node chooser may have changed it since the page was drawn.
				final String chosenNode = this.activity.preferences.getString(KEY_HALL_NODE,
						HallManager.DEFAULT_NODE);
				final String error = this.manager.create(chosenNode, name.getText().toString(),
						password.getText().toString());
				if (error != null) {
					this.activity.dialogs.showMessage(LauncherText.get("hall_create"), inviteProblem(error));
				}
			});
		});
		create.setEnabled(HallManager.supported());
		action(view, 0, glueLabel("BACK"), v -> this.activity.homePage.showHome());
	}

	private void joinForm(final FrameLayout view, final FrameLayout panel, final float frame, final float y,
			final float panelW, final boolean t) {
		final float labelH = t ? 34 : 0;
		final float gap = t ? 24 : 8;
		float row = y;
		if (t) {
			place(panel, text(LauncherText.get("hall_invite"), 26, this.activity.art.text2()), frame, row,
					panelW - (2 * frame), -1);
			row += labelH;
		}
		final EditText invite = multiLineField(t ? 26 : 16);
		invite.setHint(LauncherText.get("hall_invite_hint"));
		invite.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(4096) });
		place(panel, invite, frame, row, panelW - (2 * frame), t ? 220 : 92);
		row += (t ? 220 : 92) + gap;
		final EditText password = nameField(t ? 32 : 20);
		password.setHint(LauncherText.get("hall_invite_password"));
		password.setInputType(android.text.InputType.TYPE_CLASS_TEXT
				| android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
		password.setFilters(new android.text.InputFilter[] {
				new android.text.InputFilter.LengthFilter(HallInvite.MAX_PASSWORD) });
		place(panel, password, frame, row, t ? 900 : panelW - (2 * frame), t ? 96 : 48);
		row += (t ? 96 : 48) + gap;
		final TextView problem = lines("", t ? 26 : 15, RED, 2);
		place(panel, problem, frame, row, panelW - (2 * frame), -1);

		final LauncherKit.GlueButton join = action(view, 2, LauncherText.get("hall_join"), v -> {
			if (!HallManager.supported()) {
				return;
			}
			final HallInvite decoded;
			try {
				decoded = HallInvite.decode(invite.getText().toString());
			}
			catch (final HallInvite.InvalidInviteException e) {
				problem.setText(inviteProblem(e.problem().name()));
				return;
			}
			withVpn(() -> {
				final String error = this.manager.join(decoded, password.getText().toString());
				problem.setText(error == null ? "" : LauncherText.get("hall_bad_password"));
			});
		});
		join.setEnabled(HallManager.supported());
		action(view, 0, glueLabel("BACK"), v -> this.activity.homePage.showHome());
	}

	// ------------------------------------------------------------------ active

	private void showActive(final FrameLayout view, final FrameLayout content, final float top,
			final HallState state) {
		final LauncherBoard b = this.activity.board;
		final boolean t = b.tablet;
		final float frame = b.pageInset;
		final float gap = t ? 36 : 10;
		final float h = b.contentH - top;
		final float rightW = t ? 760 : 470;
		final float leftW = b.contentW - rightW - gap;
		final FrameLayout left = framed(content, 0, top, leftW, h);
		final HallInvite invite = state.invite();
		final float headerY = t ? 34 : 8;
		place(left, text(invite.lobbyName(), t ? 44 : 24, this.activity.art.gold()), frame + 8, headerY,
				leftW - (2 * frame) - 16, -1);
		place(left, text(LauncherText.get("hall_hall_id") + " " + invite.displayId(), t ? 26 : 15,
				this.activity.art.text2()), frame + 8, headerY + (t ? 62 : 34), leftW - (2 * frame) - 16, -1);
		this.statusLine = text(statusText(state.status()), t ? 30 : 18, statusColor(state.status()));
		place(left, this.statusLine, frame + 8, headerY + (t ? 112 : 62), leftW - (2 * frame) - 16, -1);
		this.noteLine = lines(noteText(state), t ? 24 : 14, YELLOW, 2);
		this.noteLine.setVisibility(noteText(state).isEmpty() ? View.GONE : View.VISIBLE);
		place(left, this.noteLine, frame + 8, headerY + (t ? 158 : 92), leftW - (2 * frame) - 16, -1);
		place(left, text(LauncherText.get("hall_members"), t ? 28 : 17, this.activity.art.gold()), frame + 8,
				headerY + (t ? 236 : 126), leftW - (2 * frame) - 16, -1);
		this.memberRows = scrollList(left, frame, headerY + (t ? 278 : 154), leftW - (2 * frame),
				h - (2 * frame) - headerY - (t ? 300 : 164));

		final float rx = leftW + gap;
		final FrameLayout info = framed(content, rx, top, rightW, h);
		final float fs = t ? 28 : 16;
		place(info, text(LauncherText.get("hall_node") + ": " + HallManager.nodeLabel(invite.node()), fs,
				this.activity.art.text()), frame, frame, rightW - (2 * frame), -1);
		this.modeLine = text(HallQualityText.mode(this.manager), fs, this.activity.art.gold());
		place(info, this.modeLine, frame, frame + (t ? 44 : 24), rightW - (2 * frame), -1);
		this.gameLine = lines(HallQualityText.game(), fs * 0.85f, this.activity.art.text2(), 2);
		place(info, this.gameLine, frame, frame + (t ? 88 : 48), rightW - (2 * frame), -1);

		final float buttonH = t ? 112 : 72;
		final float buttonGap = t ? 24 : 10;
		final float bw = rightW - (2 * frame);
		float by = frame + (t ? 200 : 100);
		final LauncherKit.GlueButton enter = button(LauncherText.get("hall_enter_lan"), buttonH, t ? 34 : 22,
				v -> this.activity.lanPage.showLan());
		enter.setTone(LauncherKit.GlueButton.TONE_CONFIRM);
		place(info, enter, frame, by, bw, buttonH);
		by += buttonH + buttonGap;
		final LauncherKit.GlueButton settings = button(LauncherText.get("hall_connection_settings"), buttonH,
				t ? 34 : 22, v -> showConnectionSettings());
		place(info, settings, frame, by, bw, buttonH);
		final LauncherKit.GlueButton leave = button(LauncherText.get("hall_leave"), buttonH, t ? 34 : 22,
				v -> confirmLeave());
		leave.setTone(LauncherKit.GlueButton.TONE_DANGER);
		place(info, leave, frame, h - frame - buttonH, bw, buttonH);

		action(view, 0, glueLabel("BACK"), v -> this.activity.homePage.showHome());
		action(view, 1, LauncherText.get("hall_copy"), v -> copyInvitation());
		refreshActive(state);
	}

	private void fillMembers(final HallState state, final boolean t) {
		if (this.memberRows == null) {
			return;
		}
		final float rowH = t ? 150 : 108;
		this.memberRows.removeAllViews();
		final List<HallMember> members = state.members();
		for (final HallMember member : members) {
			final LinearLayout row = new LinearLayout(this.activity);
			row.setGravity(Gravity.CENTER_VERTICAL);
			row.setPadding(px(8), 0, px(8), 0);
			final int color = CustomGame.PLAYER_COLORS[Math.floorMod(member.address().hashCode(),
					CustomGame.PLAYER_COLORS.length)];
			final View portrait = LanPage.portraitSquare(this.activity,
					member.self() ? this.activity.lan().portraitFile() : null,
					member.self() ? this.activity.lan().portraitIndex() : -1, color, member.name(), t ? 84 : 48);
			row.addView(portrait, new LinearLayout.LayoutParams(px(t ? 84 : 48), px(t ? 84 : 48)));
			final LinearLayout texts = new LinearLayout(this.activity);
			texts.setOrientation(LinearLayout.VERTICAL);
			final String name = member.name() + (member.self() ? "  (" + LauncherText.get("hall_you") + ")" : "");
			texts.addView(text(name, t ? 30 : 20, this.activity.art.text()));
			texts.addView(lines(HallQualityText.detail(member), t ? 23 : 15, this.activity.art.text2(), 3));
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
					ViewGroup.LayoutParams.WRAP_CONTENT, 1);
			params.leftMargin = px(t ? 20 : 10);
			row.addView(texts, params);
			final String latency = HallQualityText.latency(member);
			if (!latency.isEmpty()) {
				final TextView ping = text(latency, t ? 25 : 17, HallQualityText.color(member));
				ping.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
				ping.setPadding(px(8), 0, 0, 0);
				row.addView(ping, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
						ViewGroup.LayoutParams.WRAP_CONTENT));
			}
			this.memberRows.addView(row, new LinearLayout.LayoutParams(MATCH, px(rowH)));
		}
		if (members.size() <= 1) {
			final TextView waiting = lines(LauncherText.get("hall_waiting"), t ? 24 : 15,
					this.activity.art.text2(), 2);
			waiting.setPadding(px(10), px(8), px(10), 0);
			this.memberRows.addView(waiting, new LinearLayout.LayoutParams(MATCH,
					ViewGroup.LayoutParams.WRAP_CONTENT));
		}
	}

	private void copyInvitation() {
		final String code = this.manager.invitationCode();
		if (code == null) {
			return;
		}
		final ClipboardManager clipboard = (ClipboardManager) this.activity.getSystemService(Context.CLIPBOARD_SERVICE);
		clipboard.setPrimaryClip(ClipData.newPlainText(LauncherText.get("hall_title"), code));
		showNotice(LauncherText.get("hall_copied"));
	}

	private void confirmLeave() {
		this.activity.dialogs.showQuestion(LauncherText.get("hall_leave_title"), LauncherText.get("hall_leave_text"),
				new CharSequence[] { glueLabel("CANCEL"), LauncherText.get("hall_leave") },
				new Runnable[] { null, () -> {
					this.manager.leave();
					showHall();
				} });
	}

	// --------------------------------------------------------------- helpers

	/**
	 * The node chooser: the three nodes MCTier's halls use, by name, and a way to type any other address. A name avoids
	 * the port being mistyped, which leaves a hall that never reaches its node.
	 */
	private void chooseNode(final LauncherKit.GlueButton nodeButton) {
		final List<HallManager.NodePreset> presets = HallManager.presetNodes();
		final String current = this.activity.preferences.getString(KEY_HALL_NODE, HallManager.DEFAULT_NODE);
		final String[] items = new String[presets.size() + 1];
		int selected = presets.size();
		for (int i = 0; i < presets.size(); i++) {
			items[i] = LauncherText.get(presets.get(i).labelKey);
			if (presets.get(i).address.equals(current)) {
				selected = i;
			}
		}
		items[presets.size()] = LauncherText.get("hall_node_custom");
		this.activity.dialogs.showChoices(nodeButton, items, selected, this.activity.board.tablet ? 30 : 18, null,
				null, choice -> {
					if (choice < presets.size()) {
						final String address = presets.get(choice).address;
						this.activity.preferences.edit().putString(KEY_HALL_NODE, address).apply();
						nodeButton.setText(HallManager.nodeLabel(address));
					}
					else {
						showCustomNodeDialog(nodeButton);
					}
				});
	}

	private void showCustomNodeDialog(final LauncherKit.GlueButton nodeButton) {
		final LauncherBoard b = this.activity.board;
		final boolean t = b.tablet;
		final float w = t ? 1300 : 1000;
		final float h = t ? 700 : 470;
		final float inset = t ? 70 : 40;
		final FrameLayout box = this.activity.dialogs.dialogBox(w, h);
		if (box == null) {
			return;
		}
		place(box, text(LauncherText.get("hall_node_dialog"), t ? 46 : 28, this.activity.art.gold()), inset,
				t ? 34 : 18, w - (2 * inset), -1);
		place(box, lines(LauncherText.get("hall_node_help"), t ? 26 : 16, this.activity.art.text2(), 2), inset,
				t ? 100 : 62, w - (2 * inset), -1);
		final EditText field = nameField(t ? 32 : 21);
		field.setHint(LauncherText.get("hall_node_hint"));
		field.setText(this.activity.preferences.getString(KEY_HALL_NODE, HallManager.DEFAULT_NODE));
		field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
		field.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(HallNode.MAX_LENGTH) });
		place(box, field, inset, t ? 210 : 122, w - (2 * inset), t ? 96 : 64);
		final TextView problem = lines("", t ? 24 : 15, RED, 2);
		place(box, problem, inset, t ? 330 : 204, w - (2 * inset), -1);
		final float buttonH = t ? 112 : 80;
		final float buttonY = h - buttonH - (t ? 40 : 24);
		place(box, button(glueLabel("CANCEL"), buttonH, t ? 34 : 22, v -> this.activity.dialogs.closeDialog()),
				inset, buttonY, t ? 400 : 280, buttonH);
		final LauncherKit.GlueButton ok = button(glueLabel("OK", getString(R.string.game_ok)), buttonH,
				t ? 34 : 22, v -> {
					try {
						final String normalized = HallNode.normalize(field.getText().toString());
						this.activity.preferences.edit().putString(KEY_HALL_NODE, normalized).apply();
						nodeButton.setText(HallManager.nodeLabel(normalized));
						this.activity.dialogs.closeDialog();
					}
					catch (final IllegalArgumentException e) {
						problem.setText(LauncherText.get("hall_bad_node"));
					}
				});
		ok.setTone(LauncherKit.GlueButton.TONE_CONFIRM);
		place(box, ok, w - inset - (t ? 400 : 280), buttonY, t ? 400 : 280, buttonH);
		this.activity.dialogs.typeInDialog(field);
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

	private int statusColor(final HallStatus status) {
		switch (status) {
			case ONLINE:
				return GREEN;
			case FAILED:
				return RED;
			case CONNECTING:
			case RECONNECTING:
				return YELLOW;
			default:
				return this.activity.art.text2();
		}
	}

	private String noteText(final HallState state) {
		if ((state.note() != null) && !state.note().isEmpty()) {
			return state.note();
		}
		if ((state.status() == HallStatus.CONNECTING) && state.selfAddress().isEmpty()) {
			return LauncherText.get("hall_note_no_address");
		}
		if (this.manager.isLowLatency() && !this.manager.isLowLatencyRecommended()) {
			return LauncherText.get("hall_quality_poor");
		}
		return "";
	}

	private String inviteProblem(final String code) {
		switch (code) {
			case "VERSION":
				return LauncherText.get("hall_bad_version");
			case "HALL_ID":
				return LauncherText.get("hall_bad_id");
			case "NODE":
				return LauncherText.get("hall_bad_node");
			case "NAME":
				return LauncherText.get("hall_bad_name");
			case "KEY":
				return LauncherText.get("hall_bad_key");
			case "PASSWORD":
				return LauncherText.get("hall_bad_password");
			default:
				return LauncherText.get("hall_bad_invite");
		}
	}

	private EditText multiLineField(final float size) {
		final EditText field = new EditText(this.activity);
		field.setBackground(editFrame(this.activity.board.tablet ? 14 : 8));
		field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * this.activity.scale);
		field.setTextColor(this.activity.art.text());
		field.setHintTextColor(LauncherKit.DISABLED);
		field.setTypeface(this.activity.art.font());
		field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
		field.setGravity(Gravity.TOP | Gravity.START);
		final int pad = px(this.activity.board.tablet ? 20 : 12);
		field.setPadding(pad, pad, pad, pad);
		return field;
	}
}
