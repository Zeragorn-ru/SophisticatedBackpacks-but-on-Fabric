package net.p3pp3rf1y.sophisticatedbackpacks.network;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackStorage;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;

import java.util.UUID;

public record BackpackSettingsPayload(UUID backpackUuid, ContainerContents.SettingsData settingsData) implements CustomPacketPayload {
	public static final Type<BackpackSettingsPayload> TYPE = new Type<>(SophisticatedBackpacks.getIdentifier("backpack_settings"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BackpackSettingsPayload> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC,
			BackpackSettingsPayload::backpackUuid, ContainerContents.SettingsData.STREAM_CODEC, BackpackSettingsPayload::settingsData,
			BackpackSettingsPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
