package com.etheller.warsmash.android.tunnel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.util.Log;

import com.easytier.jni.EasyTierJNI;
import com.etheller.warsmash.android.R;
import com.etheller.warsmash.lan.hall.HallTunnelConfig;

/**
 * The VPN interface of a hall: a TUN device whose only route is the hall's subnet, handed to EasyTier so the game's
 * broadcasts and turns travel over the virtual network and nothing else on the phone does. The service runs while the
 * hall lives, so the tunnel survives the launcher or the game being covered by another app.
 */
public final class HallVpnService extends VpnService {
	private static final String TAG = "HallVpn";
	private static final String CHANNEL = "hall-tunnel";
	private static final int NOTIFICATION_ID = 6113;
	private static final String ACTION_START = "com.etheller.warsmash.android.hall.START";
	private static final String ACTION_STOP = "com.etheller.warsmash.android.hall.STOP";
	private static final String EXTRA_INSTANCE = "instance";
	private static final String EXTRA_ADDRESS = "address";
	private static final String EXTRA_ROUTE = "route";
	private static final String EXTRA_NAME = "name";

	private ParcelFileDescriptor tun;
	private boolean attached;
	private String instance;
	private PowerManager.WakeLock cpuLock;

	/** Starts the interface for a hall; the VPN permission must already be granted. */
	static void start(final Context context, final String instanceName, final String address, final String route,
			final String lobbyName) {
		final Intent intent = new Intent(context, HallVpnService.class).setAction(ACTION_START)
				.putExtra(EXTRA_INSTANCE, instanceName).putExtra(EXTRA_ADDRESS, address).putExtra(EXTRA_ROUTE, route)
				.putExtra(EXTRA_NAME, lobbyName);
		context.startForegroundService(intent);
	}

	static void stop(final Context context) {
		try {
			context.startService(new Intent(context, HallVpnService.class).setAction(ACTION_STOP));
		}
		catch (final RuntimeException e) {
			context.stopService(new Intent(context, HallVpnService.class));
		}
	}

	@Override
	public int onStartCommand(final Intent intent, final int flags, final int startId) {
		if ((intent == null) || ACTION_STOP.equals(intent.getAction())) {
			closeTunnel();
			stopSelf();
			return START_NOT_STICKY;
		}
		final String instanceName = intent.getStringExtra(EXTRA_INSTANCE);
		final String address = intent.getStringExtra(EXTRA_ADDRESS);
		final String route = intent.getStringExtra(EXTRA_ROUTE);
		if (!validInstance(instanceName) || !validIpv4Inet(address) || !validIpv4Inet(route)) {
			Log.w(TAG, "A hall VPN start request was refused");
			stopSelfResult(startId);
			return START_NOT_STICKY;
		}
		if (!startAsForeground(intent.getStringExtra(EXTRA_NAME))) {
			stopSelfResult(startId);
			return START_NOT_STICKY;
		}
		this.instance = instanceName;
		openTunnel(instanceName, address, route);
		return START_NOT_STICKY;
	}

	private void openTunnel(final String instanceName, final String address, final String route) {
		if (this.attached && (this.tun != null)) {
			return;
		}
		try {
			final int slash = address.indexOf('/');
			final String ip = slash < 0 ? address : address.substring(0, slash);
			final int prefix = slash < 0 ? 24 : Integer.parseInt(address.substring(slash + 1));
			final int routeSlash = route.indexOf('/');
			final String routeIp = routeSlash < 0 ? route : route.substring(0, routeSlash);
			final int routePrefix = routeSlash < 0 ? 24 : Integer.parseInt(route.substring(routeSlash + 1));
			final Builder builder = new Builder().setSession("Warsmash hall").setMtu(HallTunnelConfig.MTU).addAddress(ip, prefix)
					// Only the hall's subnet goes through the tunnel: the game's broadcasts are inside it, the
					// internet is not.
					.addRoute(routeIp, routePrefix);
			this.tun = builder.establish();
			if (this.tun == null) {
				throw new IllegalStateException("VpnService.Builder.establish returned null");
			}
			final int result = EasyTierJNI.setTunFd(instanceName, this.tun.getFd());
			if (result != 0) {
				throw new IllegalStateException("setTunFd failed: " + EasyTierJNI.getLastError());
			}
			this.attached = true;
			HallTunnelLink.attached(instanceName);
			acquireLocks();
		}
		catch (final RuntimeException e) {
			Log.e(TAG, "The hall's VPN interface cannot be made", e);
			HallTunnelLink.failed(String.valueOf(e.getMessage()));
			closeTunnel();
			stopSelf();
		}
	}

