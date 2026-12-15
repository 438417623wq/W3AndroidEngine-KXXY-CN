package com.etheller.warsmash.android;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.InetAddress;

import org.junit.Test;
import net.warsmash.lan.transport.LanAddressFilter;

public class AndroidLanNetworkTest {
	@Test
	public void vpnInterfacesAreAvailableOverMobileData() {
		for (final String name : new String[] {"tun0", "TUN1", "ipsec0", "wlan0", "ap0"}) {
			assertFalse(name, LanAddressFilter.isMobileData(name));
		}
		for (final String name : new String[] {"rmnet_data0", "ccmni0", "pdp0", "v4-rmnet_data0"}) {
			assertTrue(name, LanAddressFilter.isMobileData(name));
		}
	}

	@Test
	public void astralAndCustomVpnAddressesAreAccepted() throws Exception {
		for (final String address : new String[] { "100.100.100.1", "100.64.0.2", "10.42.0.3", "172.20.0.4",
				"192.168.1.5" }) {
			assertTrue(address, LanAddressFilter.isLanAddress("tun0", InetAddress.getByName(address)));
		}
	}

	@Test
	public void unusableLocalAddressesAreRejected() throws Exception {
		for (final String address : new String[] { "0.0.0.0", "0.1.2.3", "127.0.0.1", "169.254.1.1",
				"224.0.0.1", "255.255.255.255", "100.63.255.255", "100.128.0.1", "8.8.8.8", "::1", "fd00::1" }) {
			assertFalse(address, LanAddressFilter.isLanAddress("wlan0", InetAddress.getByName(address)));
		}
	}
}
