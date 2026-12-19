package dev.ftb.mods.ftbic.client.gui;

import dev.ftb.mods.ftbic.FTBIC;
import dev.ftb.mods.ftbic.screen.ElectricBlockMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import dev.ftb.mods.ftbic.screen.BatterySlot;
import dev.ftb.mods.ftbic.screen.PickaxeSlot;
import dev.ftb.mods.ftbic.screen.UpgradeSlot;
import dev.ftb.mods.ftbic.util.FTBICUtils;

public class ElectricBlockScreen<T extends ElectricBlockMenu> extends AbstractContainerScreen<T> {
	public static final ResourceLocation BASE_TEXTURE = FTBIC.id("textures/gui/base.png");

	protected int energyX = -1;
	protected int energyY = -1;
	protected int energyType = 0;

	protected boolean drawDefaultArrow = true;

	public ElectricBlockScreen(T menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	public ElectricBlockScreen(T menu, Inventory inventory, Component title, int width, int height) {
		super(menu, inventory, title, width, height);
	}

	@Override
	protected void init() {
		super.init();
		this.titleLabelX = 8;
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		drawBase(graphics);
		drawDefaultBars(graphics);
		renderOverlays(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
		super.renderTooltip(graphics, mouseX, mouseY);
		extractDefaultTooltips(graphics, mouseX, mouseY);
		renderOverlayTooltips(graphics, mouseX, mouseY);
	}

	protected void renderOverlays(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
	}

	protected void renderOverlayTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
		extractMachineSlotTooltips(graphics, mouseX, mouseY);
	}

	protected void extractMachineSlotTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
		Slot slot = this.hoveredSlot;
		if (slot == null || slot.hasItem()) return;
		if (slot instanceof UpgradeSlot) {
			graphics.renderTooltip(this.font, Component.literal("Upgrade Slot"), mouseX, mouseY);
		} else if (slot instanceof BatterySlot) {
			graphics.renderTooltip(this.font, Component.literal("Battery Slot"), mouseX, mouseY);
		} else if (slot instanceof PickaxeSlot) {
			graphics.renderTooltip(this.font, Component.literal("Pickaxe Slot (applies enchantments to mined blocks)"), mouseX, mouseY);
		}
	}

