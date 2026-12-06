package net.p3pp3rf1y.sophisticatedbackpacks.common;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;
import net.p3pp3rf1y.sophisticatedbackpacks.api.IAttackEntityResponseUpgrade;
import net.p3pp3rf1y.sophisticatedbackpacks.api.IBlockClickResponseUpgrade;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.UUIDDeduplicator;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageEndpointAdapter;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageResolver;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.LinkedStorageJukeboxPlaybackAnchors;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedbackpacks.crafting.BackpackUpgradeRecipe;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.network.AnotherPlayerBackpackOpenPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.everlasting.EverlastingBackpackItemEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.mobcatcher.MobCatcherHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointStackState;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageStackLifecycle;
import net.p3pp3rf1y.sophisticatedcore.network.SyncPlayerSettingsPayload;
import net.p3pp3rf1y.sophisticatedcore.settings.main.PlayerMainSettingsSavedData;
import net.p3pp3rf1y.sophisticatedcore.upgrades.infinity.InfinityUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.JukeboxUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.RandHelper;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class CommonEventHandler {
	private CommonEventHandler() {
	}

	public static void register() {
		EntityBackpackData.register();
		ServerEntityEvents.ENTITY_UNLOAD.register(CommonEventHandler::onEntityLeaveWorld);
		AttackBlockCallback.EVENT.register(CommonEventHandler::onBlockClick);
		AttackEntityCallback.EVENT.register(CommonEventHandler::onAttackEntity);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			onWorldTick(level);
			level.getAllEntities().forEach(CommonEventHandler::onLivingUpdate);
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> sendPlayerSettingsToClient(player));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> sendPlayerSettingsToClient(newPlayer));
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				onPlayerClone(oldPlayer);
			}
		});
		UseEntityCallback.EVENT.register(CommonEventHandler::interactWithEntity);
		PlayerBlockBreakEvents.BEFORE.register(CommonEventHandler::handleBreakBackpackWithInfinityUpgrade);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> onServerStopped());
		ServerLivingEntityEvents.MOB_CONVERSION.register(CommonEventHandler::onLivingConversion);
		// TODO(port): BackpackStorage.onWorldLoad (LevelEvent.Load) must be registered by the owner of BackpackStorage (ServerLevelEvents.LOAD)
		// TODO(port): no Fabric events (need mixins calling the public static handlers below): item pickup (onItemPickup), FinalizeSpawn
		// (EntityBackpackAdditionHandler.handleBackpackAdditionOnSpawn), living drops (EntityBackpackAdditionHandler.handleBackpackDrop), pre-conversion flag
		// (EntityBackpackAdditionHandler.handleLivingConversionPre), mob griefing (onEntityMobGriefing), ItemCrafted (onBackpackCrafted),
		// everlasting item entity invulnerability (EverlastingBackpackItemEntity should override isInvulnerableTo).
	}

