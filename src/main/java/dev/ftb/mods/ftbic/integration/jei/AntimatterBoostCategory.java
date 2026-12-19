package dev.ftb.mods.ftbic.integration.jei;

import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.recipe.AntimatterBoostRecipe;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class AntimatterBoostCategory extends AbstractRecipeCategory<AntimatterBoostRecipe> {
	public static final int WIDTH = 110;
	public static final int HEIGHT = 26;

	public AntimatterBoostCategory(IGuiHelper helper) {
		super(jeiType(),
				Component.translatable("block.ftbic.antimatter_constructor"),
				helper.createDrawableItemStack(new ItemStack(FTBICElectricBlocks.ANTIMATTER_CONSTRUCTOR.item.get())),
				WIDTH, HEIGHT);
	}

	@SuppressWarnings("unchecked")
	private static RecipeType<AntimatterBoostRecipe> jeiType() {
		return RecipeType.create("ftbic", "antimatter_boost", AntimatterBoostRecipe.class);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, AntimatterBoostRecipe recipe, IFocusGroup focuses) {
		builder.addInputSlot(4, 4)
				.setStandardSlotBackground()
				.addIngredients(recipe.ingredient());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, AntimatterBoostRecipe recipe, IFocusGroup focuses) {
		String text = String.format("+%,.0f zaps boost", recipe.boost());
		builder.addText(Component.literal(text), 80, 9)
				.setPosition(26, 9)
				.setColor(0xFF0A7F0A);
	}
}
