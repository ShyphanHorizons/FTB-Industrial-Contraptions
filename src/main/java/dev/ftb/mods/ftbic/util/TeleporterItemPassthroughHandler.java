package dev.ftb.mods.ftbic.util;

import dev.ftb.mods.ftbic.block.entity.machine.TeleporterBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Exposes the send buffers as insert-only slots and receive buffers as extract-only slots. */
public class TeleporterItemPassthroughHandler implements IItemHandler {
	private final TeleporterBlockEntity teleporter;
	public TeleporterItemPassthroughHandler(TeleporterBlockEntity teleporter) { this.teleporter = teleporter; }

	@Override public int getSlots() { return teleporter.getItemSlotCount(); }
	@Override public ItemStack getStackInSlot(int slot) { return teleporter.getSlot(slot).copy(); }

	@Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (!teleporter.isSendSlot(slot) || stack.isEmpty()) return stack;
		ItemStack existing = teleporter.sendItems[slot];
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
			teleporter.sendItems[slot] = updated;
			teleporter.setChanged();
		}
		return remainder;
	}

	@Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (!teleporter.isReceiveSlot(slot) || amount <= 0) return ItemStack.EMPTY;
		int index = slot - TeleporterBlockEntity.SEND_SLOTS;
		ItemStack existing = teleporter.receiveItems[index];
		if (existing.isEmpty()) return ItemStack.EMPTY;
		int extracted = Math.min(amount, existing.getCount());
		ItemStack result = existing.copyWithCount(extracted);
		if (!simulate) {
			ItemStack remainder = existing.copy();
			remainder.shrink(extracted);
			teleporter.receiveItems[index] = remainder.isEmpty() ? ItemStack.EMPTY : remainder;
			teleporter.setChanged();
		}
		return result;
	}

	@Override public int getSlotLimit(int slot) {
		return teleporter.isSendSlot(slot) || teleporter.isReceiveSlot(slot) ? 64 : 0;
	}
	@Override public boolean isItemValid(int slot, ItemStack stack) { return teleporter.isSendSlot(slot); }
}
