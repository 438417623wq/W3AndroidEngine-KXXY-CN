package com.etheller.warsmash.lan.hall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class HallNodeTest {
	@Test
	void aBareHostGetsTcpAndTheDefaultPort() {
		assertEquals("tcp://relay.example.com:11010", HallNode.normalize("relay.example.com"));
	}

	@Test
	void aSchemeKeepsItsPort() {
		assertEquals("udp://relay.example.com:11011", HallNode.normalize("udp://relay.example.com:11011"));
		assertEquals("wss://relay.example.com/signaling", HallNode.normalize("wss://Relay.Example.com/signaling"));
	}

	@Test
	void aBareIpv4IsAccepted() {
		assertEquals("tcp://192.168.1.2:11010", HallNode.normalize("192.168.1.2"));
	}

	@Test
	void anIpv6HostKeepsItsBrackets() {
		assertEquals("tcp://[2001:db8::1]:11010", HallNode.normalize("tcp://[2001:db8::1]:11010"));
	}

	@Test
	void junkIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize(null));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize(""));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize("http://relay.example.com"));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize("tcp://"));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize("tcp://host:70000"));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize("tcp://host:abc"));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize("tcp://ho st"));
		assertThrows(IllegalArgumentException.class, () -> HallNode.normalize("tcp://host\""));
	}
}
