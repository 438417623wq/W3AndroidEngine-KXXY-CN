package com.etheller.warsmash.android;

import java.util.List;
import java.util.function.Consumer;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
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
import com.etheller.warsmash.lan.hall.HallRoomCode;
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
			render();
		}
	};
	/** What to do once the system grants the VPN permission. */
	private Runnable afterVpn;
	/** The entry form shown while there is no hall: creating one, or joining one. */
	private boolean joining;
	// The two drafts belong to this launcher only. In particular, never store a typed password in preferences.
	private final FormDraft createDraft = new FormDraft();
	private final FormDraft joinDraft = new FormDraft();
	/** A valid form was submitted; forget it on admission or upon returning to idle, even if the page was hidden. */
	private boolean submittedDraft;
	private String customJoinNode;
	private LauncherKit.GlueButton createNodeButton;
	private LauncherKit.GlueButton copyButton;
	private LauncherKit.GlueButton shareButton;
	private LauncherKit.GlueButton enterButton;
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
		this.connectionSettings.show(selectedNode(), this::selectNode);
	}

	private String selectedNode() {
		return this.activity.preferences.getString(KEY_HALL_NODE, HallManager.DEFAULT_NODE);
	}

	private void selectNode(final String node) {
		this.activity.preferences.edit().putString(KEY_HALL_NODE, node).apply();
		if (this.joining) {
			// An explicit settings choice on Join replaces its suggestion, not an edit made on Create.
			this.customJoinNode = node;
		}
		if (this.createNodeButton != null) {
			this.createNodeButton.setText(HallManager.nodeLabel(node));
		}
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
		render();
	}

	/** The page is left: it stops hearing the manager, which goes on with its hall. */
	void hide() {
		this.shown = false;
		this.manager.removeListener(this.hallListener);
		clearViews();
	}

	private void clearViews() {
		this.createNodeButton = null;
		this.copyButton = null;
		this.shareButton = null;
		this.enterButton = null;
		this.statusLine = null;
		this.noteLine = null;
		this.modeLine = null;
		this.gameLine = null;
		this.memberRows = null;
	}

	private void render() {
		if (!this.shown || this.activity.isDestroyed()) {
			return;
		}
		// A later poll can already have superseded the snapshot that queued this listener on the UI thread.
		final HallState state = this.manager.state();
		if (this.submittedDraft && (!state.active()
				|| (state.status() == HallStatus.ONLINE && state.invite().hasRoomIdentity()))) {
			clearDrafts();
		}
		// Keep the page in place as live measurements arrive; only rows, status text and action availability change.
		final String signature = signature(state);
		if (signature.equals(this.shownSignature)) {
			if (state.active()) {
				refreshActive(state);
			}
			return;
		}
		this.shownSignature = signature;
		clearViews();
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
		final HallInvite invite = state.invite();
		return state.active() + "|" + this.joining + "|" + (invite == null ? ""
				: invite.hallId() + "|" + invite.displayId() + "|" + invite.node() + "|" + invite.lobbyName());
	}

	private void refreshActive(final HallState state) {
		final boolean canEnter = RoomActions.canEnterLan(state);
		final boolean canForward = new KxFeatures(this.activity).enabled(KxFeatures.Item.INVITE) && invitationToForward(state) != null;
		this.enterButton.setEnabled(canEnter);
		this.copyButton.setEnabled(canForward);
		this.shareButton.setEnabled(canForward);
		final HallStatus status = state.status() == HallStatus.ONLINE && !canEnter ? HallStatus.CONNECTING : state.status();
		this.statusLine.setText(statusText(status));
		this.statusLine.setTextColor(statusColor(status));
		final String note = noteText(state);
		this.noteLine.setText(note);
		this.noteLine.setTextColor(YELLOW);
		this.noteLine.setVisibility(note.isEmpty() ? View.GONE : View.VISIBLE);
		this.modeLine.setText(HallQualityText.mode(this.manager));
		final String game = KxFeatures.quality(this.activity) ? HallQualityText.game() : "";
		this.gameLine.setText(game);
		this.gameLine.setVisibility(game.isEmpty() ? View.GONE : View.VISIBLE);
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

	private void clearDrafts() {
		this.submittedDraft = false;
		this.customJoinNode = null;
		this.createDraft.clear();
		this.joinDraft.clear();
	}

	private static final class FormDraft {
		private String text = "";
		private String password = "";

		void clear() {
			this.text = "";
			this.password = "";
		}

		void bind(final EditText field, final EditText passwordField) {
			field.setText(this.text);
			passwordField.setText(this.password);
			field.setSelection(field.length());
			passwordField.setSelection(passwordField.length());
			afterTextChanged(field, () -> this.text = field.getText().toString());
			afterTextChanged(passwordField, () -> this.password = passwordField.getText().toString());
		}
	}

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
		float formY = switchY + switchH + (t ? 40 : 14);
		final LauncherKit.GlueButton connection = button(LauncherText.get("hall_connection_settings"), switchH,
				t ? 28 : 18, v -> showConnectionSettings());
		place(panel, connection, panelW - frame - (t ? 420 : 290), switchY, t ? 420 : 290, switchH);
		if (!HallManager.supported()) {
			final TextView problem = lines(LauncherText.get("hall_engine_missing"), t ? 26 : 15, RED, 2);
			place(panel, problem, frame, formY, panelW - (2 * frame), -1);
			formY += t ? 88 : 48;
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
		this.createNodeButton = button(HallManager.nodeLabel(selectedNode()), fieldH, t ? 30 : 18, this::chooseNode);
		place(panel, this.createNodeButton, frame, row, t ? 700 : panelW - (2 * frame), fieldH);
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
		this.createDraft.bind(name, password);

		final LauncherKit.GlueButton create = action(view, 2, LauncherText.get("hall_create"), v -> {
			if (!HallManager.supported()) {
				return;
			}
			final String chosenNode = selectedNode();
			final String hallName = name.getText().toString();
			final String hallPassword = password.getText().toString();
			withVpn(() -> {
				final String error = this.manager.create(chosenNode, hallName, hallPassword);
				if (error == null) {
					this.submittedDraft = true;
				}
				else {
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
		// Keep the legacy paste limit, not a four-character input filter: old invitations may contain line breaks.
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

		this.joinDraft.bind(invite, password);
		final LauncherKit.GlueButton join = action(view, 2, LauncherText.get("hall_join"), v -> {
			if (!HallManager.supported()) {
				return;
			}
			final String text = invite.getText().toString().trim();
			final String hallPassword = password.getText().toString();
			if (HallRoomCode.needsCustomNode(text)) {
				// Ask explicitly, without adding a permanent row to the phone form or guessing a public node.
				final String last = this.customJoinNode == null ? selectedNode() : this.customJoinNode;
				showCustomNodeDialog(HallConnectionSettings.builtInNodes().contains(last) ? "" : last, true, node -> {
					this.customJoinNode = node;
					join(text, node, hallPassword, problem);
				});
			}
			else {
				join(text, null, hallPassword, problem);
			}
		});
		join.setEnabled(HallManager.supported());
		action(view, 0, glueLabel("BACK"), v -> this.activity.homePage.showHome());
	}

	private void join(final String text, final String chosenNode, final String password, final TextView problem) {
		final HallInvite decoded;
		try {
			decoded = RoomActions.decode(text, chosenNode);
		}
		catch (final HallInvite.InvalidInviteException e) {
			problem.setText(e.problem() == HallInvite.Problem.NODE && HallRoomCode.needsCustomNode(text)
					? LauncherText.get("hall_room_custom_node") : inviteProblem(e.problem().name()));
			return;
		}
		withVpn(() -> {
			final String error = this.manager.join(decoded, password);
			if (error == null) {
				this.submittedDraft = true;
			}
			problem.setText(error == null ? "" : inviteProblem(error));
		});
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
		final boolean roomCode = invite.roomCode() != null;
		final float headerY = t ? 34 : 8;
		final String title = invite.hasRoomIdentity() ? invite.lobbyName() : LauncherText.get("hall_title");
		place(left, text(title, t ? 44 : 24, this.activity.art.gold()), frame + 8, headerY,
				leftW - (2 * frame) - 16, -1);
		place(left, text(LauncherText.get(roomCode ? "hall_room_code" : "hall_hall_id") + " " + invite.displayId(),
				t ? 26 : 15, this.activity.art.text2()), frame + 8, headerY + (t ? 62 : 34), leftW - (2 * frame) - 16, -1);
		this.statusLine = text("", t ? 30 : 18, YELLOW);
		place(left, this.statusLine, frame + 8, headerY + (t ? 112 : 62), leftW - (2 * frame) - 16, -1);
		this.noteLine = lines("", t ? 24 : 14, YELLOW, 2);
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
		this.enterButton = button(LauncherText.get("hall_enter_lan"), buttonH, t ? 34 : 22, v -> {
			if (RoomActions.canEnterLan(this.manager.state())) {
				this.activity.lanPage.showLan();
			}
			else {
				render();
			}
		});
		this.enterButton.setTone(LauncherKit.GlueButton.TONE_CONFIRM);
		place(info, this.enterButton, frame, by, bw, buttonH);
		by += buttonH + buttonGap;
		final LauncherKit.GlueButton settings = button(LauncherText.get("hall_connection_settings"), buttonH,
				t ? 34 : 22, v -> showConnectionSettings());
		place(info, settings, frame, by, bw, buttonH);
		final LauncherKit.GlueButton leave = button(LauncherText.get("hall_leave"), buttonH, t ? 34 : 22,
				v -> confirmLeave());
		leave.setTone(LauncherKit.GlueButton.TONE_DANGER);
		place(info, leave, frame, h - frame - buttonH, bw, buttonH);

		action(view, 0, glueLabel("BACK"), v -> this.activity.homePage.showHome());
		this.copyButton = action(view, 1, LauncherText.get(roomCode ? "hall_room_copy" : "hall_copy"),
				v -> forwardInvitation(false));
		this.shareButton = action(view, 2, LauncherText.get(roomCode ? "hall_room_share" : "hall_share"),
				v -> forwardInvitation(true));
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
			if (KxFeatures.quality(this.activity)) texts.addView(lines(HallQualityText.detail(member), t ? 23 : 15, this.activity.art.text2(), 3));
			final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
					ViewGroup.LayoutParams.WRAP_CONTENT, 1);
			params.leftMargin = px(t ? 20 : 10);
			row.addView(texts, params);
			final String latency = KxFeatures.quality(this.activity) ? HallQualityText.latency(member) : "";
			if (!latency.isEmpty()) {
				final TextView ping = text(latency, t ? 25 : 17, HallQualityText.color(member));
				ping.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
				ping.setPadding(px(8), 0, 0, 0);
				row.addView(ping, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
						ViewGroup.LayoutParams.WRAP_CONTENT));
			}
			this.memberRows.addView(row, new LinearLayout.LayoutParams(MATCH, px(rowH)));
		}
		if (members.size() <= 1 && RoomActions.canEnterLan(state)) {
			final String key = state.invite().roomCode() == null ? "hall_waiting" : "hall_room_ready";
			final TextView waiting = lines(LauncherText.get(key), t ? 24 : 15, this.activity.art.text2(), 2);
			waiting.setPadding(px(10), px(8), px(10), 0);
			this.memberRows.addView(waiting, new LinearLayout.LayoutParams(MATCH,
					ViewGroup.LayoutParams.WRAP_CONTENT));
		}
	}

	private String invitationToForward(final HallState state) {
		return RoomActions.forwardable(state, this.manager.invitationCode());
	}

	private void forwardInvitation(final boolean share) {
		// A poll may have revoked the code since the buttons lit up. Never copy from the displayed ID or a saved record.
		final HallState state = this.manager.state();
		final String code = invitationToForward(state);
		if (code == null) {
			render();
			return;
		}
		final boolean room = state.invite().roomCode() != null;
		if (share) {
			final Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, code);
			try {
				this.activity.startActivity(Intent.createChooser(send, null));
			}
			catch (final ActivityNotFoundException | SecurityException e) {
				this.activity.dialogs.showMessage(LauncherText.get(room ? "hall_room_share" : "hall_share"),
						LauncherText.get("hall_share_unavailable"));
			}
		}
		else {
			final ClipboardManager clipboard = (ClipboardManager) this.activity.getSystemService(Context.CLIPBOARD_SERVICE);
			if (clipboard != null) {
				clipboard.setPrimaryClip(ClipData.newPlainText(LauncherText.get(room ? "hall_room_code" : "hall_title"), code));
				showNotice(LauncherText.get(room ? "hall_room_copied" : "hall_copied"));
			}
		}
	}

	/** The public join/forward boundary; a v2 persistence record is never an invitation from or to another app. */
	static final class RoomActions {
		static HallInvite decode(final String text, final String chosenNode) throws HallInvite.InvalidInviteException {
			if (HallRoomCode.isCode(text)) {
				return HallInvite.fromRoomCode(text, chosenNode);
			}
			// The general decoder can restore trusted v2 records; only the legacy decoder accepts public long invites.
			return HallInvite.decodeLegacy(text);
		}

		static boolean canEnterLan(final HallState state) {
			return state.active() && (state.invite().roomCode() == null
					|| (state.status() == HallStatus.ONLINE && state.invite().hasRoomIdentity()));
		}

		static String forwardable(final HallState state, final String code) {
			if (code == null || !canEnterLan(state)) {
				return null;
			}
			if (state.invite().roomCode() == null) {
				return code.startsWith(HallInvite.PREFIX) ? code : null;
			}
			return HallRoomCode.isCode(code) && code.equals(state.invite().displayId()) ? code : null;
		}
	}

	private void confirmLeave() {
		this.activity.dialogs.showQuestion(LauncherText.get("hall_leave_title"), LauncherText.get("hall_leave_text"),
				new CharSequence[] { glueLabel("CANCEL"), LauncherText.get("hall_leave") },
				new Runnable[] { null, () -> {
					clearDrafts();
					this.manager.leave();
					showHall();
				} });
	}

	// --------------------------------------------------------------- helpers

	/** The default, the named public nodes, and a way to type a custom relay. */
	private void chooseNode(final View anchor) {
		final List<String> nodes = HallConnectionSettings.builtInNodes();
		final String current = selectedNode();
		final String[] items = new String[nodes.size() + 1];
		for (int i = 0; i < nodes.size(); i++) {
			items[i] = HallManager.nodeLabel(nodes.get(i));
		}
		items[nodes.size()] = LauncherText.get("hall_node_custom");
		final int index = nodes.indexOf(current);
		this.activity.dialogs.showChoices(anchor, items, index < 0 ? nodes.size() : index,
				this.activity.board.tablet ? 30 : 18, null, null, choice -> {
					if (choice < nodes.size()) {
						selectNode(nodes.get(choice));
					}
					else {
						showCustomNodeDialog(current, false, this::selectNode);
					}
				});
	}

	private void showCustomNodeDialog(final String initialNode, final boolean forRoomCode, final Consumer<String> chosen) {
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
		final String help = LauncherText.get(forRoomCode ? "hall_room_custom_node" : "hall_node_help");
		place(box, lines(help, t ? 26 : 16, this.activity.art.text2(), 2), inset, t ? 100 : 62, w - (2 * inset), -1);
		final EditText field = nameField(t ? 32 : 21);
		field.setHint(LauncherText.get("hall_node_hint"));
		field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
		field.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(HallNode.MAX_LENGTH) });
		field.setText(initialNode);
		field.setSelection(field.length());
		place(box, field, inset, t ? 210 : 122, w - (2 * inset), t ? 96 : 64);
		final TextView problem = lines("", t ? 24 : 15, RED, 2);
		place(box, problem, inset, t ? 330 : 204, w - (2 * inset), -1);
		final float buttonH = t ? 112 : 80;
		final float buttonY = h - buttonH - (t ? 40 : 24);
		place(box, button(glueLabel("CANCEL"), buttonH, t ? 34 : 22, v -> this.activity.dialogs.closeDialog()),
				inset, buttonY, t ? 400 : 280, buttonH);
		final LauncherKit.GlueButton ok = button(glueLabel("OK", getString(R.string.game_ok)), buttonH,
				t ? 34 : 22, v -> {
					final String normalized;
					try {
						normalized = HallNode.normalize(field.getText().toString());
					}
					catch (final IllegalArgumentException e) {
						problem.setText(forRoomCode ? help : LauncherText.get("hall_bad_node"));
						return;
					}
					if (forRoomCode && HallConnectionSettings.builtInNodes().contains(normalized)) {
						problem.setText(help);
						return;
					}
					this.activity.dialogs.closeDialog();
					chosen.accept(normalized);
				});
		ok.setTone(LauncherKit.GlueButton.TONE_CONFIRM);
		place(box, ok, w - inset - (t ? 400 : 280), buttonY, t ? 400 : 280, buttonH);
		doneTaps(field, ok);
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
		if (state.invite().roomCode() != null && !state.invite().hasRoomIdentity() && state.status() != HallStatus.FAILED) {
			return LauncherText.get("hall_room_waiting");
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
