package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.machine.PumpBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Pump output is externally drainable, but external systems cannot fill the pump. */
public class PumpTankHandler implements IFluidHandler {
	private final PumpBlockEntity be;
	public PumpTankHandler(PumpBlockEntity be) { this.be = be; }

	@Override public int getTanks() { return 1; }
	@Override public FluidStack getFluidInTank(int tank) {
		return tank == 0 && be.fluidAmount > 0 && be.storedFluid != Fluids.EMPTY
				? new FluidStack(be.storedFluid, be.fluidAmount) : FluidStack.EMPTY;
	}
	@Override public int getTankCapacity(int tank) { return tank == 0 ? be.getTankCapacity() : 0; }
	@Override public boolean isFluidValid(int tank, FluidStack stack) {
		return false;
	}
	@Override public int fill(FluidStack resource, FluidAction action) { return 0; }

	@Override public FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || be.storedFluid == Fluids.EMPTY || resource.getFluid() != be.storedFluid) return FluidStack.EMPTY;
		return drain(resource.getAmount(), action);
	}

	@Override public FluidStack drain(int maxDrain, FluidAction action) {
		if (maxDrain <= 0 || be.storedFluid == Fluids.EMPTY || be.fluidAmount <= 0) return FluidStack.EMPTY;
		int extracted = Math.min(maxDrain, be.fluidAmount);
		FluidStack result = new FluidStack(be.storedFluid, extracted);
		if (action.execute()) {
			be.fluidAmount -= extracted;
			if (be.fluidAmount == 0) be.storedFluid = Fluids.EMPTY;
			be.setChanged();
		}
		return result;
	}
}
