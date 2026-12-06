package net.p3pp3rf1y.sophisticatedbackpacks.init;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SophisticatedMenuProvider;

import java.util.OptionalInt;
import java.util.function.Consumer;

/**
 * Replacement for NeoForge's {@code Player#openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)} and {@code IMenuTypeExtension.create}.
 * The extra opening data is transported as a raw byte array (ExtendedMenuType data), written/read using a registry friendly buffer like before.
 */
public final class MenuOpeningHelper {
	private MenuOpeningHelper() {
	}

	public static RegistryFriendlyByteBuf toBuffer(byte[] data, RegistryAccess registryAccess) {
		return new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), registryAccess);
	}

	public static OptionalInt openMenu(Player player, MenuProvider provider, Consumer<RegistryFriendlyByteBuf> dataWriter) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return OptionalInt.empty();
		}
		return serverPlayer.openMenu(new DataMenuProvider(provider, dataWriter));
	}

	private static class DataMenuProvider implements ExtendedMenuProvider<byte[]> {
		private final MenuProvider delegate;
		private final Consumer<RegistryFriendlyByteBuf> dataWriter;

		private DataMenuProvider(MenuProvider delegate, Consumer<RegistryFriendlyByteBuf> dataWriter) {
			this.delegate = delegate;
			this.dataWriter = dataWriter;
		}

		@Override
		public byte[] getScreenOpeningData(ServerPlayer player) {
			ByteBuf raw = Unpooled.buffer();
			RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(raw, player.registryAccess());
			dataWriter.accept(buffer);
			byte[] bytes = new byte[raw.readableBytes()];
			raw.readBytes(bytes);
			return bytes;
		}

		@Override
		public Component getDisplayName() {
			return delegate.getDisplayName();
		}

		@Override
		public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
			return delegate.createMenu(containerId, inventory, player);
		}

		@Override
		public boolean shouldCloseCurrentScreen() {
			return !(delegate instanceof SophisticatedMenuProvider sophisticated) || sophisticated.shouldTriggerClientSideContainerClosingOnOpen();
		}
	}
}
