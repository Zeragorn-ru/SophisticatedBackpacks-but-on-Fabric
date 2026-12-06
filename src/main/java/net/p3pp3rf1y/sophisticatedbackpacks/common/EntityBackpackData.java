package net.p3pp3rf1y.sophisticatedbackpacks.common;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;

/**
 * Replacement of NeoForge Entity#getPersistentData, backed by a persistent Fabric data attachment.
 */
public class EntityBackpackData {
	private static final AttachmentType<CompoundTag> ENTITY_DATA = AttachmentRegistry.createPersistent(SophisticatedBackpacks.getIdentifier("entity_data"),
			CompoundTag.CODEC);

	private EntityBackpackData() {
	}

	/**
	 * Must be called from mod initialization so the attachment type is registered before entities are loaded.
	 */
	public static void register() {
		// class initialization registers the attachment
	}

	public static CompoundTag get(Entity entity) {
		CompoundTag tag = entity.getAttached(ENTITY_DATA);
		return tag == null ? new CompoundTag() : tag;
	}

	public static CompoundTag getOrCreate(Entity entity) {
		CompoundTag tag = entity.getAttached(ENTITY_DATA);
		if (tag == null) {
			tag = new CompoundTag();
			entity.setAttached(ENTITY_DATA, tag);
		}
		return tag;
	}

	public static void clear(Entity entity) {
		entity.removeAttached(ENTITY_DATA);
	}
}
