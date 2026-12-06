package com.etheller.warsmash.android;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.InetAddress;

import org.junit.Test;

public class AndroidLanNetworkTest {
	@Test
	public void vpnInterfacesAreAvailableOverMobileData() {
		assertTrue(AndroidLanNetwork.acceptsInterfaceName("tun0"));
		assertTrue(AndroidLanNetwork.acceptsInterfaceName("TUN1"));
		assertTrue(AndroidLanNetwork.acceptsInterfaceName("ipsec0"));
		assertTrue(AndroidLanNetwork.acceptsInterfaceName("wlan0"));
		assertTrue(AndroidLanNetwork.acceptsInterfaceName("ap0"));
		assertFalse(AndroidLanNetwork.acceptsInterfaceName("rmnet_data0"));
		assertFalse(AndroidLanNetwork.acceptsInterfaceName("ccmni0"));
		assertFalse(AndroidLanNetwork.acceptsInterfaceName("pdp0"));
		assertFalse(AndroidLanNetwork.acceptsInterfaceName("v4-rmnet_data0"));
	}

	@Test
	public void astralAndCustomVpnAddressesAreAccepted() throws Exception {
		for (final String address : new String[] { "100.100.100.1", "100.64.0.2", "10.42.0.3", "172.20.0.4",
				"192.168.1.5" }) {
			assertTrue(address, AndroidLanNetwork.acceptsAddress(InetAddress.getByName(address)));
		}
	}

	@Test
	public void unusableLocalAddressesAreRejected() throws Exception {
		for (final String address : new String[] { "0.0.0.0", "0.1.2.3", "127.0.0.1", "169.254.1.1",
				"224.0.0.1", "255.255.255.255", "100.63.255.255", "100.128.0.1", "8.8.8.8", "::1", "fd00::1" }) {
			assertFalse(address, AndroidLanNetwork.acceptsAddress(InetAddress.getByName(address)));
		}
	}
}
