package com.etheller.warsmash.android.hall;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.etheller.warsmash.android.tunnel.HallTunnel;
import com.etheller.warsmash.android.tunnel.HallTunnelLink;
import com.etheller.warsmash.lan.hall.HallAdmission;
import com.etheller.warsmash.lan.hall.HallInvite;
import com.etheller.warsmash.lan.hall.HallMember;
import com.etheller.warsmash.lan.hall.HallNetworkInfo;
import com.etheller.warsmash.lan.hall.HallPeerProbe;
import com.etheller.warsmash.lan.hall.HallRoomCode;
import com.etheller.warsmash.lan.hall.HallRoomPresence;
import com.etheller.warsmash.lan.hall.HallState;
import com.etheller.warsmash.lan.hall.HallStatus;
import com.etheller.warsmash.launcher.LauncherText;

/**
 * The hall this phone is in: it creates or joins one, keeps the tunnel up, reads who else is on it and survives the
 * launcher and the game being covered or remade. One hall at a time; leaving is the only thing that stops it.
 * <p>
 * The manager works on a thread of its own because the tunnel calls block, and hands states to the screen's thread.
 * What it saves is the invitation and the network secret, never a password: a reconnect after the app restarts needs no
 * password prompt.
 */
public final class HallManager implements HallTunnelLink.Listener {
	private static final String TAG = "HallManager";
	private static final String PREFS = "hall";
	private static final String KEY_INVITE = "invite";
	private static final String KEY_SECRET = "secret";
	private static final String KEY_NAME = "player";
	private static final String KEY_IDENTITY = "identity";
	private static final String KEY_LOW_LATENCY = "lowLatency";
	private static final int MAX_FAST_LOSS_PERCENT = 5;
	private static final int MAX_FAST_JITTER_MS = 30;
	private static final int MAX_FAST_P95_MS = 150;
	private static final long POLL_MS = 1000;
	/** The shared node every hall uses unless the player names another. */
	public static final String DEFAULT_NODE = HallRoomCode.builtInNode(0);

	/** A relay node offered by name, so a player need not type its address (or its port) into the hall page. */
	public static final class NodePreset {
		/** The resource name of the node's name in the launcher's language. */
		public final String labelKey;
		public final String address;

		NodePreset(final String labelKey, final String address) {
			this.labelKey = labelKey;
			this.address = address;
		}
	}

	/**
	 * The nodes MCTier's Android client ships with, which players of its halls already know. The public EasyTier node
	 * stays the default; these are offered by name beside it and a custom address can still be typed.
	 */
	private static final NodePreset[] PRESETS = {
			new NodePreset("hall_node_weiai", HallRoomCode.builtInNode(1)),
			new NodePreset("hall_node_haibo_cn", HallRoomCode.builtInNode(2)),
			new NodePreset("hall_node_haibo_us", HallRoomCode.builtInNode(3)) };

	public static java.util.List<NodePreset> presetNodes() {
		return java.util.Arrays.asList(PRESETS);
	}

	/** What the screen hears: the hall changed. */
	public interface Listener {
		void onHallChanged(HallState state);
	}

	private static volatile HallManager instance;

