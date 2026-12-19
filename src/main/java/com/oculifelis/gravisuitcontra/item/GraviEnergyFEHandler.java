package com.oculifelis.gravisuitcontra.item;

import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** FE bridge for GraviSuit gear; the backing item uses FTBIC's native energy component. */
public final class GraviEnergyFEHandler implements IEnergyStorage {
    private final ItemStack stack;
    private final EnergyItemHandler handler;

    public GraviEnergyFEHandler(ItemStack stack, EnergyItemHandler handler) {
        this.stack = stack;
        this.handler = handler;
    }

    @Override public int receiveEnergy(int maxReceive, boolean simulate) {
        return (int) Math.floor(handler.insertEnergy(stack, Math.max(0, maxReceive), simulate));
    }
    @Override public int extractEnergy(int maxExtract, boolean simulate) {
        return (int) Math.floor(handler.extractEnergy(stack, Math.max(0, maxExtract), simulate));
    }
    @Override public int getEnergyStored() {
        return (int) Math.floor(handler.getEnergy(stack));
    }
    @Override public int getMaxEnergyStored() {
        return (int) Math.floor(handler.getEnergyCapacity(stack));
    }
    @Override public boolean canExtract() { return handler.canExtractEnergy(); }
    @Override public boolean canReceive() { return handler.canInsertEnergy(); }
}
