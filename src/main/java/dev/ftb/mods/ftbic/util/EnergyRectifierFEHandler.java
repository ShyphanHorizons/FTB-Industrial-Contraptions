package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.storage.EnergyRectifierBlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;

public class EnergyRectifierFEHandler implements IEnergyStorage {
	private final EnergyRectifierBlockEntity be;

	public EnergyRectifierFEHandler(EnergyRectifierBlockEntity be) {
		this.be = be;
	}

	@Override public int getEnergyStored() {
		return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, be.feBuffer));
	}
	@Override public int getMaxEnergyStored() {
		return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, be.getFeBufferCapacity()));
	}
	@Override public int receiveEnergy(int maxReceive, boolean simulate) {
		if (maxReceive <= 0 || be.isBurnt()) return 0;
		long accepted = be.insertFE(maxReceive, simulate);
		return (int) Math.min(Integer.MAX_VALUE, accepted);
	}
	@Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
	@Override public boolean canExtract() { return false; }
	@Override public boolean canReceive() { return !be.isBurnt() && be.feBuffer < be.getFeBufferCapacity(); }
}
