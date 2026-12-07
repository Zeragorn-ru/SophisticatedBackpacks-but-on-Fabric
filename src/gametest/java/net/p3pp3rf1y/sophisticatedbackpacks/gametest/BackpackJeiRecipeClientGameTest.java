package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import java.util.List;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.common.Internal;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/** Tests native JEI recipe lookup. Run with ./gradlew runClientGameTest -PwithoutEmi. */
public class BackpackJeiRecipeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (FabricLoader.getInstance().isModLoaded("emi")) {
			return; // EMI supplies a different JEI runtime via its compatibility layer.
		}

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitFor(mc -> Internal.hasClientSyncedRecipes() && Internal.getOptionalJeiRuntime().isPresent(), 600);
			context.computeOnClient(mc -> {
				var syncedIds = Internal.getClientSyncedRecipes().values().stream().map(holder -> holder.id().identifier()).toList();
				for (String path : List.of("backpack", "copper_backpack", "iron_backpack", "iron_backpack_from_copper", "gold_backpack", "diamond_backpack",
						"netherite_backpack")) {
					var id = SophisticatedBackpacks.getIdentifier(path);
					if (!syncedIds.contains(id)) {
						throw new AssertionError("Missing synced backpack recipe: " + id);
					}
				}
				IJeiRuntime runtime = Internal.getJeiRuntime();
				for (Item backpack : List.of(ModItems.BACKPACK.get(), ModItems.COPPER_BACKPACK.get(), ModItems.IRON_BACKPACK.get(),
						ModItems.GOLD_BACKPACK.get(), ModItems.DIAMOND_BACKPACK.get())) {
					assertRecipe(runtime, RecipeTypes.CRAFTING, backpack);
				}
				assertRecipe(runtime, RecipeTypes.SMITHING, ModItems.NETHERITE_BACKPACK.get());
				return null;
			});
		}
	}

	private static <T> void assertRecipe(IJeiRuntime runtime, IRecipeType<T> type, Item output) {
		var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(output));
		if (runtime.getRecipeManager().createRecipeLookup(type).limitFocus(List.of(focus)).get().findAny().isEmpty()) {
			throw new AssertionError("No JEI " + type + " recipe for " + output);
		}
	}
}
