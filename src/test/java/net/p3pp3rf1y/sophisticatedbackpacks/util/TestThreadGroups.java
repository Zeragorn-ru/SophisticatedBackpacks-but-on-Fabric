package net.p3pp3rf1y.sophisticatedbackpacks.util;

/**
 * Replacement for NeoForge's SidedThreadGroups.SERVER. Caches in StorageWrapperRepository are keyed by thread group,
 * so tests that simulate the server thread run in this dedicated group to keep their caches isolated.
 */
public final class TestThreadGroups {
	public static final ThreadGroup SERVER = new ThreadGroup("sophisticatedbackpacks-test-server");

	private TestThreadGroups() {}
}
