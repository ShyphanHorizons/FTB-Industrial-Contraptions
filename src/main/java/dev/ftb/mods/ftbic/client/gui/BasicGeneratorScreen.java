package dev.ftb.mods.ftbic.client.gui;

import dev.ftb.mods.ftbic.integration.jei.ClientRecipeCache;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import dev.ftb.mods.ftbic.screen.BasicGeneratorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BasicGeneratorScreen extends ElectricBlockScreen<BasicGeneratorMenu> {
	public BasicGeneratorScreen(BasicGeneratorMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
		energyX = 99;
		energyY = 27;
		drawDefaultArrow = false;
	}

	@Override
	protected void renderOverlays(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		drawFuel(g, leftPos + 63, topPos + 27, this.menu.getFuelBar());
		drawSlot(g, leftPos + 61, topPos + 43);
	}

	@Override
	protected void renderOverlayTooltips(GuiGraphics g, int mouseX, int mouseY) {
		if (isIn(mouseX, mouseY, leftPos + 63, topPos + 27, 14, 14)) {
			int ticks = this.menu.getFuelTicksRemaining();
			double seconds = ticks / 20.0;
			g.renderTooltip(this.font, 
					Component.literal(String.format("Burn time: %.1fs. Click to show fuels.", seconds)),
					mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int mx = (int) mouseX;
		int my = (int) mouseY;
		if (isIn(mx, my, leftPos + 63, topPos + 27, 14, 14)) {
			ClientRecipeCache.showRecipesForType(FTBICRecipes.BASIC_GENERATOR_FUEL.get());
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}
}
