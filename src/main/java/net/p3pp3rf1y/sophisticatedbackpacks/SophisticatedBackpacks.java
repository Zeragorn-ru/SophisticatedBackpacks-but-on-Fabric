package net.p3pp3rf1y.sophisticatedbackpacks;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Constants and helpers. The mod entrypoints are {@link SophisticatedBackpacksFabric} and
 * {@link net.p3pp3rf1y.sophisticatedbackpacks.client.SophisticatedBackpacksFabricClient}.
 */
public class SophisticatedBackpacks {
	public static final String MOD_ID = "sophisticatedbackpacks";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

	private SophisticatedBackpacks() {
	}

	public static Identifier getIdentifier(String regName) {
		return Identifier.fromNamespaceAndPath(MOD_ID, regName);
	}

	public static String getRegistryName(String regName) {
		return MOD_ID + ":" + regName;
	}

	public static String getNetworkProtocolVersion() {
		return FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
	}
}
