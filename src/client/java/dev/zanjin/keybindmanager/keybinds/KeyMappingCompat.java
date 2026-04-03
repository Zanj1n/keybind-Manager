package dev.zanjin.keybindmanager.keybinds;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Compatibility helpers for {@link KeyMapping} (construction uses the 1.21.11 API; accessors use reflection).
 */
public final class KeyMappingCompat {
	private KeyMappingCompat() {}

	/**
	 * Creates a key mapping in the misc category (sort order 0).
	 */
	public static KeyMapping newKeyMapping(String id, InputConstants.Type type, int defaultKey) {
		return new KeyMapping(id, type, defaultKey, KeyMapping.Category.MISC, 0);
	}

	public static String id(KeyMapping km) {
		Object v = invokeNoArg(km, "getId");
		if (v instanceof String s) return s;
		v = invokeNoArg(km, "getName");
		if (v instanceof String s) return s;
		v = invokeNoArg(km, "getTranslationKey");
		if (v instanceof String s) return s;
		return "";
	}

	public static InputConstants.Key boundKey(KeyMapping km) {
		Object v = invokeNoArg(km, "getKey");
		if (v instanceof InputConstants.Key k) return k;
		v = invokeNoArg(km, "getBoundKey");
		if (v instanceof InputConstants.Key k) return k;

		for (String f : new String[]{"key", "boundKey"}) {
			try {
				Field field = km.getClass().getDeclaredField(f);
				field.setAccessible(true);
				Object fv = field.get(km);
				if (fv instanceof InputConstants.Key k) return k;
			} catch (Throwable ignored) {
			}
		}
		return null;
	}

	public static void setBoundKey(KeyMapping km, InputConstants.Key key) {
		if (km == null || key == null) return;
		if (invokeWithArg(km, "setBoundKey", key)) return;
		invokeWithArg(km, "setKey", key);
	}

	/**
	 * Sets the pressed state for macro simulation (best-effort across versions).
	 *
	 * @param km      key mapping
	 * @param pressed pressed
	 */
	public static void setDown(KeyMapping km, boolean pressed) {
		if (km == null) return;
		if (invokeWithArg(km, "setDown", pressed)) return;
		invokeWithArg(km, "setPressed", pressed);
	}

	private static Object invokeNoArg(Object target, String methodName) {
		try {
			Method m = target.getClass().getMethod(methodName);
			return m.invoke(target);
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static boolean invokeWithArg(Object target, String methodName, Object arg) {
		try {
			for (Method m : target.getClass().getMethods()) {
				if (!m.getName().equals(methodName)) continue;
				if (m.getParameterCount() != 1) continue;
				if (!m.getParameterTypes()[0].isAssignableFrom(arg.getClass())) continue;
				m.invoke(target, arg);
				return true;
			}
		} catch (Throwable ignored) {
		}
		return false;
	}
}