	private final Context context;
	private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
		final Thread thread = new Thread(runnable, "hall-tunnel");
		thread.setDaemon(true);
		return thread;
	});
	private final Handler main = new Handler(Looper.getMainLooper());
	private final java.util.concurrent.CopyOnWriteArrayList<Listener> listeners = new java.util.concurrent.CopyOnWriteArrayList<>();
	private volatile HallState state = HallState.IDLE;
	private HallTunnel tunnel;
	private HallPeerProbe peerProbe;
	private HallAdmission admission;
	private volatile boolean lowLatency;
	/** Captured on begin/restore so a running hall never changes its tunnel policy. */
	private boolean activeLowLatency;
	private String playerName = "";
	private String identity = "";
	/** The secret of the hall joined: a password's derivation, or the key an open hall carries. */
	private volatile String secret;
	private volatile boolean starting;
	private volatile long generation;
	private boolean failedPermanently;
	private int absentPolls;
	private int failedPolls;
	/** A hall that was told to stay: the game or the launcher may end and the tunnel keeps going. */
	private boolean keepAlive;

	private HallManager(final Context context) {
		this.context = context.getApplicationContext();
		this.lowLatency = preferences().getBoolean(KEY_LOW_LATENCY, false);
	}

	public static HallManager get(final Context context) {
		HallManager current = instance;
		if (current == null) {
			synchronized (HallManager.class) {
				current = instance;
				if (current == null) {
					current = new HallManager(context);
					instance = current;
				}
			}
		}
		return current;
	}

	/** Adds a listener; the page adds and removes its own, the launcher keeps one while it lives. */
	public void addListener(final Listener next) {
		if (next != null) {
			this.listeners.addIfAbsent(next);
		}
	}

	public void removeListener(final Listener next) {
		this.listeners.remove(next);
	}

	public HallState state() {
		return this.state;
	}

	/** Persisted preference for the next join. A running hall keeps its captured policy. */
	public boolean isLowLatency() {
		return this.lowLatency;
	}

	/** Returns false while in a hall (including reconnecting/failed); never restarts an active TUN. */
	public synchronized boolean setLowLatency(final boolean enabled) {
		if (this.starting || this.state.active() || com.etheller.warsmash.lan.LanSessions.current() != null) {
			return false;
		}
		this.lowLatency = enabled;
		preferences().edit().putBoolean(KEY_LOW_LATENCY, enabled).apply();
		return true;
	}

	/** Unknown metrics permit the requested mode; known adverse end-to-end samples veto fast turns. */
	public boolean isLowLatencyRecommended() {
		for (final HallMember member : this.state.members()) {
			if (!member.self() && member.measurementFresh()
					&& (member.measuredLossPercent() > MAX_FAST_LOSS_PERCENT
							|| member.measuredJitterMs() > MAX_FAST_JITTER_MS
							|| member.measuredP95Ms() > MAX_FAST_P95_MS)) {
				return false;
			}
		}
		return true;
	}

	/** The name this phone joins halls as; the LAN pages' profile name. */
	public void setPlayerName(final String name) {
		this.playerName = name == null ? "" : name.trim();
	}

	/** The system's permission to make a VPN; null means it was granted before. */
	public Intent prepareVpn() {
		return HallTunnel.prepareIntent(this.context);
	}

	public static boolean supported() {
		return HallTunnel.supported();
	}

	/** The node's name for people: the shared default and the presets go by a name rather than their address. */
	public static String nodeLabel(final String node) {
		if (DEFAULT_NODE.equals(node)) {
			return com.etheller.warsmash.launcher.LauncherText.get("hall_node_default");
		}
		for (final NodePreset preset : PRESETS) {
			if (preset.address.equals(node)) {
				return com.etheller.warsmash.launcher.LauncherText.get(preset.labelKey);
			}
		}
		return node;
	}

	// ------------------------------------------------------------------- actions

	/**
	 * Starts a new hall on a node with a name and an optional password.
	 *
	 * @return null when it started, else why it could not
	 */
	public String create(final String node, final String lobbyName, final String password) {
		try {
			final HallInvite invite = HallInvite.createShort(node, lobbyName, password);
			begin(invite, invite.networkSecret(password));
			return null;
		}
		catch (final HallInvite.InvalidInviteException e) {
			return e.problem().name();
		}
	}

	/**
	 * Joins a hall a friend invited this phone to; the password is only needed for a locked one.
	 *
	 * @return null when it started, else why it could not
	 */
	public String join(final HallInvite invite, final String password) {
		try {
			begin(invite, invite.networkSecret(password));
			return null;
		}
		catch (final IllegalArgumentException e) {
			// A locked invitation with no password never starts a network: the form asks again.
			return "PASSWORD";
		}
	}

	private synchronized void begin(final HallInvite invite, final String networkSecret) {
		if (!com.etheller.warsmash.android.KxFeatures.hall(this.context)) return;
		if (this.starting) {
			return;
		}
		this.generation++;
		closePeerProbe();
		this.activeLowLatency = this.lowLatency;
		this.starting = true;
		this.secret = networkSecret;
		this.failedPermanently = false;
		this.absentPolls = 0;
		this.keepAlive = false;
		this.admission = invite.roomCode() == null ? null : new HallAdmission(invite);
		if (this.admission == null) {
			save(invite, networkSecret);
		}
		else {
			// A guessed code or a creator who finds an occupied number must not survive as a saved hall.
			clearSaved();
		}
		publishState(new HallState(HallStatus.CONNECTING, invite, selfName(), "", new ArrayList<>(), null));
		HallTunnelLink.listen(this);
		startTunnel(invite);
	}

	private void startTunnel(final HallInvite invite) {
		closePeerProbe();
		final long expectedGeneration = this.generation;
		final boolean lowLatencyForJoin = this.activeLowLatency;
		final String networkSecret = this.secret;
		this.worker.execute(() -> {
			synchronized (this) {
				if (expectedGeneration != this.generation || networkSecret == null) {
					return;
				}
				if (this.tunnel == null) {
					this.tunnel = new HallTunnel(this.context);
				}
				this.starting = true;
				publishState(new HallState(HallStatus.CONNECTING, invite, selfName(), "", new ArrayList<>(), null));
			}
			final String error = this.tunnel.start(invite, networkSecret, selfName(), lowLatencyForJoin);
			synchronized (this) {
				if (expectedGeneration == this.generation) {
					this.starting = false;
					if (error != null) {
						Log.w(TAG, error);
						this.failedPermanently = true;
						publishState(new HallState(HallStatus.FAILED, invite, selfName(), "", new ArrayList<>(), error));
					}
					else {
						pollSoon(300);
					}
					return;
				}
			}
			// Leave/rejoin superseded this start. Native work stays on this serial worker, outside the UI lock.
			this.tunnel.stop();
		});
	}

	/** Leaves the hall: the tunnel goes away and the saved invitation with it. */
	public synchronized void leave() {
		this.generation++;
		closePeerProbe();
		this.starting = false;
		this.failedPermanently = false;
		this.secret = null;
		this.admission = null;
		this.keepAlive = false;
		this.main.removeCallbacks(this.poll);
		clearSaved();
		publishState(HallState.IDLE);
		HallTunnelLink.listen(null);
		this.worker.execute(() -> {
			if (this.tunnel != null) {
				this.tunnel.stop();
			}
		});
	}

	/** Tries the same hall again after a failure, without a new invitation. */
	public synchronized void retry() {
		final HallState current = this.state;
		if ((current.invite() == null) || (this.secret == null) || this.starting) {
			return;
		}
		this.generation++;
		this.starting = true;
		this.failedPermanently = false;
		this.absentPolls = 0;
		HallTunnelLink.listen(this);
		publishState(current.withStatus(HallStatus.CONNECTING));
		startTunnel(current.invite());
	}

	/** Brings back the hall of the last run, if there was one. */
	public synchronized void restore() {
		if (!com.etheller.warsmash.android.KxFeatures.hall(this.context)) return;
		if (this.starting) {
			return;
		}
		if (this.state.active()) {
			if (this.admission != null && this.failedPermanently) {
				return;
			}
			// The process may have come back after the system stopped the tunnel's service: a hall whose
			// tunnel no longer runs is started again from the invitation it saved.
			this.worker.execute(() -> {
				if (this.starting || !this.state.active() || (this.secret == null)) {
					return;
				}
				final HallNetworkInfo.Report report = this.tunnel == null ? null : this.tunnel.read(selfName());
				if ((report == null) || !report.reported) {
					this.retry();
				}
			});
			return;
		}
		final SharedPreferences preferences = preferences();
		final String encoded = preferences.getString(KEY_INVITE, null);
		final String savedSecret = preferences.getString(KEY_SECRET, null);
		if ((encoded == null) || (savedSecret == null)) {
			return;
		}
		try {
			final HallInvite invite = HallInvite.decode(encoded);
			if (!invite.hasRoomIdentity()) {
				clearSaved();
				return;
			}
			this.admission = invite.roomCode() == null ? null : new HallAdmission(invite);
			this.generation++;
			this.activeLowLatency = this.lowLatency;
			this.playerName = preferences.getString(KEY_NAME, this.playerName);
			this.secret = savedSecret;
			this.starting = true;
			this.failedPermanently = false;
			this.absentPolls = 0;
			publishState(new HallState(HallStatus.CONNECTING, invite, selfName(), "", new ArrayList<>(), null));
			HallTunnelLink.listen(this);
			startTunnel(invite);
		}
		catch (final HallInvite.InvalidInviteException e) {
			clearSaved();
		}
	}

	/** The game or the launcher is going away: the hall stays up for the next one. */
	public void keepAlive() {
		this.keepAlive = true;
	}

	public boolean kept() {
		return this.keepAlive;
	}

	// -------------------------------------------------------------------- reads

	/** New rooms can be shared only after their identity has been confirmed on the tunnel. */
	public String invitationCode() {
		final HallState current = this.state;
		final HallInvite invite = current.invite();
		if (invite == null || (invite.roomCode() != null && current.status() != HallStatus.ONLINE)) {
			return null;
		}
		return invite.shareText();
	}

	/** The addresses of the other members, for the LAN search to ask directly. */
	public List<String> memberAddresses() {
		final List<String> addresses = new ArrayList<>();
		final HallState current = this.state;
		if (current.invite() != null && current.invite().roomCode() != null && current.status() != HallStatus.ONLINE) {
			return addresses;
		}
		for (final HallMember member : current.members()) {
			if (!member.self() && !member.address().isEmpty()) {
				addresses.add(member.address());
			}
		}
		return addresses;
	}

	// ------------------------------------------------------------------- polling

	private void pollSoon(final long delayMs) {
		this.main.removeCallbacks(this.poll);
		this.main.postDelayed(this.poll, delayMs);
	}

	private final Runnable poll = new Runnable() {
		@Override
		public void run() {
			// Ask again a second from now whatever this read finds, so a retry never stops the clock.
			HallManager.this.main.postDelayed(this, POLL_MS);
			final HallState current = HallManager.this.state;
			if (!current.active() || (HallManager.this.tunnel == null) || HallManager.this.starting) {
				return;
			}
			final long expectedGeneration = HallManager.this.generation;
			HallManager.this.worker.execute(() -> pollOnce(expectedGeneration));
		}
	};

	/** One read of the network, on the worker thread. */
	private void pollOnce(final long expectedGeneration) {
		if (expectedGeneration != this.generation || this.failedPermanently || this.starting || (this.tunnel == null) || (this.secret == null)) {
			return;
		}
		final HallNetworkInfo.Report report = this.tunnel.read(selfName());
		synchronized (this) {
			if (expectedGeneration != this.generation || this.secret == null || this.failedPermanently) { return; }
			applyReport(this.state.invite(), report);
		}
	}

	private void applyReport(final HallInvite invite, final HallNetworkInfo.Report report) {
		if (!report.reported) {
			closePeerProbe();
			// EasyTier no longer reports the instance (its service was stopped, say): start the hall again.
			this.absentPolls++;
			publishState(new HallState(HallStatus.CONNECTING, invite, selfName(), "", new ArrayList<>(), null));
			if (this.absentPolls >= 5) {
				this.absentPolls = 0;
				this.starting = true;
				publishState(new HallState(HallStatus.RECONNECTING, invite, selfName(), "", new ArrayList<>(),
						null));
				startTunnel(invite);
			}
			return;
		}
		this.absentPolls = 0;
		if (report.status == HallStatus.ONLINE) {
			this.failedPolls = 0;
			if (!this.tunnel.tunAttached()) {
				closePeerProbe();
				publishState(new HallState(HallStatus.CONNECTING, invite, selfName(), report.virtualIp,
						this.admission == null ? report.members : new ArrayList<>(), null));
				return;
			}
			if (this.peerProbe == null || !this.peerProbe.selfAddress().equals(report.virtualIp)) {
				closePeerProbe();
				this.peerProbe = new HallPeerProbe(report.virtualIp);
			}
			this.peerProbe.updateMembers(report.members);
			if (this.admission != null) {
				confirmShortRoom(report);
			}
			else {
				publishState(new HallState(HallStatus.ONLINE, invite, selfName(), report.virtualIp,
						this.peerProbe.measuredMembers(report.members), null));
			}
			return;
		}
		closePeerProbe();
		if (report.status == HallStatus.FAILED) {
			this.failedPolls++;
			if (this.failedPolls >= 3) {
				// The instance stopped inside EasyTier; start the same hall again.
				this.failedPolls = 0;
				this.starting = true;
				publishState(new HallState(HallStatus.RECONNECTING, invite, selfName(), "", report.members,
						report.error));
				startTunnel(invite);
			}
			return;
		}
		// Still connecting: EasyTier is finding the node.
		publishState(new HallState(HallStatus.CONNECTING, invite, selfName(), "", report.members, report.error));
	}

	/** A VPN address alone is not evidence that a four-digit invitation found its room. */
	private void confirmShortRoom(final HallNetworkInfo.Report report) {
		final List<HallRoomPresence.Claim> claims = this.peerProbe.roomClaims();
		final boolean wasReady = this.admission.ready();
		final HallAdmission.Result result = this.admission.observe(claims, SystemClock.elapsedRealtime());
		final HallInvite room = this.admission.invite();
		if (result == HallAdmission.Result.CONFLICT || result == HallAdmission.Result.NOT_FOUND) {
			this.failedPermanently = true;
			closePeerProbe();
			clearSaved();
			final String note = LauncherText.get(result == HallAdmission.Result.CONFLICT
					? "hall_room_conflict" : "hall_room_not_found");
			publishState(new HallState(HallStatus.FAILED, room, selfName(), "", new ArrayList<>(), note));
			final long failedGeneration = this.generation;
			this.worker.execute(() -> {
				if (failedGeneration == this.generation && this.tunnel != null) {
					this.tunnel.stop();
				}
			});
			return;
		}
		final List<HallMember> members = this.admission.members(report.members, claims);
		if (result == HallAdmission.Result.READY) {
			if (!wasReady) {
				save(room, this.secret);
				this.peerProbe.advertiseRoom(room.hallId(), room.lobbyName());
			}
			publishState(new HallState(HallStatus.ONLINE, room, selfName(), report.virtualIp,
					this.peerProbe.measuredMembers(members), null));
		}
		else {
			final String note = LauncherText.get(result == HallAdmission.Result.CHECKING
					? "hall_room_checking" : "hall_room_searching");
			publishState(new HallState(HallStatus.CONNECTING, room, selfName(), report.virtualIp, members, note));
		}
	}

	private synchronized void closePeerProbe() {
		if (this.admission != null) {
			this.admission.disconnected();
		}
		if (this.peerProbe != null) {
			this.peerProbe.close();
			this.peerProbe = null;
		}
	}

	// ------------------------------------------------------------------ callbacks

	@Override
	public synchronized void onRevoked() {
		closePeerProbe();
		final HallState current = this.state;
		if (!current.active()) {
			return;
		}
		this.failedPermanently = true;
		publishState(new HallState(HallStatus.FAILED, current.invite(), selfName(), "", current.members(),
				"The VPN permission was turned off"));
	}

	@Override
	public synchronized void onFailed(final String reason) {
		closePeerProbe();
		final HallState current = this.state;
		if (!current.active()) {
			return;
		}
		this.failedPermanently = true;
		publishState(new HallState(HallStatus.FAILED, current.invite(), selfName(), "", current.members(), reason));
	}

	// ------------------------------------------------------------------- storage

	private void publishState(final HallState next) {
		this.state = next;
		final List<Listener> current = new java.util.ArrayList<>(this.listeners);
		if (!current.isEmpty()) {
			this.main.post(() -> {
				for (final Listener listener : current) {
					listener.onHallChanged(next);
				}
			});
		}
	}

	private String selfName() {
		if (this.playerName.isEmpty()) {
			return "Player";
		}
		return this.playerName.length() > HallInvite.MAX_NAME ? this.playerName.substring(0, HallInvite.MAX_NAME)
				: this.playerName;
	}

	/** A random per-install name for the saved secret; it never leaves the device. */
	private synchronized String identity() {
		if (!this.identity.isEmpty()) {
			return this.identity;
		}
		final SharedPreferences preferences = preferences();
		String saved = preferences.getString(KEY_IDENTITY, null);
		if ((saved == null) || saved.isEmpty()) {
			final byte[] bytes = new byte[12];
			new SecureRandom().nextBytes(bytes);
			saved = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
			preferences.edit().putString(KEY_IDENTITY, saved).apply();
		}
		this.identity = saved;
		return saved;
	}

	private void save(final HallInvite invite, final String networkSecret) {
		preferences().edit().putString(KEY_INVITE, invite.encode()).putString(KEY_SECRET, networkSecret)
				.putString(KEY_NAME, selfName()).apply();
	}

	private void clearSaved() {
		preferences().edit().remove(KEY_INVITE).remove(KEY_SECRET).apply();
	}

	private SharedPreferences preferences() {
		return this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
	}
}