	private void acquireLocks() {
		try {
			this.cpuLock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
					"warsmash:hall");
			this.cpuLock.setReferenceCounted(false);
			this.cpuLock.acquire();
		}
		catch (final RuntimeException e) {
			// The tunnel still runs; only a sleeping phone may pause it.
			Log.w(TAG, "Cannot take the hall's CPU lock", e);
		}
	}

	private boolean startAsForeground(final String lobbyName) {
		try {
			final NotificationManager manager = getSystemService(NotificationManager.class);
			manager.createNotificationChannel(new NotificationChannel(CHANNEL, getString(R.string.hall_channel_name),
					NotificationManager.IMPORTANCE_LOW));
			final Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
			final PendingIntent tap = launch == null ? null
					: PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE);
			final Notification notification = new Notification.Builder(this, CHANNEL)
					.setSmallIcon(R.drawable.ic_lan).setContentTitle(getString(R.string.hall_notification_title))
					.setContentText(lobbyName == null || lobbyName.isEmpty() ? getString(R.string.hall_notification_text)
							: lobbyName)
					.setContentIntent(tap).setOngoing(true).setOnlyAlertOnce(true)
					.setCategory(Notification.CATEGORY_SERVICE).build();
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
				try {
					startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
				}
				catch (final RuntimeException e) {
					// A system that will not take a typed service still shows the notification without one.
					Log.w(TAG, "The hall service takes no special use type", e);
					startForeground(NOTIFICATION_ID, notification);
				}
			}
			else {
				startForeground(NOTIFICATION_ID, notification);
			}
			return true;
		}
		catch (final RuntimeException e) {
			Log.e(TAG, "The hall's notification cannot be shown", e);
			return false;
		}
	}

	@Override
	public void onDestroy() {
		closeTunnel();
		super.onDestroy();
	}

	@Override
	public void onRevoke() {
		// The player turned the VPN off in the system settings: the hall cannot go on without it.
		Log.w(TAG, "The VPN permission was revoked");
		HallTunnelLink.revoked();
		closeTunnel();
		stopSelf();
	}

	private void closeTunnel() {
		HallTunnelLink.detached(this.instance);
		if (this.attached && (this.instance != null)) {
			// The native instance must let go of the descriptor before the service closes it.
			EasyTierJNI.stopAllInstances();
		}
		this.attached = false;
		if (this.tun != null) {
			try {
				this.tun.close();
			}
			catch (final Exception e) {
				Log.w(TAG, "Closing the hall's interface", e);
			}
			this.tun = null;
		}
		if (this.cpuLock != null) {
			try {
				if (this.cpuLock.isHeld()) {
					this.cpuLock.release();
				}
			}
			catch (final RuntimeException e) {
				Log.w(TAG, "Releasing the hall's CPU lock", e);
			}
			this.cpuLock = null;
		}
	}

	private static boolean validInstance(final String value) {
		return (value != null) && value.matches("[A-Za-z0-9_.-]{1,64}");
	}

	/** A dotted address with an optional prefix of 1 to 32. */
	private static boolean validIpv4Inet(final String value) {
		if (value == null) {
			return false;
		}
		final String[] parts = value.split("/", -1);
		if (parts.length > 2) {
			return false;
		}
		final String[] octets = parts[0].split("\\.", -1);
		if (octets.length != 4) {
			return false;
		}
		for (final String octet : octets) {
			if (octet.isEmpty() || (octet.length() > 3) || !octet.chars().allMatch(Character::isDigit)) {
				return false;
			}
			if (Integer.parseInt(octet) > 255) {
				return false;
			}
		}
		if (parts.length == 2) {
			if (parts[1].isEmpty() || (parts[1].length() > 2) || !parts[1].chars().allMatch(Character::isDigit)) {
				return false;
			}
			final int prefix = Integer.parseInt(parts[1]);
			return (prefix >= 1) && (prefix <= 32);
		}
		return true;
	}
}
