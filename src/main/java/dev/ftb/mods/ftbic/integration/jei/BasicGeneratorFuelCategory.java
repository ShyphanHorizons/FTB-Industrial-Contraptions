package dev.ftb.mods.ftbic.integration.jei;

import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.item.FTBICItems;
import dev.ftb.mods.ftbic.recipe.BasicGeneratorFuelRecipe;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class BasicGeneratorFuelCategory extends AbstractRecipeCategory<BasicGeneratorFuelRecipe> {
	public static final int WIDTH = 148;
	public static final int HEIGHT = 26;

	public BasicGeneratorFuelCategory(IGuiHelper helper) {
		super(jeiType(),
				Component.translatable("block.ftbic.basic_generator"),
				helper.createDrawableItemStack(new ItemStack(FTBICElectricBlocks.BASIC_GENERATOR.item.get())),
				WIDTH, HEIGHT);
	}

	@SuppressWarnings("unchecked")
	private static RecipeType<BasicGeneratorFuelRecipe> jeiType() {
		return RecipeType.create("ftbic", "basic_generator_fuel", BasicGeneratorFuelRecipe.class);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, BasicGeneratorFuelRecipe recipe, IFocusGroup focuses) {
		builder.addInputSlot(4, 4)
				.setStandardSlotBackground()
				.addIngredients(recipe.ingredient());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, BasicGeneratorFuelRecipe recipe, IFocusGroup focuses) {
		int ticks = recipe.ticks();
		double seconds = ticks / 20.0D;
		double zapsPerTick = FTBICItems.safeGet(
				FTBICConfig.MACHINES.BASIC_GENERATOR_OUTPUT, 10D);
		long totalZaps = Math.round(zapsPerTick * ticks);

		builder.addAnimatedRecipeFlame(300).setPosition(26, 5);

		builder.addText(Component.literal(String.format("%.1fs @ %.0f z/t", seconds, zapsPerTick)), 100, 9)
				.setPosition(44, 3)
				.setColor(0xFF404040);
		builder.addText(Component.literal(String.format("= %,d zaps", totalZaps)), 100, 9)
				.setPosition(44, 14)
				.setColor(0xFF0A7F0A);
	}
}
