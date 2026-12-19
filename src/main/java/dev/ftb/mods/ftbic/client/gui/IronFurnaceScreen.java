package dev.ftb.mods.ftbic.client.gui;

import dev.ftb.mods.ftbic.integration.jei.ClientRecipeCache;
import dev.ftb.mods.ftbic.screen.IronFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;

public class IronFurnaceScreen extends AbstractContainerScreen<IronFurnaceMenu> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/furnace.png");
	private static final ResourceLocation LIT_PROGRESS_SPRITE = ResourceLocation.fromNamespaceAndPath("minecraft", "container/furnace/lit_progress");
	private static final ResourceLocation BURN_PROGRESS_SPRITE = ResourceLocation.fromNamespaceAndPath("minecraft", "container/furnace/burn_progress");

	public IronFurnaceScreen(IronFurnaceMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
	}

	@Override
	protected void init() {
		super.init();
		titleLabelX = (imageWidth - font.width(title)) / 2;
	}

	@Override
	protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
		int xo = leftPos;
		int yo = topPos;
		g.blit(TEXTURE, xo, yo, 0F, 0F, imageWidth, imageHeight, 256, 256);
		if (menu.isLit()) {
			int h = Mth.ceil(menu.getLitProgress() * 13F) + 1;
			g.blitSprite(LIT_PROGRESS_SPRITE, 14, 14, 0, 14 - h, xo + 56, yo + 36 + 14 - h, 14, h);
		}
		int w = Mth.ceil(menu.getBurnProgress() * 24F);
		g.blitSprite(BURN_PROGRESS_SPRITE, 24, 16, 0, 0, xo + 79, yo + 34, w, 16);
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
		super.renderTooltip(g, mouseX, mouseY);
		if (isInArrow(mouseX, mouseY)) {
			int pct = Math.round(menu.getBurnProgress() * 100F);
			g.renderTooltip(this.font, Component.literal("Progress: " + pct + "%. Click to show recipes."), mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int mx = (int) mouseX;
		int my = (int) mouseY;
		if (isInArrow(mx, my)) {
			ClientRecipeCache.showRecipesForTypes(List.of(RecipeType.SMELTING));
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	private boolean isInArrow(int mx, int my) {
		return mx >= leftPos + 79 && mx < leftPos + 79 + 24 && my >= topPos + 34 && my < topPos + 34 + 16;
	}
}
