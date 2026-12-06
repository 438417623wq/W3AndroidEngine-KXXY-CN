package com.etheller.warsmash.android;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;

import net.warsmash.lan.transport.DefaultLanNetwork;
import net.warsmash.lan.transport.LanLog;

/**
 * LAN play on Android: the multicast lock for the game search, the Wi-Fi and CPU locks and the foreground service for
 * the length of a session, and the addresses of the networks the phone is on. A phone that is the hotspot has no
 * Network of its own for it, so the interfaces are read too: its access point interface is where the other players
 * are, and its broadcast address is where the search has to go.
 */
public final class AndroidLanNetwork extends DefaultLanNetwork {
	private static final String TAG = "WarsmashLan";
	private static final String[] MOBILE_DATA = { "rmnet", "ccmni", "pdp", "dummy", "v4-" };

	private final Context context;
	private final AtomicLong networkRevision = new AtomicLong();
	private ConnectivityManager.NetworkCallback networkCallback;
	private WifiManager.MulticastLock multicastLock;
	private WifiManager.WifiLock wifiLock;
	private PowerManager.WakeLock cpuLock;
	private int discoveryHolds;
	private int sessionHolds;

	public AndroidLanNetwork(final Context context) {
		this.context = context.getApplicationContext();
		LanLog.setSink((warning, message, error) -> {
			if (warning) {
				Log.w(TAG, message, error);
			}
			else {
				Log.i(TAG, message);
			}
		});
	}

	@Override
	protected boolean acceptInterface(final NetworkInterface ni) {
		return acceptsInterfaceName(ni.getName());
	}

	static boolean acceptsInterfaceName(final String interfaceName) {
		final String name = interfaceName.toLowerCase(Locale.ROOT);
		for (final String prefix : MOBILE_DATA) {
			if (name.startsWith(prefix)) {
				return false;
			}
		}
		return true;
	}

	@Override
	protected boolean acceptLocalAddress(final InetAddress address) {
		return acceptsAddress(address);
	}

	static boolean acceptsAddress(final InetAddress address) {
		// Astral uses 100.100.100.x by default, which Java does not consider site-local.
		if (!(address instanceof Inet4Address)) {
			return false;
		}
		final byte[] bytes = address.getAddress();
		final int second = bytes[1] & 0xFF;
		return address.isSiteLocalAddress() || ((bytes[0] & 0xFF) == 100 && second >= 64 && second <= 127);
	}

	@Override
	public long revision() {
		return this.networkRevision.get();
	}

	@Override
	public List<InetAddress> localAddresses() {
		final List<InetAddress> result = new ArrayList<InetAddress>();
		for (final LinkAddress link : linkAddresses()) {
			if (acceptLocalAddress(link.getAddress()) && !result.contains(link.getAddress())) {
				result.add(link.getAddress());
			}
		}
		for (final InetAddress address : super.localAddresses()) {
			if (!result.contains(address)) {
				result.add(address);
			}
		}
		return result;
	}

	@Override
	public List<InetAddress> broadcastAddresses() {
		final List<InetAddress> result = super.broadcastAddresses();
		for (final LinkAddress link : linkAddresses()) {
			final InetAddress broadcast = broadcastOf(link.getAddress(), link.getPrefixLength());
			if ((broadcast != null) && !result.contains(broadcast)) {
				result.add(broadcast);
			}
		}
		return result;
	}

