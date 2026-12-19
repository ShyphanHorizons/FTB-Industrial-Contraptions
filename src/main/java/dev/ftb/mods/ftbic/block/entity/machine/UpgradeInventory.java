package dev.ftb.mods.ftbic.block.entity.machine;

import dev.ftb.mods.ftbic.block.entity.ElectricBlockEntity;
import dev.ftb.mods.ftbic.item.UpgradeItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class UpgradeInventory {
	public final ElectricBlockEntity entity;
	public final int limit;
	private final NonNullList<ItemStack> stacks;

	public UpgradeInventory(ElectricBlockEntity e, int slots, int stackLimit) {
		entity = e;
		limit = stackLimit;
		stacks = NonNullList.withSize(slots, ItemStack.EMPTY);
	}

	public int getSlots() {
		return stacks.size();
	}

	public ItemStack getStackInSlot(int slot) {
		return stacks.get(slot);
	}

	public void setStackInSlot(int slot, ItemStack stack) {
		stacks.set(slot, stack == null ? ItemStack.EMPTY : stack);
		onContentsChanged(slot);
	}

	public boolean isItemValid(int slot, ItemStack stack) {
		return stack.getItem() instanceof UpgradeItem;
	}

	public int getSlotLimit(int slot) {
		return limit;
	}

	protected void onContentsChanged(int slot) {
		if (entity.hasLevel() && !entity.getLevel().isClientSide()) {
			entity.initProperties();
			entity.upgradesChanged();
			entity.setChanged();
		}
	}

	public int countUpgrades(Item item) {
		int count = 0;
		for (ItemStack stack : stacks) {
			if (stack.getItem() == item) count += stack.getCount();
		}
		return count;
	}

	public void serialize(CompoundTag tag, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack stack = stacks.get(i);
			if (!stack.isEmpty()) {
				CompoundTag entry = new CompoundTag();
				entry.putInt("Slot", i);
				entry.put("Stack", stack.save(registries));
				list.add(entry);
			}
		}
		tag.put("Items", list);
	}

	public void deserialize(CompoundTag tag, HolderLookup.Provider registries) {
		for (int i = 0; i < stacks.size(); i++) stacks.set(i, ItemStack.EMPTY);
		ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag entry = list.getCompound(i);
			int slot = entry.getInt("Slot");
			if (slot >= 0 && slot < stacks.size()) {
				ItemStack.parse(registries, entry.getCompound("Stack")).ifPresent(stack -> stacks.set(slot, stack));
			}
		}
	}

}
