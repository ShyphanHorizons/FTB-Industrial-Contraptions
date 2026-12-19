package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.ElectricBlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Forge/NeoForge 1.21.1 FE bridge for FTBIC's internal zap energy.
 * The conversion and fuse-overload rules intentionally match the native network handler.
 */
public class ElectricBlockEnergyHandler implements IEnergyStorage {
	private final ElectricBlockEntity be;
	private final boolean canInsert;
	private final boolean canExtract;

	public ElectricBlockEnergyHandler(ElectricBlockEntity be) {
		this(be, true, true);
	}

	public ElectricBlockEnergyHandler(ElectricBlockEntity be, boolean canInsert, boolean canExtract) {
		this.be = be;
		this.canInsert = canInsert;
		this.canExtract = canExtract;
	}

	@Override
	public int getEnergyStored() {
		double fe = be.getEnergy() * ZapFEConversion.rate();
		return fe >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, (int) fe);
	}

	@Override
	public int getMaxEnergyStored() {
		double fe = be.getEnergyCapacity() * ZapFEConversion.rate();
		return fe >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, (int) fe);
	}

	@Override
	public int receiveEnergy(int maxReceive, boolean simulate) {
		if (!canInsert || maxReceive <= 0 || be.isBurnt()) return 0;
		double maxInput = be.getMaxInputEnergy();
		if (maxInput <= 0D) return 0;
		double asZaps = ZapFEConversion.feToZapsFloor(maxReceive);
		if (asZaps > maxInput && be.canBurn()) {
			if (!simulate) {
				be.setBurnt(true);
				be.setChanged();
			}
			return maxReceive;
		}
		double acceptable = Math.min(Math.min(asZaps, maxInput), be.getEnergyCapacity() - be.getEnergy());
		if (acceptable <= 0D) return 0;
		int accepted = ZapFEConversion.zapsToFEFloor(acceptable);
		if (!simulate && accepted > 0) {
			be.setEnergyRaw(be.getEnergy() + ZapFEConversion.feToZapsFloor(accepted));
			be.setChanged();
		}
		return accepted;
	}

	@Override
	public int extractEnergy(int maxExtract, boolean simulate) {
		if (!canExtract || maxExtract <= 0 || be.getEnergy() <= 0D) return 0;
		double maxOutput = be.getMaxOutputEnergy();
		double asZaps = ZapFEConversion.feToZapsFloor(maxExtract);
		double extractable = Math.min(Math.min(asZaps, maxOutput), be.getEnergy());
		if (extractable <= 0D) return 0;
		int extracted = ZapFEConversion.zapsToFEFloor(extractable);
		if (!simulate && extracted > 0) {
			be.setEnergyRaw(be.getEnergy() - ZapFEConversion.feToZapsFloor(extracted));
			be.setChanged();
		}
		return extracted;
	}

	@Override public boolean canExtract() { return canExtract; }
	@Override public boolean canReceive() { return canInsert && !be.isBurnt(); }
}
