package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.viewer5.handlers.w3x.TextTag;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.BufferingRenderController;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.ProxyTextTag;

/** A save can hold the concurrent maps and text tags a map's simulation reaches. */
class SavedConcurrentMapTest {
	static final class Holder {
		ConcurrentHashMap<String, Object> map;
		TextTag tag;
		ProxyTextTag proxy;
	}

	private static final class Rules implements SavedObjectGraph.Rules {
		@Override
		public String externalName(final Object object) {
			return null;
		}

		@Override
		public boolean isInPlace(final Object object) {
			return false;
		}

		@Override
		public boolean isDropped(final Object object) {
			return false;
		}

		@Override
		public Object replace(final Object object) {
			return object;
		}

		@Override
		public Object resolveExternal(final String name) {
			return null;
		}

		@Override
		public void reportDropped(final Class<?> holder, final String field, final Object object) {
		}
	}

	private static Holder roundTrip(final Holder holder) throws IOException {
		final ByteArrayOutputStream bodyBytes = new ByteArrayOutputStream();
		final SavedObjectGraph.Writer writer;
		try (DataOutputStream out = new DataOutputStream(bodyBytes)) {
			writer = new SavedObjectGraph.Writer(new Rules(), out);
			writer.writeRoot(holder);
		}
		final byte[] table = writer.finishTable();
		SavedObjectGraph.checkClassesMatch(table);
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bodyBytes.toByteArray()))) {
			return (Holder) new SavedObjectGraph.Reader(new Rules(), table, in).readRoot();
		}
	}

	@Test
	void concurrentMapRoundTripsWithoutJavaSerializingItsWeakReferences() throws IOException {
		final Holder holder = new Holder();
		holder.map = new ConcurrentHashMap<>();
		holder.map.put("answer", 42);
		holder.map.put("name", "Uther");
		holder.map.put("weak", new WeakReference<>(new Object()));
		final Holder loaded = roundTrip(holder);
		assertTrue(loaded.map instanceof ConcurrentHashMap);
		assertEquals(42, loaded.map.get("answer"));
		assertEquals("Uther", loaded.map.get("name"));
		assertFalse(loaded.map.containsKey("weak"));
	}

	@Test
	void textTagKeepsItsStateAndRebuildsItsLayout() throws IOException {
		final TextTag tag = new TextTag(new Vector3(1, 2, 3), new Vector2(4, 5), "hello", Color.RED, 6f, 2f, 0.25f,
				77);
		tag.setColor(10, 20, 30, 200);
		tag.setVisible(false);
		tag.setPermanent(true);
		tag.setCentered(true);
		tag.setReceivingPlayer(1);
		tag.setRpgOnly(true);
		tag.setLifetime(1.5f);
		final Holder holder = new Holder();
		holder.tag = tag;
		final Holder loaded = roundTrip(holder);
		assertNotNull(loaded.tag);
		assertEquals("hello", loaded.tag.getText());
		assertEquals(77, loaded.tag.getHandleId());
		assertEquals(10f / 255f, loaded.tag.getColor().r);
		assertEquals(30f / 255f, loaded.tag.getColor().b);
		assertEquals(200f / 255f, loaded.tag.getColor().a);
		assertFalse(loaded.tag.isVisible());
		assertTrue(loaded.tag.isPermanent());
		assertTrue(loaded.tag.isCentered());
		assertTrue(loaded.tag.isRpgOnly());
		assertEquals(6f, loaded.tag.getLifetimeDuration());
		assertEquals(4.5f, loaded.tag.getRemainingLife(), 0.0001f);
		assertNotNull(loaded.tag.getLayout());
	}

	@Test
	void proxyTextTagIsSavedWithoutItsControllerAndGetsANewOneOnLoad() throws Exception {
		final Constructor<ProxyTextTag> constructor = ProxyTextTag.class.getDeclaredConstructor(
				BufferingRenderController.class, int.class, float.class, float.class, boolean.class);
		constructor.setAccessible(true);
		final ProxyTextTag proxy = constructor.newInstance(null, 9, 4f, 0.2f, true);
		final Field text = TextTag.class.getDeclaredField("text");
		text.setAccessible(true);
		text.set(proxy, "saved tag");
		final Holder holder = new Holder();
		holder.proxy = proxy;
		final Holder loaded = roundTrip(holder);
		assertNotNull(loaded.proxy);
		assertEquals(9, loaded.proxy.getProxyId());
		assertEquals("saved tag", loaded.proxy.getText());
		final Field controller = ProxyTextTag.class.getDeclaredField("controller");
		controller.setAccessible(true);
		assertNull(controller.get(loaded.proxy));
		loaded.proxy.rebind(null, 12);
		assertEquals(12, loaded.proxy.getProxyId());
		final TextTag target = new TextTag(new Vector3(), new Vector2(), "", Color.WHITE, 1, 0, 0.1f, -1);
		loaded.proxy.copyStateTo(target);
		assertEquals("saved tag", target.getText());
		assertTrue(target.isPermanent());
	}
}