private static void onServerStopped() {
		LinkedStorageJukeboxPlaybackAnchors.clear();
	}

	// TODO(port): call from a mixin on ResultSlot#checkTakeAchievements / onTake (NeoForge PlayerEvent.ItemCraftedEvent)
	public static void onBackpackCrafted(Player player, ItemStack crafting, Container inventory) {
		if (player.level() instanceof ServerLevel serverLevel) {
			if (crafting.has(ModDataComponents.TIER_UPGRADE_OPERATION_ID.get())) {
				BackpackUpgradeRecipe.completeTierUpgrade(serverLevel, player, crafting, inventory);
			} else {
				BackpackLinkedStorageEndpointAdapter.completePrimaryTierUpgrade(serverLevel, crafting, inventory);
			}
		}
	}

	private static final int BACKPACK_CHECK_COOLDOWN = 40;

	private static final Map<Identifier, Long> nextBackpackCheckTime = new HashMap<>();

	private static InteractionResult interactWithEntity(Player sourcePlayer, Level level, InteractionHand hand, Entity target, @Nullable EntityHitResult hitResult) {
		if (target instanceof LivingEntity livingEntity && sourcePlayer.isShiftKeyDown()) {
			InteractionResult result = MobCatcherHandler.tryCapture(sourcePlayer, hand, livingEntity);
			if (result != InteractionResult.PASS) {
				return result;
			}
		}

		if (!(target instanceof Player targetPlayer) || !Config.SERVER.allowOpeningOtherPlayerBackpacks.get() || hitResult == null) {
			return InteractionResult.PASS;
		}

		Vec3 targetPlayerViewVector = Vec3.directionFromRotation(new Vec2(targetPlayer.getXRot(), targetPlayer.yBodyRot));

		Vec3 hitVector = hitResult.getLocation().subtract(targetPlayer.position());
		Vec3 vec31 = sourcePlayer.position().vectorTo(targetPlayer.position()).normalize();
		vec31 = new Vec3(vec31.x, 0.0D, vec31.z);
		boolean isPointingAtBody = hitVector.y >= 0.9D && hitVector.y < 1.6D;
		boolean isPointingAtBack = vec31.dot(targetPlayerViewVector) > 0.0D;
		if (!isPointingAtBody || !isPointingAtBack) {
			return InteractionResult.PASS;
		}
		if (targetPlayer.level().isClientSide()) {
			ClientPlayNetworking.send(new AnotherPlayerBackpackOpenPayload(targetPlayer.getId())); // client-only class, only executed on client
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	private static void onWorldTick(ServerLevel level) {

		Identifier dimensionKey = level.dimension().identifier();
		boolean runSlownessLogic = Config.SERVER.nerfsConfig.tooManyBackpacksSlowness.get();
		boolean runDedupeLogic = !Config.SERVER.tickDedupeLogicDisabled.get();
		if ((!runSlownessLogic && !runDedupeLogic) || nextBackpackCheckTime.getOrDefault(dimensionKey, 0L) > level.getGameTime()) {
			return;
		}
		nextBackpackCheckTime.put(dimensionKey, level.getGameTime() + BACKPACK_CHECK_COOLDOWN);

		Map<UUID, IBackpackWrapper> backpackIds = new HashMap<>();

		level.players().forEach(player -> {
			Set<ItemStack> allBackpacks = new HashSet<>();
			PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, handlerName, identifier, slot) -> {
				if (runSlownessLogic) {
					allBackpacks.add(backpack);
				}
				if (runDedupeLogic && LinkedStorageStackLifecycle.classifyEndpoint(backpack) != LinkedStorageEndpointStackState.ENDPOINT) {
					addBackpackIdIfUniqueOrDedupe(backpackIds, BackpackWrapper.fromStackNoUuidCache(backpack));
				}
				return false;
			});
			if (runSlownessLogic) {
				int maxNumberOfBackpacks = Config.SERVER.nerfsConfig.maxNumberOfBackpacks.get();
				if (allBackpacks.size() > maxNumberOfBackpacks) {
					int numberOfSlownessLevels = Math.min(10, (int) Math
							.ceil((allBackpacks.size() - maxNumberOfBackpacks) * Config.SERVER.nerfsConfig.slownessLevelsPerAdditionalBackpack.get()));
					Holder<MobEffect> effect = Config.SERVER.nerfsConfig.getEffect(level.registryAccess());
					player.addEffect(new MobEffectInstance(effect, BACKPACK_CHECK_COOLDOWN * 2, numberOfSlownessLevels - 1, false, false));
				}
			}
		});
	}

	private static void addBackpackIdIfUniqueOrDedupe(Map<UUID, IBackpackWrapper> backpackIds, IBackpackWrapper backpackWrapper) {
		backpackWrapper.getContentsUuid().ifPresent(backpackId -> {
			IBackpackWrapper existingBackpackWrapper = backpackIds.get(backpackId);
			if (existingBackpackWrapper == null || existingBackpackWrapper.getBackpack() == backpackWrapper.getBackpack()) {
				backpackIds.put(backpackId, backpackWrapper);
				return;
			}

			IBackpackWrapper backpackToKeep = UUIDDeduplicator.dedupeBackpackWrappers(existingBackpackWrapper, backpackWrapper);
			backpackIds.put(backpackId, backpackToKeep);
		});
	}

		private static void sendPlayerSettingsToClient(Player player) {
		if (player instanceof ServerPlayer serverPlayer) {
			String name = SophisticatedBackpacks.MOD_ID;
			ServerPlayNetworking.send(serverPlayer, new SyncPlayerSettingsPayload(name, PlayerMainSettingsSavedData.get().get(player.getUUID(), name)));
		}
	}

	private static void onPlayerClone(ServerPlayer player) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}

		PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, inventoryHandlerName, identifier, slot) -> {
			if (LinkedStorageStackLifecycle.classifyEndpoint(backpack) == LinkedStorageEndpointStackState.ENDPOINT) {
				if (LinkedStorageJukeboxPlaybackAnchors.isPlayerAnchor(level, backpack, player.getUUID())) {
					BackpackLinkedStorageResolver.resolvePrimaryCanonicalHost(level, backpack)
							.ifPresent(host -> host.getUpgradeHandler().getTypeWrappers(JukeboxUpgradeItem.TYPE).forEach(jukebox -> jukebox.stop(player)));
					BackpackLinkedStorageResolver.synchronizeRenderProjection(level, backpack);
				}
			} else {
				BackpackWrapper.fromStack(backpack).getUpgradeHandler().getTypeWrappers(JukeboxUpgradeItem.TYPE).forEach(jukebox -> jukebox.stop(player));
			}
			return false;
		});
	}

	private static InteractionResult onBlockClick(Player player, Level level, InteractionHand hand, BlockPos pos, Direction direction) {
		if (level.isClientSide()) {
			return InteractionResult.PASS;
		}
		PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, inventoryHandlerName, identifier, slot) -> {
			IBackpackWrapper wrapper = BackpackLinkedStorageResolver.resolveForGlobalUpgradeProcessing(player.level(), backpack);
			for (IBlockClickResponseUpgrade upgrade : wrapper.getUpgradeHandler().getWrappersThatImplement(IBlockClickResponseUpgrade.class)) {
				if (upgrade.onBlockClick(player, pos)) {
					return true;
				}
			}
			return false;
		});
		return InteractionResult.PASS;
	}

	private static InteractionResult onAttackEntity(Player player, Level level, InteractionHand hand, Entity target, @Nullable EntityHitResult hitResult) {
		if (level.isClientSide()) {
			return InteractionResult.PASS;
		}
		PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, inventoryHandlerName, identifier, slot) -> {
			IBackpackWrapper wrapper = BackpackLinkedStorageResolver.resolveForGlobalUpgradeProcessing(player.level(), backpack);
			for (IAttackEntityResponseUpgrade upgrade : wrapper.getUpgradeHandler().getWrappersThatImplement(IAttackEntityResponseUpgrade.class)) {
				if (upgrade.onAttackEntity(player)) {
					return true;
				}
			}
			return false;
		});
		return InteractionResult.PASS;
	}

	// TODO(port): FinalizeSpawn has no Fabric event; call from a mixin on Mob#finalizeSpawn
	public static void onLivingSpecialSpawn(LivingEntity entity, ServerLevelAccessor level, EntitySpawnReason spawnType) {
		if (level.isClientSide()) {
			return;
		}
		if (entity instanceof Monster monster && monster.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
			EntityBackpackAdditionHandler.handleBackpackAdditionOnSpawn(monster, level, spawnType);
		}
	}

	// TODO(port): LivingDropsEvent has no Fabric event; call from a mixin on LivingEntity#dropAllDeathLoot
	public static void onLivingDrops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops) {
		if (entity.level().isClientSide()) {
			return;
		}
		EntityBackpackAdditionHandler.handleBackpackDrop(entity, source, drops);
	}

	private static void onLivingConversion(Mob previous, Mob converted, ConversionParams params) {
		if (previous.level().isClientSide()) {
			return;
		}
		EntityBackpackAdditionHandler.handleLivingConversionPre(previous);
		EntityBackpackAdditionHandler.handleLivingConversion(previous, converted);
	}

	// TODO(port): EntityMobGriefingEvent has no Fabric event; call from a mixin on Creeper#canDestroyBlocks / GameRules mob griefing check
	public static void onEntityMobGriefing(Entity entity) {
		if (entity.level().isClientSide()) {
			return;
		}
		if (entity instanceof Creeper creeper) {
			EntityBackpackAdditionHandler.removeBeneficialEffects(creeper);
		}
	}

	private static void onEntityLeaveWorld(Entity entity, ServerLevel level) {
		if (!(entity instanceof Monster monster)) {
			return;
		}
		EntityBackpackAdditionHandler.removeBackpackUuid(monster, level);
	}

	private static void onLivingUpdate(Entity entity) {
		if (entity.level().isClientSide() || !(entity instanceof LivingEntity livingEntity)) {
			return;
		}
		EntityBackpackAdditionHandler.onLivingUpdate(livingEntity);
	}

	/**
	 * TODO(port): NeoForge ItemEntityPickupEvent.Pre has no Fabric event; call from a mixin on ItemEntity#playerTouch (HEAD, cancellable).
	 *
	 * @return true if vanilla pickup must be cancelled
	 */
	public static boolean onItemPickup(Player player, ItemEntity itemEntity) {
		ItemStack stack = itemEntity.getItem();
		if (stack.isEmpty() || itemEntity.pickupDelay > 0) {
			return false;
		}

		Level level = player.level();
		AtomicInteger remainingCount = new AtomicInteger(stack.getCount());
		try (Transaction tx = Transaction.openOuter()) {
			ItemVariant resource = ItemVariant.of(stack);
			PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, inventoryHandlerName, identifier, slot) -> {
				IBackpackWrapper wrapper = BackpackLinkedStorageResolver.resolveForGlobalUpgradeProcessing(level, backpack);
				int pickedUpCount = InventoryHelper.runPickupOnPickupResponseUpgrades(level, wrapper.getUpgradeHandler(), resource, remainingCount.get(), tx);
				remainingCount.addAndGet(-pickedUpCount);
				if (pickedUpCount > 0) {
					playPickupSound(level, player);
					player.awardStat(Stats.ITEM_PICKED_UP.get(stack.getItem()), pickedUpCount);
				}
				return remainingCount.get() <= 0;
			}, Config.SERVER.nerfsConfig.onlyWornBackpackTriggersUpgrades.get());
			if (remainingCount.get() < stack.getCount()) {
				tx.commit();
				itemEntity.setItem(resource.toStack(remainingCount.get()));
				return true; // cancelling even when the stack isn't empty at this point to prevent full stack from before pickup to be picked up by player
			}
		}
		return false;
	}

	private static void playPickupSound(Level level, Player player) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
				RandHelper.getRandomMinusOneToOne(level.getRandom()) * 1.4F + 2.0F);
	}

	private static boolean handleBreakBackpackWithInfinityUpgrade(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
		if (!(state.getBlock() instanceof BackpackBlock)) {
			return true;
		}

		if (WorldHelper.getBlockEntity(level, pos, BackpackBlockEntity.class).map(backpackBlockEntity -> backpackBlockEntity
				.getStorageWrapper().getUpgradeHandler().getTypeWrappers(InfinityUpgradeItem.TYPE).stream().anyMatch(w -> !w.checkPermission(player)))
				.orElse(false)) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(
						BackpackTranslationHelper.INSTANCE.translStatusMessage("infinity_upgrade_only_admin_break").withStyle(ChatFormatting.RED));
			}
			return false;
		}
		return true;
	}
}
