package net.p3pp3rf1y.sophisticatedbackpacks.init;

import net.fabricmc.loader.api.FabricLoader;
import net.p3pp3rf1y.sophisticatedbackpacks.compat.trinkets.TrinketsCompat;

public class ModCompat {
	private ModCompat() {
	}

	public static void register() {
		if (FabricLoader.getInstance().isModLoaded("trinkets")) {
			TrinketsCompat.setup();
		}
		// TODO(port): the compats (curios -> trinkets, sawmill, trashslot, chipped, botania) are excluded from the Fabric build in build.gradle.
		// Re-register each here once it is ported. CompatRegistry.initCompats()/setupCompats() are driven by SophisticatedCoreFabric and run before this
		// entrypoint (Backpacks depends on Core), so late registrations need a Core-side change.
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.CURIOS, null), () -> new CuriosCompat());
		// CompatRegistry.registerCompat(new CompatInfo(CompatModIds.SAWMILL, null), () -> new SawmillCompat());
		// CompatRegistry.registerCompat(new CompatInfo(net.p3pp3rf1y.sophisticatedcore.compat.CompatModIds.TRASH_SLOT), () -> new TrashSlotCompat());
	}
}
