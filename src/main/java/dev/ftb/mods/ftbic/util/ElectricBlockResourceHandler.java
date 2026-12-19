package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.ElectricBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Automation view of a machine: inputs accept items and outputs are extract-only. */
public class ElectricBlockResourceHandler implements IItemHandler {
	private final ElectricBlockEntity be;

	public ElectricBlockResourceHandler(ElectricBlockEntity be) { this.be = be; }

	@Override public int getSlots() { return be.getSlotCount(); }

	@Override public ItemStack getStackInSlot(int slot) {
		return slot < 0 || slot >= getSlots() ? ItemStack.EMPTY : be.getStackInSlot(slot).copy();
	}

	@Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty() || slot < 0 || slot >= be.inputItems.length || !be.isItemValid(slot, stack)) return stack;
		ItemStack existing = be.getStackInSlot(slot);
		int limit = Math.min(64, stack.getMaxStackSize());
		if (!existing.isEmpty()) {
			if (!ItemStack.isSameItemSameComponents(existing, stack)) return stack;
			limit = Math.min(limit, existing.getMaxStackSize());
		}
		int accepted = Math.min(stack.getCount(), limit - existing.getCount());
		if (accepted <= 0) return stack;
		ItemStack remainder = stack.copy();
		remainder.shrink(accepted);
		if (!simulate) {
			ItemStack updated = existing.isEmpty() ? stack.copyWithCount(accepted) : existing.copy();
			if (!existing.isEmpty()) updated.grow(accepted);
			be.setStackInSlot(slot, updated);
		}
		return remainder;
	}

	@Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (slot < be.inputItems.length || slot >= getSlots() || amount <= 0 || !be.isSlotExtractable(slot)) return ItemStack.EMPTY;
		ItemStack existing = be.getStackInSlot(slot);
		if (existing.isEmpty()) return ItemStack.EMPTY;
		int extracted = Math.min(amount, existing.getCount());
		ItemStack result = existing.copyWithCount(extracted);
		if (!simulate) {
			ItemStack remaining = existing.copy();
			remaining.shrink(extracted);
			be.setStackInSlot(slot, remaining.isEmpty() ? ItemStack.EMPTY : remaining);
		}
		return result;
	}

	@Override public int getSlotLimit(int slot) { return slot >= 0 && slot < be.inputItems.length ? 64 : 0; }
	@Override public boolean isItemValid(int slot, ItemStack stack) {
		return slot >= 0 && slot < be.inputItems.length && be.isItemValid(slot, stack);
	}
}
