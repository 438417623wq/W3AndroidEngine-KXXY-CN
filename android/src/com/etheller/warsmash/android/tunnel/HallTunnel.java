package com.etheller.warsmash.android.tunnel;

import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import android.util.Log;

import com.easytier.jni.EasyTierJNI;
import com.etheller.warsmash.lan.hall.HallInvite;
import com.etheller.warsmash.lan.hall.HallNetworkInfo;
import com.etheller.warsmash.lan.hall.HallStatus;
import com.etheller.warsmash.lan.hall.HallTunnelConfig;

/**
 * The EasyTier side of a hall: it writes the network's configuration, starts the native instance, waits for the address
 * EasyTier's DHCP gives this phone, then has the VPN interface made with that address and hands its descriptor to the
 * tunnel. Every method here does blocking work and must be called away from the screen's thread; the hall manager owns
 * when.
 */
public final class HallTunnel {
	private static final String TAG = "HallTunnel";
	/** How long the tunnel may take to be given an address before the start is called a failure. */
	private static final long ADDRESS_TIMEOUT_MS = 25000;

	private final Context context;
	private String instance;

	public HallTunnel(final Context context) {
		this.context = context.getApplicationContext();
	}

	/** The system asks this app for the VPN permission before a tunnel can be made; null when it was granted. */
	public static Intent prepareIntent(final Context context) {
		return VpnService.prepare(context);
	}

	public static boolean supported() {
		return EasyTierJNI.available();
	}

	public static String unsupportedReason() {
		return EasyTierJNI.available() ? null : EasyTierJNI.loadError();
	}

	/**
	 * Starts the hall's virtual network and waits until it has an address, then builds the VPN interface around that
	 * address.
	 *
	 * @return null when the tunnel runs, else what went wrong
	 */
	public String start(final HallInvite invite, final String secret, final String hostname) {
		return start(invite, secret, hostname, false);
	}

	/** Applied only when joining/rejoining, never as an in-place change to an active TUN. */
	public String start(final HallInvite invite, final String secret, final String hostname, final boolean lowLatency) {
		if (!EasyTierJNI.available()) {
			return "EasyTier is not available on this device";
		}
		try {
			stop();
			final String instanceName = HallTunnelConfig.instanceName(invite.hallId());
			final String config = HallTunnelConfig.build(instanceName, invite, secret, hostname, lowLatency);
			Log.i(TAG, "Starting " + instanceName + " on " + invite.node());
			String error = runConfig(config);
			if (error != null && lowLatency) {
				// Older/custom cores may reject the preference. Keep the original TCP relay URI and retry baseline.
				EasyTierJNI.stopAllInstances();
				Log.w(TAG, "UDP preference unavailable; using the baseline tunnel configuration");
				error = runConfig(HallTunnelConfig.build(instanceName, invite, secret, hostname));
			}
			if (error != null) {
				EasyTierJNI.stopAllInstances();
				return error;
			}
			this.instance = instanceName;
			// The interface is built only once EasyTier knows the address it must carry.
			final HallNetworkInfo.Report report = awaitAddress(hostname);
			if ((report.virtualIp == null) || (report.status != HallStatus.ONLINE)) {
				stop();
				return report.error == null ? "The hall did not give this phone an address" : report.error;
			}
			HallVpnService.start(this.context, instanceName, report.virtualIp + "/" + HallTunnelConfig.PREFIX,
					HallTunnelConfig.SUBNET, invite.lobbyName());
			return null;
		}
		catch (final RuntimeException e) {
			// A background start the system refuses, or a native call that fails: the hall reports it and can retry.
			Log.e(TAG, "The hall's tunnel cannot start", e);
			stop();
			return "The hall cannot start: " + e.getMessage();
		}
	}

	private static String runConfig(final String config) {
		if (EasyTierJNI.parseConfig(config) != 0) {
			return "The tunnel configuration was refused: " + EasyTierJNI.getLastError();
		}
		if (EasyTierJNI.runNetworkInstance(config) != 0) {
			return "The tunnel cannot start: " + EasyTierJNI.getLastError();
		}
		return null;
	}

	private HallNetworkInfo.Report awaitAddress(final String selfName) {
		HallNetworkInfo.Report report = read(selfName);
		final long deadline = System.currentTimeMillis() + ADDRESS_TIMEOUT_MS;
		while ((report.status != HallStatus.ONLINE) && (System.currentTimeMillis() < deadline)) {
			if (report.status == HallStatus.FAILED) {
				return report;
			}
			try {
				Thread.sleep(400);
			}
			catch (final InterruptedException e) {
				Thread.currentThread().interrupt();
				return report;
			}
			report = read(selfName);
		}
		return report;
	}

	/** What the network reports now; its status tells whether this phone is on it. */
	public HallNetworkInfo.Report read(final String selfName) {
		if (this.instance == null) {
			return HallNetworkInfo.read(null, "", selfName);
		}
		try {
			final String json = EasyTierJNI.collectNetworkInfos(20);
			return HallNetworkInfo.read(json, this.instance, selfName);
		}
		catch (final RuntimeException e) {
			Log.w(TAG, "EasyTier cannot report the hall's network", e);
			return HallNetworkInfo.read(null, this.instance, selfName);
		}
	}

	/** Stops the native instance and the interface; safe to call when nothing runs. */
	public void stop() {
		if (this.instance != null) {
			HallTunnelLink.detached(this.instance);
			EasyTierJNI.stopAllInstances();
			this.instance = null;
		}
		HallVpnService.stop(this.context);
	}

	public boolean running() {
		return this.instance != null;
	}

	public boolean tunAttached() {
		return HallTunnelLink.isAttached(this.instance);
	}

	/** The interface was closed by the system or the player; the hall cannot go on. */
	static void revoked(final Context context) {
		HallTunnelLink.revoked();
	}

	/** The interface could not be made. */
	static void failed(final Context context, final String reason) {
		HallTunnelLink.failed(reason);
	}
}
