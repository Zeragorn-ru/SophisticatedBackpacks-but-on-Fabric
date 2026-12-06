package net.p3pp3rf1y.sophisticatedbackpacks.backpack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.p3pp3rf1y.sophisticatedcore.util.ServerAccess;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class BackpackTemplateStorage extends SavedData {
	private static final SavedDataType<BackpackTemplateStorage> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath(SophisticatedBackpacks.MOD_ID, "backpack_templates"), BackpackTemplateStorage::new,
			RecordCodecBuilder.create(builder -> builder.group(
					Codec.unboundedMap(Identifier.CODEC, BackpackTemplate.CODEC).fieldOf("backpackTemplates").forGetter(storage -> storage.backpackTemplates))
					.apply(builder, BackpackTemplateStorage::new)), DataFixTypes.LEVEL);

	private static final BackpackTemplateStorage clientStorageCopy = new BackpackTemplateStorage();
	private final Map<Identifier, BackpackTemplate> backpackTemplates = new HashMap<>();

	private BackpackTemplateStorage(Map<Identifier, BackpackTemplate> backpackTemplates) {
		this.backpackTemplates.putAll(backpackTemplates);
	}

	private BackpackTemplateStorage() {
	}

	public static BackpackTemplateStorage get() {
		if (ServerAccess.isServerThread()) {
			MinecraftServer server = ServerAccess.getCurrentServer();
			if (server != null) {
				ServerLevel overworld = server.getLevel(Level.OVERWORLD);
				// noinspection ConstantConditions - by this time overworld is loaded
				SavedDataStorage storage = overworld.getDataStorage();
				return storage.computeIfAbsent(TYPE);
			}
		}
		return clientStorageCopy;
	}

	public Optional<BackpackTemplate> getBackpackTemplate(Identifier templateName) {
		return Optional.ofNullable(backpackTemplates.get(templateName));
	}

	public void setBackpackTemplate(Identifier templateName, BackpackTemplate backpackTemplate) {
		backpackTemplates.put(templateName, backpackTemplate);
		setDirty();
	}

	public void removeBackpackTemplate(Identifier templateName) {
		backpackTemplates.remove(templateName);
		setDirty();
	}

	public Map<Identifier, BackpackTemplate> getBackpackTemplates() {
		return backpackTemplates;
	}

	// Call from the client when a client level is loaded / the player joins a world.
	public static void onClientWorldLoad() {
		clientStorageCopy.backpackTemplates.clear();
	}
}
