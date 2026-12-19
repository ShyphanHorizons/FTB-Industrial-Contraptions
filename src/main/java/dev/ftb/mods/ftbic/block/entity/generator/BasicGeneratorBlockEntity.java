package dev.ftb.mods.ftbic.block.entity.generator;

import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.recipe.BasicGeneratorFuelRecipe;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import dev.ftb.mods.ftbic.screen.BasicGeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

public class BasicGeneratorBlockEntity extends GeneratorBlockEntity {
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv) {
		return new BasicGeneratorMenu(id, inv, this);
	}

	public int fuelTicks = 0;
	public int maxFuelTicks = 0;

	public BasicGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(FTBICElectricBlocks.BASIC_GENERATOR, pos, state);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt("FuelTicks", fuelTicks);
		tag.putInt("MaxFuelTicks", maxFuelTicks);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		fuelTicks = Math.max(0, tag.getInt("FuelTicks"));
		maxFuelTicks = Math.max(0, tag.getInt("MaxFuelTicks"));
	}

	private int getFuelTicksFor(ItemStack stack) {
		if (stack.isEmpty() || !(level instanceof ServerLevel server)) {
			return 0;
		}
		@SuppressWarnings("unchecked")
		RecipeType<BasicGeneratorFuelRecipe> type =
				(RecipeType<BasicGeneratorFuelRecipe>) (RecipeType<?>) FTBICRecipes.BASIC_GENERATOR_FUEL.get();
		for (RecipeHolder<BasicGeneratorFuelRecipe> holder : server.getRecipeManager().getAllRecipesFor(type)) {
			if (holder.value().ingredient().test(stack)) {
				return holder.value().ticks();
			}
		}
		return 0;
	}

	@Override
	public void handleGeneration() {
		if (fuelTicks > 0) {
			fuelTicks--;
			if (energy < energyCapacity) {
				energy += Math.min(energyCapacity - energy, maxEnergyOutput);
			}
			if (fuelTicks == 0) {
				setChanged();
			}
		}

		if (fuelTicks == 0 && energy < energyCapacity && inputItems.length > 0 && !inputItems[0].isEmpty()) {
			int ticks = getFuelTicksFor(inputItems[0]);
			if (ticks > 0) {
				maxFuelTicks = ticks;
				fuelTicks = ticks;

				Item remainderItem = inputItems[0].getItem().getCraftingRemainingItem();
				ItemStack remainder = remainderItem == null ? ItemStack.EMPTY : new ItemStack(remainderItem);
				if (inputItems[0].getCount() == 1) {
					inputItems[0] = remainder.isEmpty() ? ItemStack.EMPTY : remainder;
				} else {
					inputItems[0].shrink(1);
					if (!remainder.isEmpty() && level != null) {
						Block.popResource(level, worldPosition, remainder);
					}
				}
				active = true;
				setChanged();
			}
		}
	}
}