	protected void tankTooltip(GuiGraphics g, int x, int y, int mouseX, int mouseY, FluidStack fluid, int capacity) {
		if (!isIn(mouseX, mouseY, x, y, 18, 54)) return;
		Component label;
		if (fluid == null || fluid.isEmpty() || capacity <= 0) {
			label = Component.translatable("ftbic.jade.fluid_empty");
		} else {
			ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid.getFluid());
			String name = id == null ? "unknown" : id.getPath();
			String key = switch (name) {
				case "water" -> "ftbic.jade.water";
				case "lava" -> "ftbic.jade.lava";
				default -> "ftbic.jade.fluid";
			};
			label = Component.translatable(key, fluid.getAmount(), capacity);
		}
		g.renderTooltip(this.font, label, mouseX, mouseY);
	}

	protected void energyTooltip(GuiGraphics g, int mouseX, int mouseY) {
		extractDefaultTooltips(g, mouseX, mouseY);
	}

	protected void extractDefaultTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
		if (energyX >= 0 && energyY >= 0 && isIn(mouseX, mouseY, leftPos + energyX, topPos + energyY, 14, 14)) {
			double cap = this.menu.blockEntity == null ? 0 : this.menu.blockEntity.getEnergyCapacity();
			double cur = cap * this.menu.getEnergyFraction();
			graphics.renderTooltip(this.font, 
					Component.literal(FTBICUtils.formatEnergy(cur).getString()
							+ " / " + FTBICUtils.formatEnergy(cap).getString()),
					mouseX, mouseY);
		}
		if (drawDefaultArrow && isIn(mouseX, mouseY, leftPos + 80, topPos + 35, 22, 16)) {
			int pct = Math.round(this.menu.getProgressFraction() * 100F);
			graphics.renderTooltip(this.font, Component.translatable("ftbic.jade.progress", pct), mouseX, mouseY);
		}
	}


	protected void drawBase(GuiGraphics graphics) {
		graphics.blit(getScreenTexture(),
				leftPos, topPos, 0F, 0F, this.imageWidth, this.imageHeight, 256, 256);
	}

	protected ResourceLocation getScreenTexture() {
		return BASE_TEXTURE;
	}

	protected void drawDefaultBars(GuiGraphics graphics) {
		if (energyX >= 0 && energyY >= 0) {
			float frac = this.menu.getEnergyFraction();
			drawEnergy(graphics, leftPos + energyX, topPos + energyY, Mth.ceil(frac * 14F));
		}
		if (drawDefaultArrow) {
			int progPx = Math.max(0, Math.min(24, Math.round(this.menu.getProgressFraction() * 24F)));
			drawArrow(graphics, leftPos + 80, topPos + 34, progPx);
		}
	}


	public void drawEnergy(GuiGraphics g, int x, int y, int energy) {
		int e = Mth.clamp(energy, 0, 14);
		switch (energyType) {
			case 1 -> { // horizontal type-1 (battery/antimatter, 14×14)
				if (e < 14) {
					g.blit(BASE_TEXTURE, x + e, y, 91F + e, 240F, 14 - e, 14, 256, 256);
				}
				if (e > 0) {
					g.blit(BASE_TEXTURE, x, y, 106F, 240F, e, 14, 256, 256);
				}
			}
			case 2 -> { // horizontal type-2
				if (e < 14) {
					g.blit(BASE_TEXTURE, x + e, y, 121F + e, 240F, 14 - e, 14, 256, 256);
				}
				if (e > 0) {
					g.blit(BASE_TEXTURE, x, y, 136F, 240F, e, 14, 256, 256);
				}
			}
			default -> { // vertical default
				if (e < 14) {
					g.blit(BASE_TEXTURE, x, y, 1F, 240F, 14, 14 - e, 256, 256);
				}
				if (e > 0) {
					g.blit(BASE_TEXTURE, x, y + (14 - e), 16F, 240F + (14 - e), 14, e, 256, 256);
				}
			}
		}
	}

	public void drawFuel(GuiGraphics g, int x, int y, int fuel) {
		int f = Mth.clamp(fuel, 0, 14);
		if (f < 14) g.blit(BASE_TEXTURE, x, y, 31F, 240F, 14, 14 - f, 256, 256);
		if (f > 0)  g.blit(BASE_TEXTURE, x, y + (14 - f), 46F, 240F + (14 - f), 14, f, 256, 256);
	}

	public void drawSun(GuiGraphics g, int x, int y, int fuel) {
		int f = Mth.clamp(fuel, 0, 14);
		if (f < 14) g.blit(BASE_TEXTURE, x, y, 61F, 240F, 14, 14 - f, 256, 256);
		if (f > 0)  g.blit(BASE_TEXTURE, x, y + (14 - f), 76F, 240F + (14 - f), 14, f, 256, 256);
	}

	public void drawSlot(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 1F, 167F, 18, 18, 256, 256);
	}

	public void drawLockedSlot(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 20F, 167F, 18, 18, 256, 256);
	}

	public void drawLargeSlot(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 1F, 186F, 26, 26, 256, 256);
	}

	public void drawArrow(GuiGraphics g, int x, int y, int progress) {
		int p = Mth.clamp(progress, 0, 24);
		if (p < 24) g.blit(BASE_TEXTURE, x + p, y, 87F + p, 167F, 24 - p, 17, 256, 256);
		if (p > 0)  g.blit(BASE_TEXTURE, x, y, 87F, 185F, p, 17, 256, 256);
	}

	public void drawArrowDown(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 112F, 186F, 14, 14, 256, 256);
	}

	public void drawProgressBar(GuiGraphics g, int x, int y, int progress) {
		int p = Mth.clamp(progress, 0, 26);
		if (p < 26) g.blit(BASE_TEXTURE, x + p, y, 87F + p, 203F, 26 - p, 3, 256, 256);
		if (p > 0)  g.blit(BASE_TEXTURE, x, y, 87F, 207F, p, 3, 256, 256);
	}

	public void drawTank(GuiGraphics g, int x, int y, FluidStack fluid, int capacity) {
		// Backing
		g.blit(BASE_TEXTURE, x, y, 49F, 167F, 18, 54, 256, 256);

		// Fluid sprite (blitted in 16-px tall chunks from the bottom up). NeoForge 26.1.1.11
		// removed the IClientFluidTypeExtensions#getStillTexture API; since FTBIC tanks only
		// accept water or lava (PumpBlockEntity / GeothermalGeneratorBlockEntity), the vanilla
		// atlas keys are stable and we resolve them directly. If a future fluid is accepted
		// here, extend {@link #stillTextureFor} to cover it.
		if (!fluid.isEmpty() && capacity > 0) {
			ResourceLocation still = stillTextureFor(fluid.getFluid());
			if (still != null) {
				TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(still);
				double frac = Math.min(1D, fluid.getAmount() / (double) capacity);
				int h = Mth.ceil(frac * 52);
				int rowsLeft = h;
				int curY = y + 53;
				while (rowsLeft > 0) {
					int chunk = Math.min(16, rowsLeft);
					curY -= chunk;
					g.blitSprite(sprite, x + 1, curY, 0, 16, chunk);
					rowsLeft -= chunk;
				}
			}
		}

		// Foreground glass overlay
		g.blit(BASE_TEXTURE, x, y, 68F, 167F, 18, 54, 256, 256);
	}


	public void drawButtonPause(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 112F, 167F, 18, 18, 256, 256);
	}

	public void drawButtonStart(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 131F, 167F, 18, 18, 256, 256);
	}

	public void drawButtonFrame(GuiGraphics g, int x, int y) {
		g.blit(BASE_TEXTURE, x, y, 150F, 167F, 18, 18, 256, 256);
	}

	public void drawPauseButton(GuiGraphics g, int x, int y, int mouseX, int mouseY, boolean paused) {
		if (paused) drawButtonStart(g, x, y);
		else drawButtonPause(g, x, y);
		if (isIn(mouseX, mouseY, x, y, 18, 18)) drawButtonFrame(g, x, y);
	}

	public void drawSmallButton(GuiGraphics g, int x, int y, int u) {
		g.blit(BASE_TEXTURE, x, y, u, 201F, 9, 10, 256, 256);
	}

	public void drawSmallPauseButton(GuiGraphics g, int x, int y, int mouseX, int mouseY, boolean paused) {
		drawSmallButton(g, x, y, paused ? 124 : 114);
		if (isIn(mouseX, mouseY, x, y, 9, 10)) drawSmallButton(g, x, y, 134);
	}

	public void drawSmallRedstoneButton(GuiGraphics g, int x, int y, int mouseX, int mouseY, boolean enabled) {
		drawSmallButton(g, x, y, enabled ? 164 : 154);
		if (isIn(mouseX, mouseY, x, y, 9, 10)) drawSmallButton(g, x, y, 134);
	}

	public void drawSmallQuestionButton(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
		drawSmallButton(g, x, y, 144);
		if (isIn(mouseX, mouseY, x, y, 9, 10)) drawSmallButton(g, x, y, 134);
	}

	public void drawNuclearBar(GuiGraphics g, int x, int y, boolean active) {
		g.blit(BASE_TEXTURE, x, y, 87F, 218F, 54, 10, 256, 256);
		if (active) {
			g.blit(BASE_TEXTURE, x, y, 87F, 229F, 54, 10, 256, 256);
		}
	}

	public void drawHeatBar(GuiGraphics g, int x, int y, float heat) {
		g.blit(BASE_TEXTURE, x, y, 142F, 218F, 54, 10, 256, 256);
		if (heat > 0F) {
			int w = Mth.ceil(heat * 52F);
			g.blit(BASE_TEXTURE, x + 1, y, 143F, 229F, w, 10, 256, 256);
		}
	}

	public static boolean isIn(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static ResourceLocation stillTextureFor(Fluid fluid) {
		if (fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER) return ResourceLocation.parse("minecraft:block/water_still");
		if (fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA) return ResourceLocation.parse("minecraft:block/lava_still");
		return null;
	}
}
