package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.everlasting;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.UUIDDeduplicator;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageResolver;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import org.jspecify.annotations.Nullable;

@SuppressWarnings("java:S2160") // no need to override equals, the default implementation is good
public class EverlastingBackpackItemEntity extends ItemEntity {
	private boolean wasFloatingUp = false;

	public EverlastingBackpackItemEntity(EntityType<? extends ItemEntity> type, Level level) {
		super(type, level);
		setUnlimitedLifetime(); // set to not despawn
		setInvulnerable(true); // lava, fire and other damage can't hurt it (ItemEntity#hurtServer checks isInvulnerableToBase)
	}

	/**
	 * Builds the everlasting replacement for an item entity holding a backpack with the everlasting upgrade, or returns null
	 * when the entity should stay as it is. Mirrors NeoForge's IItemExtension#createEntity; ServerLevelMixin calls it.
	 */
	@Nullable
	public static EverlastingBackpackItemEntity replacementFor(ItemEntity itemEntity) {
		ItemStack stack = itemEntity.getItem();
		if (!(stack.getItem() instanceof BackpackItem) || !(itemEntity.level() instanceof ServerLevel level)) {
			return null;
		}

		UUIDDeduplicator.dedupeBackpackItemEntityInArea(itemEntity);
		if (BackpackLinkedStorageResolver.resolveForGlobalUpgradeProcessing(level, stack).getUpgradeHandler()
				.getTypeWrappers(EverlastingUpgradeItem.TYPE).isEmpty()) {
			return null;
		}

		EverlastingBackpackItemEntity everlasting = ModItems.EVERLASTING_BACKPACK_ITEM_ENTITY.get().create(level, EntitySpawnReason.EVENT);
		if (everlasting == null) {
			return null;
		}
		everlasting.setPos(itemEntity.getX(), itemEntity.getY(), itemEntity.getZ());
		everlasting.setItem(stack);
		if (itemEntity.hasPickUpDelay()) {
			everlasting.setDefaultPickUpDelay();
		} else {
			everlasting.setNoPickUpDelay();
		}
		if (itemEntity.getOwner() != null) {
			everlasting.setThrower(itemEntity.getOwner());
		}
		everlasting.setDeltaMovement(itemEntity.getDeltaMovement());
		return everlasting;
	}

	@Override
	public void tick() {
		if (!level().isClientSide()) {
			double d0 = getX() + 0.5F - random.nextFloat();
			double d1 = getY() + random.nextFloat() * 0.5F;
			double d2 = getZ() + 0.5F - random.nextFloat();
			ServerLevel serverLevel = (ServerLevel) level();
			if (random.nextInt(20) == 0) {
				serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, d0, d1, d2, 0, 0, 0.1D, 0, 1f);
			}
		}
		if (!isNoGravity()) {
			if (isInWater() || isInLava()) {
				onInsideBubbleColumn(false);
				wasFloatingUp = true;
			} else if (wasFloatingUp) {
				setNoGravity(true);
				setDeltaMovement(Vec3.ZERO);
			}
		}
		super.tick();
	}

	@Override
	public boolean isInWater() {
		return getY() < level().getMinY() + 1 || super.isInWater();
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public boolean ignoreExplosion(Explosion explosion) {
		return true;
	}

	@Override
	protected void onBelowWorld() {
		// do nothing as the only thing that vanilla does here is remove entity from world, but it can't for this
	}
}
