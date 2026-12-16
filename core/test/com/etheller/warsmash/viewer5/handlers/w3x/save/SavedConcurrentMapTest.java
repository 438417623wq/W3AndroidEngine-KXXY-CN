package com.etheller.warsmash.viewer5.handlers.w3x.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEvent;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEventPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.RenderEventSink;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.SimFrame;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.NoRenderController;

/** A save can hold the concurrent maps and text tags a map's simulation reaches. */
class SavedConcurrentMapTest {
	static final class Holder {
		ConcurrentHashMap<String, Object> map;
		TextTag tag;
		TextTag alias;
		ProxyTextTag proxy;
	}

	private static final class Rules implements SavedObjectGraph.Rules {
		boolean frames;

		@Override
		public Class<?> allocationType(final Class<?> stored) {
			return ProxyTextTag.loadType(stored, this.frames);
		}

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
		return roundTrip(holder, false);
	}

	private static Holder roundTrip(final Holder holder, final boolean frames) throws IOException {
		final ByteArrayOutputStream bodyBytes = new ByteArrayOutputStream();
		final SavedObjectGraph.Writer writer;
		try (DataOutputStream out = new DataOutputStream(bodyBytes)) {
			writer = new SavedObjectGraph.Writer(new Rules(), out);
			writer.writeRoot(holder);
		}
		final byte[] table = writer.finishTable();
		SavedObjectGraph.checkClassesMatch(table);
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bodyBytes.toByteArray()))) {
			final Rules rules = new Rules();
			rules.frames = frames;
			return (Holder) new SavedObjectGraph.Reader(rules, table, in).readRoot();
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
	void movingTagKeepsItsPresentationAndIdentityAcrossModes() throws IOException {
		final SimFrame frame = new SimFrame();
		final BufferingRenderController controller = new BufferingRenderController(new RenderEventSink() {
			@Override
			public RenderEvent begin(final int code) {
				final RenderEvent event = new RenderEvent();
				event.code = code;
				return event;
			}

			@Override
			public void emit(final RenderEvent event) {
				frame.addEvent(event);
			}
		}, null);
		final TextTag drawn = new TextTag(new Vector3(), new Vector2(), "", Color.WHITE, 0, 0, 0, -1);
		final RenderEventPlayer player = new RenderEventPlayer(new NoRenderController(null) {
			@Override
			public TextTag createTextTag() {
				return drawn;
			}
			@Override
			public void destroyTextTag(final TextTag tag) {
				assertSame(drawn, tag);
				tag.setVisible(false);
			}
		}, null, null, null);
		final Holder off = new Holder();
		off.tag = new TextTag(new Vector3(), new Vector2(2, 3), "start", Color.WHITE, 10, 2, 0.2f, 7);
		off.alias = off.tag;
		final Holder framed = roundTrip(off, true);
		assertSame(framed.tag, framed.alias);
		final ProxyTextTag proxy = (ProxyTextTag) framed.tag;
		player.restoreTextTag(controller.restoreTextTag(proxy), proxy);
		framed.alias.setText("changed");
		player.playFrame(frame);
		assertEquals("changed", drawn.getText());
		proxy.advanceGameAge(4.75f);
		drawn.update(5f);
		final Holder snapshot = new Holder();
		snapshot.tag = player.snapshotTextTag(proxy);
		final TextTag loaded = roundTrip(snapshot).tag;
		assertEquals(TextTag.class, loaded.getClass());
		assertEquals(5f, loaded.getRemainingLife());
		assertEquals(new Vector2(10, 15), loaded.getScreenCoordTravelOffset());
		assertEquals(drawn.getDrawAlpha(), loaded.getDrawAlpha());
		assertFalse(loaded.advanceGameAge(5.1f));
		assertTrue(loaded.advanceGameAge(0.2f));
		loaded.setText("direct");
		controller.destroyTextTag(proxy);
		player.playFrame(frame);
		assertFalse(drawn.isVisible());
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
		loaded.proxy.detach();
		loaded.proxy.setText("direct");
		assertEquals("direct", loaded.proxy.getText());
		loaded.proxy.setText("saved tag");
		loaded.proxy.rebind(null, 12);
		assertEquals(12, loaded.proxy.getProxyId());
		final TextTag target = new TextTag(new Vector3(), new Vector2(), "", Color.WHITE, 1, 0, 0.1f, -1);
		loaded.proxy.copyStateTo(target);
		assertEquals("saved tag", target.getText());
		assertTrue(target.isPermanent());
	}
}
