package net.p3pp3rf1y.sophisticatedbackpacks.util;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/**
 * Brings the vanilla registries up for unit tests. Registry classes throw "Not bootstrapped" when first touched
 * before this runs, and the JVM then keeps them broken for every later test class, so static initializers that
 * touch registries or mocked Minecraft types must call this first.
 */
public final class TestBootstrap {
	private static boolean initialized;

	private TestBootstrap() {}

	public static synchronized void init() {
		if (initialized) {
			return;
		}
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Bootstrap.validate();
		initialized = true;
	}
}
