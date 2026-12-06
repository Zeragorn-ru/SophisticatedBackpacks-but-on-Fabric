package net.p3pp3rf1y.sophisticatedbackpacks.util;

import net.minecraft.server.MinecraftServer;
import net.p3pp3rf1y.sophisticatedcore.util.ServerAccess;
import org.mockito.Mockito;

import java.lang.reflect.Field;

/**
 * Replacement for NeoForge's SidedThreadGroups.SERVER. Threads in this group count as the server thread, which is how
 * the NeoForge tests reached server-only code paths (display refresh, linked endpoint resolution). Core's ServerAccess
 * asks the running MinecraftServer instead, so a stand-in server answers for this group. Caches in StorageWrapperRepository
 * are keyed by thread group too, which keeps test caches isolated from the main test thread.
 */
public final class TestThreadGroups {
	public static final ThreadGroup SERVER = createServerGroup();

	private TestThreadGroups() {}

	private static ThreadGroup createServerGroup() {
		TestBootstrap.init(); // mocking MinecraftServer initializes registry-backed classes
		ThreadGroup group = new ThreadGroup("sophisticatedbackpacks-test-server");
		installServerThreadCheck(group);
		return group;
	}

	private static void installServerThreadCheck(ThreadGroup serverGroup) {
		try {
			MinecraftServer server = Mockito.mock(MinecraftServer.class);
			Mockito.when(server.isSameThread()).thenAnswer(invocation -> Thread.currentThread().getThreadGroup() == serverGroup);
			Field currentServer = ServerAccess.class.getDeclaredField("currentServer");
			currentServer.setAccessible(true);
			currentServer.set(null, server);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot install the test server thread check", e);
		}
	}
}
