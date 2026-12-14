package com.etheller.warsmash.viewer5.handlers.w3x.simulation.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.units.ObjectData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIdUtils;

class CAbilityDataOrderNamesTest {
	private static ObjectData data(final Map<String, String> orderByAbility) {
		final Map<String, GameObject> objects = new HashMap<>();
		orderByAbility.forEach((key, order) -> objects.put(key, (GameObject) Proxy.newProxyInstance(
				GameObject.class.getClassLoader(), new Class<?>[] { GameObject.class }, (proxy, method, args) -> {
					if (method.isDefault()) {
						return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
					}
					if ("getField".equals(method.getName()) && (args != null) && (args.length == 1)) {
						return "Order".equals(args[0]) ? order : null;
					}
					final Class<?> type = method.getReturnType();
					return type == int.class ? 0 : type == float.class ? 0f : type == boolean.class ? false : null;
				})));
		return (ObjectData) Proxy.newProxyInstance(ObjectData.class.getClassLoader(), new Class<?>[] { ObjectData.class },
				(proxy, method, args) -> {
					switch (method.getName()) {
					case "keySet":
						return objects.keySet();
					case "get":
						return objects.get(args[0].toString());
					default:
						return null;
					}
				});
	}

	@Test
	void aNewerGamesOrderNameResolvesOnlyWhenTheDataNamesIt() {
		final CAbilityData reforged = new CAbilityData(data(Map.of("AHcr", "consecration")), 1,
				Collections.emptyList());
		assertEquals(OrderIdUtils.getOrderId("consecration"), reforged.getOrderId("consecration"));
		assertEquals(OrderIdUtils.getOrderId("consecration"), reforged.getOrderId("Consecration"));
		assertEquals(0, reforged.getOrderId("righteousfury"));
		final CAbilityData classic = new CAbilityData(data(Map.of("AHhb", "holybolt")), 1, Collections.emptyList());
		assertEquals(0, classic.getOrderId("consecration"));
		assertEquals(OrderIdUtils.getOrderId("smart"), classic.getOrderId("smart"));
	}
}
