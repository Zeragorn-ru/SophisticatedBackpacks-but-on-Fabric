package net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper;

import net.p3pp3rf1y.sophisticatedbackpacks.util.TestItems;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeWrapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BackpackFluidHandlerTest {
	private static FluidVariant WATER;
	private static final int AMOUNT = 1_000;

	@BeforeAll
	static void setup() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Bootstrap.validate();
		bindTestComponents(Items.EXPERIENCE_BOTTLE, Items.POTION, Items.GLASS_BOTTLE);
		Fluids.WATER.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
		WATER = FluidVariant.of(Fluids.WATER);
	}

	private static void bindTestComponents(Item... items) {
		DataComponentMap components = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build();
		for (Item item : items) {
			TestItems.bindMerged(item, components);
		}
	}

	@Test
	void insertAlwaysVoidsMatchingFluidBeforeFillingTanks() {
		TankUpgradeWrapper tank = mock(TankUpgradeWrapper.class);
		VoidUpgradeWrapper voidUpgrade = mockVoidUpgrade(VoidType.ALWAYS);
		BackpackFluidHandler fluidHandler = fluidHandler(List.of(tank), List.of(voidUpgrade));

		int inserted;
		try (Transaction tx = Transaction.openOuter()) {
			inserted = (int) fluidHandler.insert(0, WATER, AMOUNT, tx, false);
		}

		assertEquals(AMOUNT, inserted);
		verify(tank, never()).insert(any(), anyLong(), any(), anyBoolean());
	}

	@Test
	void insertSlotOverflowFillsOnlyOneTankAndVoidsRemainder() {
		TankUpgradeWrapper firstTank = mock(TankUpgradeWrapper.class);
		TankUpgradeWrapper secondTank = mock(TankUpgradeWrapper.class);
		when(firstTank.getContents()).thenReturn(new ResourceAmount<>(FluidVariant.blank(), 0L));
		when(secondTank.getContents()).thenReturn(new ResourceAmount<>(FluidVariant.blank(), 0L));
		when(firstTank.insert(any(), eq((long) AMOUNT), any(), eq(false))).thenReturn(500L);
		VoidUpgradeWrapper voidUpgrade = mockVoidUpgrade(VoidType.SLOT_OVERFLOW);
		BackpackFluidHandler fluidHandler = fluidHandler(List.of(firstTank, secondTank), List.of(voidUpgrade));

		int inserted;
		try (Transaction tx = Transaction.openOuter()) {
			inserted = (int) fluidHandler.insert(0, WATER, AMOUNT, tx, false);
		}

		assertEquals(AMOUNT, inserted);
		verify(firstTank).insert(eq(WATER), eq((long) AMOUNT), any(), eq(false));
		verify(secondTank, never()).insert(any(), anyLong(), any(), anyBoolean());
	}

	@Test
	void insertStorageOverflowReportsVoidedRemainderAsInserted() {
		TankUpgradeWrapper tank = mock(TankUpgradeWrapper.class);
		when(tank.insert(any(), eq((long) AMOUNT), any(), eq(false))).thenReturn(500L);
		VoidUpgradeWrapper voidUpgrade = mockVoidUpgrade(VoidType.STORAGE_OVERFLOW);
		BackpackFluidHandler fluidHandler = fluidHandler(List.of(tank), List.of(voidUpgrade));

		int inserted;
		try (Transaction tx = Transaction.openOuter()) {
			inserted = (int) fluidHandler.insert(0, WATER, AMOUNT, tx, false);
		}

		assertEquals(AMOUNT, inserted);
	}

	private static BackpackFluidHandler fluidHandler(List<TankUpgradeWrapper> tanks, List<VoidUpgradeWrapper> voidUpgrades) {
		IStorageWrapper storageWrapper = mock(IStorageWrapper.class);
		UpgradeHandler upgradeHandler = mock(UpgradeHandler.class);
		when(storageWrapper.getUpgradeHandler()).thenReturn(upgradeHandler);
		when(upgradeHandler.getTypeWrappers(TankUpgradeItem.TYPE)).thenReturn(tanks);
		when(upgradeHandler.getTypeWrappers(VoidUpgradeItem.TYPE)).thenReturn(voidUpgrades);
		for (TankUpgradeWrapper tank : tanks) {
			when(tank.getResource()).thenReturn(FluidVariant.blank());
		}
		return new BackpackFluidHandler(storageWrapper);
	}

	private static VoidUpgradeWrapper mockVoidUpgrade(VoidType voidType) {
		VoidUpgradeWrapper voidUpgrade = mock(VoidUpgradeWrapper.class);
		when(voidUpgrade.shouldVoidFluid(any(), eq(voidType))).thenReturn(true);
		return voidUpgrade;
	}
}
