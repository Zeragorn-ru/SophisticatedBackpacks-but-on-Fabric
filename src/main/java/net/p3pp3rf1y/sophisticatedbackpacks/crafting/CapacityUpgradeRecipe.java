package net.p3pp3rf1y.sophisticatedbackpacks.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackSlotLimit;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.CapacityUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointStackState;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageStackLifecycle;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import org.jspecify.annotations.Nullable;

/**
 * Shapeless: one backpack + one capacity upgrade. The result is the backpack with its inventory slot count increased by the upgrade's amount.
 * Contents and all other components are kept. Refuses when the result would exceed {@link BackpackSlotLimit#max()}.
 */
public class CapacityUpgradeRecipe extends CustomRecipe {
	public static final MapCodec<CapacityUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(builder -> builder
			.group(Ingredient.CODEC.fieldOf("upgrade").forGetter(recipe -> recipe.upgrade))
			.apply(builder, CapacityUpgradeRecipe::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, CapacityUpgradeRecipe> STREAM_CODEC = Ingredient.CONTENTS_STREAM_CODEC
			.map(CapacityUpgradeRecipe::new, recipe -> recipe.upgrade);
	public static final RecipeSerializer<CapacityUpgradeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final Ingredient upgrade;

	public CapacityUpgradeRecipe(Ingredient upgrade) {
		super();
		this.upgrade = upgrade;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		Inputs inputs = findInputs(input);
		return inputs != null && !isLinkedEndpoint(inputs.backpack()) && newInventorySlots(inputs) <= BackpackSlotLimit.max();
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		Inputs inputs = findInputs(input);
		if (inputs == null || isLinkedEndpoint(inputs.backpack())) {
			return ItemStack.EMPTY;
		}
		int newSlots = newInventorySlots(inputs);
		if (newSlots > BackpackSlotLimit.max()) {
			return ItemStack.EMPTY;
		}
		ItemStack result = inputs.backpack().copy();
		result.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), newSlots);
		return result;
	}

	private static boolean isLinkedEndpoint(ItemStack backpack) {
		// linked endpoints take their slot count from the host, so they are not resized by this recipe
		return LinkedStorageStackLifecycle.classifyEndpoint(backpack) == LinkedStorageEndpointStackState.ENDPOINT;
	}

	private static int newInventorySlots(Inputs inputs) {
		ItemStack backpack = inputs.backpack();
		int currentSlots = backpack.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(),
				((BackpackItem) backpack.getItem()).getNumberOfSlots());
		return currentSlots + inputs.upgradeItem().getAdditionalSlots();
	}

	@Nullable
	private Inputs findInputs(CraftingInput input) {
		ItemStack backpack = ItemStack.EMPTY;
		ItemStack upgrade = ItemStack.EMPTY;
		int filledSlots = 0;
		for (int slot = 0; slot < input.size(); slot++) {
			ItemStack stack = input.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			filledSlots++;
			if (stack.getItem() instanceof BackpackItem && backpack.isEmpty()) {
				backpack = stack;
			} else {
				upgrade = stack;
			}
		}
		if (filledSlots != 2 || backpack.isEmpty() || upgrade.isEmpty() || !(upgrade.getItem() instanceof CapacityUpgradeItem upgradeItem)
				|| !this.upgrade.test(upgrade)) {
			return null;
		}
		return new Inputs(backpack, upgradeItem);
	}

	@Override
	public RecipeSerializer<CapacityUpgradeRecipe> getSerializer() {
		return ModItems.CAPACITY_UPGRADE_RECIPE_SERIALIZER.get();
	}

	private record Inputs(ItemStack backpack, CapacityUpgradeItem upgradeItem) {
	}
}