	/** VPN addresses come first in the host's address display. */
	@SuppressWarnings("deprecation")
	private List<LinkAddress> linkAddresses() {
		final List<LinkAddress> result = new ArrayList<LinkAddress>();
		final List<LinkAddress> physical = new ArrayList<LinkAddress>();
		try {
			final ConnectivityManager manager = this.context.getSystemService(ConnectivityManager.class);
			for (final Network network : manager.getAllNetworks()) {
				final NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
				final LinkProperties properties = manager.getLinkProperties(network);
				if ((capabilities == null) || (properties == null)
						|| !(capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
								|| capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
								|| capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN))) {
					continue;
				}
				for (final LinkAddress link : properties.getLinkAddresses()) {
					if (link.getAddress() instanceof Inet4Address) {
						if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
							result.add(link);
						}
						else {
							physical.add(link);
						}
					}
				}
			}
		}
		catch (final RuntimeException e) {
			Log.w(TAG, "Cannot read the networks", e);
		}
		result.addAll(physical);
		return result;
	}

	private void monitorNetworks() {
		if (this.networkCallback != null) {
			return;
		}
		final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
			private final Map<Network, boolean[]> transports = new HashMap<>();

			@Override
			public void onAvailable(final Network network) {
				networkRevision.incrementAndGet();
			}

			@Override
			public void onLost(final Network network) {
				this.transports.remove(network);
				networkRevision.incrementAndGet();
			}

			@Override
			public void onLinkPropertiesChanged(final Network network, final LinkProperties properties) {
				networkRevision.incrementAndGet();
			}

			@Override
			public void onCapabilitiesChanged(final Network network, final NetworkCapabilities capabilities) {
				final boolean[] updated = { capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
						capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
						capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
						capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) };
				final boolean[] previous = this.transports.put(network, updated);
				if (!Arrays.equals(previous, updated)) {
					networkRevision.incrementAndGet();
				}
			}
		};
		try {
			// Include VPNs and networks without internet validation, such as a local hotspot.
			this.context.getSystemService(ConnectivityManager.class)
					.registerNetworkCallback(discoveryRequest(), callback);
			this.networkCallback = callback;
			this.networkRevision.incrementAndGet();
		}
		catch (final RuntimeException e) {
			Log.w(TAG, "Cannot monitor network changes", e);
		}
	}

	static NetworkRequest discoveryRequest() {
		final NetworkRequest.Builder builder = new NetworkRequest.Builder();
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
			builder.clearCapabilities();
		}
		else {
			// These are the builder's defaults on API 26-29. Include restricted networks and VPNs too.
			builder.removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
					.removeCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED)
					.removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN);
		}
		return builder.build();
	}

	private void stopMonitoringNetworks() {
		if (this.discoveryHolds != 0 || this.sessionHolds != 0 || this.networkCallback == null) {
			return;
		}
		try {
			this.context.getSystemService(ConnectivityManager.class).unregisterNetworkCallback(this.networkCallback);
		}
		catch (final RuntimeException e) {
			Log.w(TAG, "Cannot stop monitoring network changes", e);
		}
		this.networkCallback = null;
	}

	@Override
	public synchronized void acquireDiscoveryLock() {
		if (this.discoveryHolds++ == 0) {
			monitorNetworks();
			try {
				final WifiManager wifi = this.context.getSystemService(WifiManager.class);
				this.multicastLock = wifi.createMulticastLock("warsmash:lan-search");
				this.multicastLock.setReferenceCounted(false);
				this.multicastLock.acquire();
			}
			catch (final RuntimeException e) {
				Log.w(TAG, "Cannot take the multicast lock", e);
			}
		}
	}

	@Override
	public synchronized void releaseDiscoveryLock() {
		if ((this.discoveryHolds > 0) && (--this.discoveryHolds == 0)) {
			if (this.multicastLock != null && this.multicastLock.isHeld()) {
				this.multicastLock.release();
			}
			this.multicastLock = null;
			stopMonitoringNetworks();
		}
	}

	@SuppressWarnings("deprecation")
	@Override
	public synchronized void acquireSessionLock() {
		if (this.sessionHolds++ > 0) {
			return;
		}
		monitorNetworks();
		try {
			// Low latency counts only while the app is on the screen; the lock is the best the system offers there.
			final int mode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? WifiManager.WIFI_MODE_FULL_LOW_LATENCY
					: WifiManager.WIFI_MODE_FULL_HIGH_PERF;
			this.wifiLock = this.context.getSystemService(WifiManager.class).createWifiLock(mode, "warsmash:lan-game");
			this.wifiLock.setReferenceCounted(false);
			this.wifiLock.acquire();
			this.cpuLock = this.context.getSystemService(PowerManager.class)
					.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "warsmash:lan-game");
			this.cpuLock.setReferenceCounted(false);
			this.cpuLock.acquire();
		}
		catch (final RuntimeException e) {
			Log.w(TAG, "Cannot take the Wi-Fi or CPU lock", e);
		}
		try {
			LanSessionService.start(this.context);
		}
		catch (final RuntimeException e) {
			// Android 12+ refuses it when the app is not on the screen; the game still plays.
			Log.w(TAG, "Cannot start the session service", e);
		}
	}

	@Override
	public synchronized void releaseSessionLock() {
		if ((this.sessionHolds == 0) || (--this.sessionHolds > 0)) {
			return;
		}
		if ((this.wifiLock != null) && this.wifiLock.isHeld()) {
			this.wifiLock.release();
		}
		if ((this.cpuLock != null) && this.cpuLock.isHeld()) {
			this.cpuLock.release();
		}
		this.wifiLock = null;
		this.cpuLock = null;
		stopMonitoringNetworks();
		LanSessionService.stop(this.context);
	}
}
