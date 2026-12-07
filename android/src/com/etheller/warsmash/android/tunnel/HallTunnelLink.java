package com.etheller.warsmash.android.tunnel;

/**
 * Where the VPN service tells the hall manager what became of its interface. The service and the manager live in the
 * same process, so a plain static hook is enough; it is set for as long as a hall runs.
 */
public final class HallTunnelLink {
	public interface Listener {
		/** The player turned the VPN off in the system settings. */
		void onRevoked();

		/** The interface could not be made; the tunnel is gone. */
		void onFailed(String reason);
	}

	private static volatile Listener listener;
	private static volatile String attachedInstance;

	/** True only after the service has established TUN and native setTunFd succeeded. */
	public static boolean isAttached(final String instance) {
		return instance != null && instance.equals(attachedInstance);
	}

	static void attached(final String instance) {
		attachedInstance = instance;
	}

	static void detached(final String instance) {
		if (instance != null && instance.equals(attachedInstance)) {
			attachedInstance = null;
		}
	}

	private HallTunnelLink() {
	}

	public static void listen(final Listener next) {
		listener = next;
	}
	static void revoked() {
		final Listener current = listener;
		if (current != null) {
			current.onRevoked();
		}
	}

	static void failed(final String reason) {
		final Listener current = listener;
		if (current != null) {
			current.onFailed(reason);
		}
	}
}
