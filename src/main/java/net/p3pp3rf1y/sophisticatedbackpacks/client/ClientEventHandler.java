package net.p3pp3rf1y.sophisticatedbackpacks.client;

import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem.BackpackContentsTooltip;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem.LinkedStorageTooltip;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.mobcatcher.MobCatcherHealthTooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackShapes;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackTemplateStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.client.init.BackpackTintSources;
import net.p3pp3rf1y.sophisticatedbackpacks.client.init.ModBlockColors;
import net.p3pp3rf1y.sophisticatedbackpacks.client.render.*;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BlockPickPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.RequestPlayerSettingsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.api.IUpgradeClientTickHandler;
import net.p3pp3rf1y.sophisticatedcore.client.render.UpgradeClientRegistry;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.ClientLinkedStorageContents;
import net.p3pp3rf1y.sophisticatedcore.renderdata.IUpgradeClientData;
import net.p3pp3rf1y.sophisticatedcore.renderdata.RenderDataHandler;
import net.p3pp3rf1y.sophisticatedcore.renderdata.UpgradeClientDataType;
import org.joml.Vector3f;

import java.util.Map;

import static net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems.EVERLASTING_BACKPACK_ITEM_ENTITY;

public class ClientEventHandler {
	private ClientEventHandler() {
	}

	private static final String BACKPACK_REG_NAME = "backpack";
	public static final ModelLayerLocation BACKPACK_LAYER = new ModelLayerLocation(
			Identifier.fromNamespaceAndPath(SophisticatedBackpacks.MOD_ID, BACKPACK_REG_NAME), "main");

