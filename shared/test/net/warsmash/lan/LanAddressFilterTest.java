package net.warsmash.lan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;

import org.junit.jupiter.api.Test;

import net.warsmash.lan.transport.DefaultLanNetwork;
import net.warsmash.lan.transport.LanAddressFilter;

class LanAddressFilterTest {
	private static InetAddress ip(final int a, final int b, final int c, final int d) throws Exception {
		return InetAddress.getByAddress(new byte[] { (byte) a, (byte) b, (byte) c, (byte) d });
	}

	@Test
	void overlayInterfacesAreAcceptedAndMobileDataIsNot() {
		assertTrue(LanAddressFilter.isOverlay("tun0"));
		assertTrue(LanAddressFilter.isOverlay("TUN1"));
		assertTrue(LanAddressFilter.isOverlay("wg0"));
		assertTrue(LanAddressFilter.isOverlay("ipsec0"));
		assertFalse(LanAddressFilter.isMobileData("ipsec0"));
		assertTrue(LanAddressFilter.isOverlay("tailscale0"));
		assertFalse(LanAddressFilter.isOverlay("wlan0"));
		assertFalse(LanAddressFilter.isOverlay("eth0"));
		assertFalse(LanAddressFilter.isMobileData("tun0"));
		assertFalse(LanAddressFilter.isMobileData("wlan0"));
		assertFalse(LanAddressFilter.isMobileData("eth0"));
		assertFalse(LanAddressFilter.isMobileData("ap0"));
		for (final String name : new String[] { "rmnet_data1", "ccmni0", "pdp0", "dummy0", "v4-rmnet" }) {
			assertTrue(LanAddressFilter.isMobileData(name), name);
		}
	}

	@Test
	void sharedAddressSpaceIsExactlyTheSlash10() throws Exception {
		assertTrue(LanAddressFilter.isCarrierGradeNat(ip(100, 64, 0, 1)));
		assertTrue(LanAddressFilter.isCarrierGradeNat(ip(100, 100, 7, 9)));
		assertTrue(LanAddressFilter.isCarrierGradeNat(ip(100, 127, 255, 255)));
		assertFalse(LanAddressFilter.isCarrierGradeNat(ip(100, 63, 255, 255)));
		assertFalse(LanAddressFilter.isCarrierGradeNat(ip(100, 128, 0, 0)));
		assertFalse(LanAddressFilter.isCarrierGradeNat(ip(101, 64, 0, 1)));
		assertFalse(LanAddressFilter.isCarrierGradeNat(InetAddress.getByName("::1")));
	}

	@Test
	void sharedAddressesCountOnlyOnAVpnInterface() throws Exception {
		assertTrue(LanAddressFilter.isLanAddress("tun0", ip(100, 101, 102, 103)));
		assertTrue(LanAddressFilter.isLanAddress("tailscale0", ip(100, 64, 1, 1)));
		assertFalse(LanAddressFilter.isLanAddress("wlan0", ip(100, 101, 102, 103)));
		assertFalse(LanAddressFilter.isLanAddress("eth0", ip(100, 101, 102, 103)));
		assertTrue(LanAddressFilter.isLanAddress("wlan0", ip(192, 168, 1, 5)));
		assertTrue(LanAddressFilter.isLanAddress("tun0", ip(10, 8, 0, 2)));
		assertFalse(LanAddressFilter.isLanAddress("tun0", ip(8, 8, 8, 8)));
	}

	@Test
	void aVpnHostAddressHasNoBroadcastAndASubnetHasOne() throws Exception {
		assertEquals(null, DefaultLanNetwork.broadcastOf(ip(100, 101, 102, 103), 32));
		assertEquals(ip(100, 101, 102, 255), DefaultLanNetwork.broadcastOf(ip(100, 101, 102, 103), 24));
	}

	@Test
	void networkChangeMovesTheRevision() {
		final class Net extends DefaultLanNetwork {
			void change() {
				networkChanged();
			}
		}
		final Net net = new Net();
		final int start = net.networkRevision();
		net.change();
		assertEquals(start + 1, net.networkRevision());
	}

	@Test
	void aChangedSetOfAddressesMovesTheRevisionWithoutAPlatformCallback() throws Exception {
		final class Net extends DefaultLanNetwork {
			volatile boolean accept = true;

			@Override
			protected boolean acceptInterface(final java.net.NetworkInterface ni) {
				return this.accept;
			}
		}
		final Net net = new Net();
		org.junit.jupiter.api.Assumptions.assumeFalse(net.localAddresses().isEmpty());
		final int start = net.networkRevision();
		net.localAddresses();
		assertEquals(start, net.networkRevision());
		net.accept = false;
		Thread.sleep(2100);
		assertTrue(net.localAddresses().isEmpty());
		assertEquals(start + 1, net.networkRevision());
	}
}
