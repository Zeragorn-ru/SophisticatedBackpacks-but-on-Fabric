package net.p3pp3rf1y.sophisticatedbackpacks.api;

import org.jspecify.annotations.Nullable;

public interface IEnergyHandlerUpgradeWrapper {
	// TODO(port): energy - team.reborn.energy is not available on Fabric; EnergyHandler replaced by Object placeholder
	@Nullable
	Object wrapStorage(@Nullable Object energyStorage);
}
