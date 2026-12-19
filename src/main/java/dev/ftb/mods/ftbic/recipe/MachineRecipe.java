package dev.ftb.mods.ftbic.recipe;

import dev.ftb.mods.ftbic.util.IngredientWithCount;
import dev.ftb.mods.ftbic.util.StackWithChance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;
import net.minecraft.core.HolderLookup;

public class MachineRecipe implements Recipe<NoInput> {
	public final MachineRecipeType machineType;
	public final List<IngredientWithCount> inputs;
	public final List<SizedFluidIngredient> inputFluids;
	public final List<StackWithChance> outputs;
	public final List<FluidStack> outputFluids;
	public final double processingTime;
	public final boolean hideFromJEI;

	public MachineRecipe(MachineRecipeType machineType,
			List<IngredientWithCount> inputs,
			List<SizedFluidIngredient> inputFluids,
			List<StackWithChance> outputs,
			List<FluidStack> outputFluids,
			double processingTime,
			boolean hideFromJEI) {
		this.machineType = machineType;
		this.inputs = inputs;
		this.inputFluids = inputFluids;
		this.outputs = outputs;
		this.outputFluids = outputFluids;
		this.processingTime = processingTime;
		this.hideFromJEI = hideFromJEI;
	}

	@Override
	public RecipeType<?> getType() {
		return machineType.TYPE.get();
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return machineType.SERIALIZER.get();
	}

	@Override
	public boolean matches(NoInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(NoInput input, HolderLookup.Provider registries) {
		return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).stack();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return assemble(NoInput.INSTANCE, registries);
	}

	@Override
	public String getGroup() {
		return "";
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	public boolean isVisibleJEI() {
		return !hideFromJEI;
	}

}
