package net.p3pp3rf1y.sophisticatedbackpacks.network;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.StorageWrapperRepository;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderData;
import net.p3pp3rf1y.sophisticatedcore.util.StreamCodecHelper;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public record SyncClientInfoPayload(int slotIndex, @Nullable RenderData data, int columnsTaken, int inventorySlots, int upgradeSlots, @Nullable UUID contentsUuid) implements CustomPacketPayload {
	public static final Type<SyncClientInfoPayload> TYPE = new Type<>(SophisticatedBackpacks.getIdentifier("sync_client_info"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SyncClientInfoPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT,
			SyncClientInfoPayload::slotIndex, StreamCodecHelper.ofNullable(RenderData.STREAM_CODEC), SyncClientInfoPayload::data, ByteBufCodecs.INT,
			SyncClientInfoPayload::columnsTaken, ByteBufCodecs.INT, SyncClientInfoPayload::inventorySlots, ByteBufCodecs.INT,
			SyncClientInfoPayload::upgradeSlots, StreamCodecHelper.ofNullable(UUIDUtil.STREAM_CODEC), SyncClientInfoPayload::contentsUuid,
			SyncClientInfoPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
