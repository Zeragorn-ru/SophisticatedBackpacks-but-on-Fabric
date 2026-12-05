package net.p3pp3rf1y.sophisticatedbackpacks.api;

import org.jspecify.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

public interface IEnergyHandlerUpgradeWrapper {
	@Nullable
	EnergyStorage wrapStorage(@Nullable EnergyStorage energyStorage);
}
