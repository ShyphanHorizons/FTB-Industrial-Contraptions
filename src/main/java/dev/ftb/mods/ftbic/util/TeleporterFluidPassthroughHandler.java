package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.machine.TeleporterBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Exposes teleporter send tank for filling and receive tank for draining. */
public class TeleporterFluidPassthroughHandler implements IFluidHandler {
	public static final int SEND_TANK = 0;
	public static final int RECEIVE_TANK = 1;
	private final TeleporterBlockEntity teleporter;
	public TeleporterFluidPassthroughHandler(TeleporterBlockEntity teleporter) { this.teleporter = teleporter; }

	@Override public int getTanks() { return 2; }
	@Override public FluidStack getFluidInTank(int tank) {
		if (tank == SEND_TANK && teleporter.sendFluid != Fluids.EMPTY && teleporter.sendFluidAmount > 0)
			return new FluidStack(teleporter.sendFluid, teleporter.sendFluidAmount);
		if (tank == RECEIVE_TANK && teleporter.receiveFluid != Fluids.EMPTY && teleporter.receiveFluidAmount > 0)
			return new FluidStack(teleporter.receiveFluid, teleporter.receiveFluidAmount);
		return FluidStack.EMPTY;
	}
	@Override public int getTankCapacity(int tank) {
		return tank == SEND_TANK || tank == RECEIVE_TANK ? TeleporterBlockEntity.TANK_CAPACITY : 0;
	}
	@Override public boolean isFluidValid(int tank, FluidStack stack) { return tank == SEND_TANK && !stack.isEmpty(); }

	@Override public int fill(FluidStack resource, FluidAction action) {
		if (!isFluidValid(SEND_TANK, resource)) return 0;
		Fluid current = teleporter.sendFluid;
		if (current != Fluids.EMPTY && current != resource.getFluid()) return 0;
		int inserted = Math.min(resource.getAmount(), Math.max(0, TeleporterBlockEntity.TANK_CAPACITY - teleporter.sendFluidAmount));
		if (inserted > 0 && action.execute()) {
			teleporter.sendFluid = resource.getFluid();
			teleporter.sendFluidAmount += inserted;
			teleporter.setChanged();
		}
		return inserted;
	}

	@Override public FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || teleporter.receiveFluid == Fluids.EMPTY || resource.getFluid() != teleporter.receiveFluid) return FluidStack.EMPTY;
		return drain(resource.getAmount(), action);
	}

	@Override public FluidStack drain(int maxDrain, FluidAction action) {
		if (maxDrain <= 0 || teleporter.receiveFluid == Fluids.EMPTY || teleporter.receiveFluidAmount <= 0) return FluidStack.EMPTY;
		int extracted = Math.min(maxDrain, teleporter.receiveFluidAmount);
		FluidStack result = new FluidStack(teleporter.receiveFluid, extracted);
		if (action.execute()) {
			teleporter.receiveFluidAmount -= extracted;
			if (teleporter.receiveFluidAmount == 0) teleporter.receiveFluid = Fluids.EMPTY;
			teleporter.setChanged();
		}
		return result;
	}
}
