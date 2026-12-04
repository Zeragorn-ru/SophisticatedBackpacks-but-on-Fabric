package net.p3pp3rf1y.sophisticatedbackpacks.api;

import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;

public interface IItemResourceHandlerInteractionUpgrade {
	void onHandlerInteract(Storage<ItemVariant> itemResourceHandler, Player player);
}
