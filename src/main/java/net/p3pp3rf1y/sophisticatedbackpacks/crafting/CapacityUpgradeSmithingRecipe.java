package net.p3pp3rf1y.sophisticatedbackpacks.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackSlotLimit;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.CapacityUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.crafting.ICustomSmithingRecipe;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointStackState;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageStackLifecycle;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Smithing table recipe: backpack (base) + capacity upgrade (addition), no template. The result is the same backpack with its
 * inventory slot count increased by the upgrade's amount; contents and all other components are kept. Refuses to exceed
 * {@link BackpackSlotLimit#max()} and does not resize linked endpoints.
 */
public class CapacityUpgradeSmithingRecipe implements ICustomSmithingRecipe {
	public static final MapCodec<CapacityUpgradeSmithingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(builder -> builder
			.group(Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
					Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition))
			.apply(builder, CapacityUpgradeSmithingRecipe::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, CapacityUpgradeSmithingRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.base, Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.addition,
			CapacityUpgradeSmithingRecipe::new);
	public static final RecipeSerializer<CapacityUpgradeSmithingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final Ingredient base;
	private final Ingredient addition;
	@Nullable
	private PlacementInfo placementInfo;

	public CapacityUpgradeSmithingRecipe(Ingredient base, Ingredient addition) {
		this.base = base;
		this.addition = addition;
	}

	private static int newSlots(ItemStack backpack, CapacityUpgradeItem upgrade) {
		int current = backpack.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), ((BackpackItem) backpack.getItem()).getNumberOfSlots());
		return current + upgrade.getAdditionalSlots();
	}

	@Override
	public boolean matches(SmithingRecipeInput input, Level level) {
		ItemStack backpack = input.base();
		ItemStack upgrade = input.addition();
		return input.template().isEmpty() && backpack.getItem() instanceof BackpackItem && upgrade.getItem() instanceof CapacityUpgradeItem upgradeItem
				&& base.test(backpack) && addition.test(upgrade)
				&& LinkedStorageStackLifecycle.classifyEndpoint(backpack) != LinkedStorageEndpointStackState.ENDPOINT
				&& newSlots(backpack, upgradeItem) <= BackpackSlotLimit.max();
	}

	@Override
	public ItemStack assemble(SmithingRecipeInput input) {
		ItemStack backpack = input.base();
		if (!(backpack.getItem() instanceof BackpackItem) || !(input.addition().getItem() instanceof CapacityUpgradeItem upgradeItem)) {
			return ItemStack.EMPTY;
		}
		ItemStack result = backpack.copy();
		result.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), Math.min(newSlots(backpack, upgradeItem), BackpackSlotLimit.max()));
		return result;
	}

	@Override
	public ItemStack result() {
		return new ItemStack(ModItems.BACKPACK.get());
	}

	@Override
	public RecipeSerializer<CapacityUpgradeSmithingRecipe> getSerializer() {
		return ModItems.CAPACITY_UPGRADE_SMITHING_RECIPE_SERIALIZER.get();
	}

	@Override
	public Optional<Ingredient> templateIngredient() {
		return Optional.empty();
	}

	@Override
	public Ingredient baseIngredient() {
		return base;
	}

	@Override
	public Optional<Ingredient> additionIngredient() {
		return Optional.of(addition);
	}

	@Override
	public PlacementInfo placementInfo() {
		if (placementInfo == null) {
			placementInfo = PlacementInfo.createFromOptionals(List.of(Optional.empty(), Optional.of(base), Optional.of(addition)));
		}
		return placementInfo;
	}

	@Override
	public List<RecipeDisplay> display() {
		return List.of(new SmithingRecipeDisplay(Ingredient.optionalIngredientToDisplay(Optional.empty()), base.display(), addition.display(),
				new SlotDisplay.ItemStackSlotDisplay(new net.minecraft.world.item.ItemStackTemplate(ModItems.BACKPACK.get())),
				new SlotDisplay.ItemSlotDisplay(Items.SMITHING_TABLE)));
	}

	@Override
	public boolean showNotification() {
		return true;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public boolean isSpecial() {
		return true;
	}
}