	/**
	 * Registers all client-side handlers and renderers. Called from the client entrypoint.
	 */
	public static void register() {
		BackpackBlockModel.Loader.register();
		BackpackBlockModel.UnbakedBlockStateModel.register();
		BackpackItemModel.register();
		BackpackTintSources.register();
		ModBlockColors.register();
		BackpackLayerRenderer.register();
		BackpackBlockEntityRenderer.register();
		EntityRendererRegistry.register(EVERLASTING_BACKPACK_ITEM_ENTITY.get(), ItemEntityRenderer::new);
		BackpackShapes.setShapeProvider(ClientBackpackShapeProvider.INSTANCE);
		registerReloadListener();
		registerTooltipComponents();
		KeybindHandler.register();

		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
			ClientBackpackContentsTooltip.onWorldLoad();
			BackpackStorage.onClientWorldLoad();
			BackpackTemplateStorage.onClientWorldLoad();
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> onPlayerLoggingIn());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> onPlayerLoggingOut());
		ClientTickEvents.END_LEVEL_TICK.register(level -> level.entitiesForRendering().forEach(ClientEventHandler::onEntityTick));
		LevelRenderEvents.COLLECT_SUBMITS.register(ClientEventHandler::submitCustomGeometry);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> chunk.getBlockEntities().values().forEach(be -> {
			if (be instanceof net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity backpackBlockEntity) {
				backpackBlockEntity.onLoad();
			}
		}));
		// TODO(port): BackpackBlockEntity.onDataPacket(Connection, ValueInput) has no Fabric client hook yet (needs a mixin on ClientboundBlockEntityDataPacket handling)
		// TODO(port): handleBlockPick (NeoForge InputEvent.InteractionKeyMappingTriggered) is not hooked; Fabric's PlayerPickItemEvents.BLOCK is server side
	}

	private static void registerTooltipComponents() {
		ClientTooltipComponentCallback.EVENT.register(component -> {
			if (component instanceof BackpackContentsTooltip tooltip) {
				return new ClientBackpackContentsTooltip(tooltip);
			} else if (component instanceof LinkedStorageTooltip tooltip) {
				return new ClientLinkedStorageTooltip(tooltip);
			} else if (component instanceof MobCatcherHealthTooltip tooltip) {
				return new ClientMobCatcherHealthTooltip(tooltip);
			}
			return null;
		});
	}

	private static void onEntityTick(Entity entity) {
		if (entity instanceof Player player) {
			PlayerInventoryProvider.get().getBackpackFromRendered(player, false).ifPresent(backpackRenderData -> {
				ItemStack backpack = backpackRenderData.getBackpack();
				if (BackpackItem.shouldRenderUpgradeActivity(backpack)) {
					IBackpackWrapper wrapper = BackpackItem.getLinkedStorageEndpointRole(backpack).isPresent()
							? new BackpackWrapper(backpack)
							: BackpackWrapper.fromStack(backpack);
					clientTickUpgrades(player, wrapper.getRenderDataHandler());
				}
			});
		} else if (entity instanceof LivingEntity livingEntity) {
			ItemStack chestStack = livingEntity.getItemBySlot(EquipmentSlot.CHEST);
			if (chestStack.getItem() instanceof BackpackItem) {
				if (BackpackItem.shouldRenderUpgradeActivity(chestStack)) {
					IBackpackWrapper wrapper = BackpackItem.getLinkedStorageEndpointRole(chestStack).isPresent()
							? new BackpackWrapper(chestStack)
							: BackpackWrapper.fromStack(chestStack);
					clientTickUpgrades(livingEntity, wrapper.getRenderDataHandler());
				}
			}
		}
	}

	private static void clientTickUpgrades(LivingEntity livingEntity, RenderDataHandler renderDataHandler) {
		if (Minecraft.getInstance().isPaused() || livingEntity.level().getRandom().nextInt(32) != 0) {
			return;
		}
		renderDataHandler.getUpgradeClientData().forEach((type, data) -> UpgradeClientRegistry.getUpgradeClientTickHandler(type)
				.ifPresent(renderer -> renderUpgrade(renderer, livingEntity, type, data)));
	}

	private static Vector3f getBackpackMiddleFacePoint(LivingEntity livingEntity, Vector3f vector) {
		Vector3f point = new Vector3f(vector);
		boolean isCrouching = livingEntity.isCrouching();
		point.rotate(Axis.XP.rotationDegrees(isCrouching ? 25 : 0));
		point.add(0, 0.8f, isCrouching ? 0.9f : 0.7f);
		point.rotate(Axis.YN.rotationDegrees(livingEntity.yBodyRot - 180));
		point.add(livingEntity.position().toVector3f());
		return point;
	}

	private static <T extends IUpgradeClientData> void renderUpgrade(IUpgradeClientTickHandler<T> renderer, LivingEntity livingEntity,
			UpgradeClientDataType<?> type, IUpgradeClientData data) {
		// noinspection unchecked
		type.cast(data).ifPresent(clientData -> renderer.onClientTick(livingEntity.level(), livingEntity.level().getRandom(),
				vector3d -> getBackpackMiddleFacePoint(livingEntity, vector3d), (T) clientData));
	}

	private static void onPlayerLoggingIn() {
		MobCatcherCaptureEffectRenderer.clear();
		ClientPlayNetworking.send(new RequestPlayerSettingsPayload());
	}

	private static void onPlayerLoggingOut() {
		MobCatcherCaptureEffectRenderer.clear();
		ClientLinkedStorageContents.clear();
	}

	private static void submitCustomGeometry(LevelRenderContext context) {
		float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		MobCatcherCaptureEffectRenderer.submit(context.submitNodeCollector(), context.poseStack(), partialTick,
				context.levelState().cameraRenderState);
	}

	private static void registerReloadListener() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(SophisticatedBackpacks.getIdentifier("backpack_layer_registration"),
				(ResourceManagerReloadListener) resourceManager -> {
					BackpackShapes.reloadDefaultShapeProvider(resourceManager);
					ClientBackpackShapeProvider.INSTANCE.rebuildShapes();
					BackpackShapes.setShapeProvider(ClientBackpackShapeProvider.INSTANCE);
				});
	}

	public static void handleBlockPick(boolean isPickBlock) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || player.isCreative() || !isPickBlock || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
			return;
		}
		HitResult target = mc.hitResult;
		Level level = player.level();
		BlockPos pos = ((BlockHitResult) target).getBlockPos();
		BlockState state = level.getBlockState(pos);

		if (state.isAir()) {
			return;
		}

		ItemStack result = state.getCloneItemStack(level, pos, true);

		if (result.isEmpty() || player.getInventory().findSlotMatchingItem(result) > -1) {
			return;
		}

		ClientPlayNetworking.send(new BlockPickPayload(result));
	}
}
