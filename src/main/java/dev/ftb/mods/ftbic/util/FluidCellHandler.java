package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.item.FluidCellItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** Per-stack fluid capability for the reusable fluid cell item. */
public class FluidCellHandler implements IFluidHandlerItem {
	private final ItemStack container;

	public FluidCellHandler(ItemStack container) { this.container = container; }
	@Override public ItemStack getContainer() { return container; }
	@Override public int getTanks() { return 1; }

	private FluidStack stored() { return FluidCellItem.getStored(container); }

	@Override public FluidStack getFluidInTank(int tank) {
		return tank == 0 ? stored().copy() : FluidStack.EMPTY;
	}
	@Override public int getTankCapacity(int tank) { return tank == 0 ? FluidCellItem.capacity() : 0; }
	@Override public boolean isFluidValid(int tank, FluidStack stack) {
		if (tank != 0 || stack.isEmpty()) return false;
		FluidStack current = stored();
		return current.isEmpty() || current.getFluid() == stack.getFluid();
	}

	@Override public int fill(FluidStack resource, FluidAction action) {
		if (!isFluidValid(0, resource)) return 0;
		FluidStack current = stored();
		int inserted = Math.min(resource.getAmount(), Math.max(0, FluidCellItem.capacity() - current.getAmount()));
		if (inserted > 0 && action.execute()) {
			FluidCellItem.setStored(container, new FluidStack(resource.getFluid(), current.getAmount() + inserted));
		}
		return inserted;
	}

	@Override public FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty()) return FluidStack.EMPTY;
		FluidStack current = stored();
		if (current.isEmpty() || current.getFluid() != resource.getFluid()) return FluidStack.EMPTY;
		return drain(resource.getAmount(), action);
	}

	@Override public FluidStack drain(int maxDrain, FluidAction action) {
		if (maxDrain <= 0) return FluidStack.EMPTY;
		FluidStack current = stored();
		if (current.isEmpty()) return FluidStack.EMPTY;
		int extracted = Math.min(maxDrain, current.getAmount());
		FluidStack result = new FluidStack(current.getFluid(), extracted);
		if (action.execute()) {
			int remaining = current.getAmount() - extracted;
			FluidCellItem.setStored(container, remaining > 0
					? new FluidStack(current.getFluid(), remaining)
					: FluidStack.EMPTY);
		}
		return result;
	}
}
