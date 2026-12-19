package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.generator.GeothermalGeneratorBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class GeothermalTankHandler implements IFluidHandler {
	private final GeothermalGeneratorBlockEntity be;
	public GeothermalTankHandler(GeothermalGeneratorBlockEntity be) { this.be = be; }

	@Override public int getTanks() { return 1; }
	@Override public FluidStack getFluidInTank(int tank) {
		return tank == 0 && be.fluidAmount > 0 ? new FluidStack(Fluids.LAVA, be.fluidAmount) : FluidStack.EMPTY;
	}
	@Override public int getTankCapacity(int tank) {
		return tank == 0 ? be.getTankCapacity() : 0;
	}
	@Override public boolean isFluidValid(int tank, FluidStack stack) {
		return tank == 0 && !stack.isEmpty() && stack.getFluid() == Fluids.LAVA;
	}
	@Override public int fill(FluidStack resource, FluidAction action) {
		if (!isFluidValid(0, resource)) return 0;
		int inserted = Math.min(resource.getAmount(), Math.max(0, be.getTankCapacity() - be.fluidAmount));
		if (inserted > 0 && action.execute()) {
			be.fluidAmount += inserted;
			be.setChanged();
		}
		return inserted;
	}
	@Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
	@Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
}
