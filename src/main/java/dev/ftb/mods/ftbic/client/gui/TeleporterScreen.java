package dev.ftb.mods.ftbic.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ftb.mods.ftbic.block.entity.machine.TeleporterBlockEntity;
import dev.ftb.mods.ftbic.net.ClearTeleporterPayload;
import dev.ftb.mods.ftbic.net.ConfigureTeleporterPayload;
import dev.ftb.mods.ftbic.net.SelectTeleporterPayload;
import dev.ftb.mods.ftbic.screen.TeleporterMenu;
import dev.ftb.mods.ftbic.util.TeleporterEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import dev.ftb.mods.ftbic.util.FTBICUtils;

public class TeleporterScreen extends ElectricBlockScreen<TeleporterMenu> {
	private List<TeleporterEntry> entries() {
		return menu.peers == null ? List.of() : menu.peers;
	}

	private static final int GUI_HEIGHT = 196;
	private static final int EXTRA = GUI_HEIGHT - 166;

	private static final int NAME_X = 8, NAME_Y = 18, NAME_W = 90, NAME_H = 14;
	private static final int PUBLIC_BTN_X = 102, PUBLIC_BTN_Y = 20;
	private static final int DEST_Y = 38;
	private static final int UNLINK_BTN_X = 148, UNLINK_BTN_Y = 37;

	private static final int DROPDOWN_X = 8, DROPDOWN_Y = 52, DROPDOWN_W = 160, DROPDOWN_H = 12;
	private static final int CLEAR_BTN_Y = 68, CLEAR_BTN_H = 12;
	private static final int CLEAR_ITEMS_BTN_X = 8, CLEAR_ITEMS_BTN_W = 76;
	private static final int CLEAR_FLUIDS_BTN_X = 92, CLEAR_FLUIDS_BTN_W = 76;
	private static final int OVERLAY_Y = 64;
	private static final int OVERLAY_ROW_H = 11;
	private static final int OVERLAY_VISIBLE_ROWS = 5;
	private static final int OVERLAY_H = OVERLAY_VISIBLE_ROWS * OVERLAY_ROW_H + 2;
	private static final int SCROLLBAR_W = 6;

	private EditBox nameBox;
	private String lastSentName = "";
	private boolean dropdownOpen;
	private int scroll;

	public TeleporterScreen(TeleporterMenu menu, Inventory inv, Component title) {
		super(menu, inv, title, 176, GUI_HEIGHT);
		drawDefaultArrow = false;
		energyX = 156;
		energyY = 18;
	}

	@Override
	protected void init() {
		super.init();
		TeleporterBlockEntity be = teleporter();
		String initialName = be == null ? "" : be.name;
		lastSentName = initialName;

		nameBox = new EditBox(font, leftPos + NAME_X, topPos + NAME_Y, NAME_W, NAME_H,
				Component.literal("Name"));
		nameBox.setMaxLength(32);
		nameBox.setValue(initialName);
		nameBox.setHint(Component.translatable("block.ftbic.teleporter.name_hint").withStyle(ChatFormatting.DARK_GRAY));
		addRenderableWidget(nameBox);
	}

	private TeleporterBlockEntity teleporter() {
		return this.menu.blockEntity instanceof TeleporterBlockEntity t ? t : null;
	}

	private ResourceKey<Level> myDim() {
		TeleporterBlockEntity be = teleporter();
		return be == null || be.getLevel() == null ? null : be.getLevel().dimension();
	}

	private String truncate(String s, int maxPx) {
		if (font.width(s) <= maxPx) return s;
		String ellipsis = "…";
		while (!s.isEmpty() && font.width(s + ellipsis) > maxPx) {
			s = s.substring(0, s.length() - 1);
		}
		return s + ellipsis;
	}

	private String formatEntry(String name, BlockPos pos, ResourceKey<Level> dim) {
		String base = name + " (" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ")";
		ResourceKey<Level> self = myDim();
		if (self != null && dim != null && dim != self) {
			base += " [" + dim.location().getPath() + "]";
		}
		return base;
	}

	private void sendConfig(boolean unlink) {
		TeleporterBlockEntity be = teleporter();
		if (be == null) return;
		String newName = nameBox == null ? be.name : nameBox.getValue();
		be.name = newName;
		PacketDistributor.sendToServer(new ConfigureTeleporterPayload(newName, be.isPublic, unlink));
		lastSentName = newName;
	}

	private void togglePublic() {
		TeleporterBlockEntity be = teleporter();
		if (be == null) return;
		be.isPublic = !be.isPublic;
		sendConfig(false);
	}

	@Override
	public void removed() {
		if (nameBox != null && !nameBox.getValue().equals(lastSentName)) {
			sendConfig(false);
		}
		super.removed();
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (nameBox != null && nameBox.isFocused()) {
			int key = keyCode;
			if (key == InputConstants.KEY_RETURN) {
				if (!nameBox.getValue().equals(lastSentName)) {
					sendConfig(false);
				}
				setFocused(null);
				return true;
			}
			if (key == InputConstants.KEY_ESCAPE) {
				setFocused(null);
				return true;
			}
			if (nameBox.keyPressed(keyCode, scanCode, modifiers) || nameBox.canConsumeInput()) {
				return true;
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	protected void drawBase(GuiGraphics g) {
		g.blit(BASE_TEXTURE, leftPos, topPos, 0F, 0F, imageWidth, 70, 256, 256);
		int filled = 0;
		while (filled < EXTRA) {
			int h = Math.min(4, EXTRA - filled);
			g.blit(BASE_TEXTURE, leftPos, topPos + 70 + filled, 0F, 30F, imageWidth, h, 256, 256);
			filled += h;
		}
		g.blit(BASE_TEXTURE, leftPos, topPos + 70 + EXTRA, 0F, 70F, imageWidth, 96, 256, 256);
	}

	@Override
	protected void renderOverlays(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		TeleporterBlockEntity be = teleporter();

		drawSmallRedstoneButton(g, leftPos + PUBLIC_BTN_X, topPos + PUBLIC_BTN_Y, mouseX, mouseY,
				be != null && be.isPublic);
		g.drawString(font, Component.literal(be != null && be.isPublic ? "Public" : "Private"),
				leftPos + PUBLIC_BTN_X + 11, topPos + PUBLIC_BTN_Y + 1, 0xFF404040, false);

		boolean hasLink = be != null && be.linkedPos != null && be.linkedDimension != null;
		int statusMax = UNLINK_BTN_X - 8 - 4;
		String statusLabel;
		if (hasLink) {
			String display = be.linkedName != null && !be.linkedName.isEmpty() ? be.linkedName : "Unnamed";
			statusLabel = truncate("Linked: " + formatEntry(display, be.linkedPos, be.linkedDimension), statusMax);
		} else {
			statusLabel = truncate("Not linked. Click below.", statusMax);
		}
		g.drawString(font, Component.literal(statusLabel), leftPos + 8, topPos + DEST_Y, 0xFF404040, false);

		if (hasLink) {
			drawSmallQuestionButton(g, leftPos + UNLINK_BTN_X, topPos + UNLINK_BTN_Y, mouseX, mouseY);
		}

		drawDropdownButton(g, mouseX, mouseY);
		drawClearButton(g, leftPos + CLEAR_ITEMS_BTN_X, topPos + CLEAR_BTN_Y, CLEAR_ITEMS_BTN_W, "Clear Storage", mouseX, mouseY);
		drawClearButton(g, leftPos + CLEAR_FLUIDS_BTN_X, topPos + CLEAR_BTN_Y, CLEAR_FLUIDS_BTN_W, "Clear Fluids", mouseX, mouseY);

		if (dropdownOpen) {
			drawDropdownOverlay(g, mouseX, mouseY);
		}


	}

	private void drawClearButton(GuiGraphics g, int x, int y, int w, String label, int mouseX, int mouseY) {
		boolean hovered = isIn(mouseX, mouseY, x, y, w, CLEAR_BTN_H);
		g.fill(x, y, x + w, y + CLEAR_BTN_H, 0xFF555555);
		g.fill(x + 1, y + 1, x + w - 1, y + CLEAR_BTN_H - 1, hovered ? 0xFFDDEEFF : 0xFFEEEEEE);
		int textX = x + (w - font.width(label)) / 2;
		g.drawString(font, Component.literal(label), textX, y + 2, 0xFF202020, false);
	}

	private void drawDropdownButton(GuiGraphics g, int mouseX, int mouseY) {
		int x = leftPos + DROPDOWN_X, y = topPos + DROPDOWN_Y;
		g.fill(x, y, x + DROPDOWN_W, y + DROPDOWN_H, 0xFF555555);
		g.fill(x + 1, y + 1, x + DROPDOWN_W - 1, y + DROPDOWN_H - 1, 0xFFEEEEEE);
		boolean hovered = isIn(mouseX, mouseY, x, y, DROPDOWN_W, DROPDOWN_H);
		if (hovered) {
			g.fill(x + 1, y + 1, x + DROPDOWN_W - 1, y + DROPDOWN_H - 1, 0xFFDDEEFF);
		}
		String arrow = dropdownOpen ? "▲" : "▼";
		String label = entries().isEmpty() ? "No teleporters available" : "Choose destination";
		String text = truncate(label, DROPDOWN_W - 20);
		g.drawString(font, Component.literal(text), x + 4, y + 2, 0xFF202020, false);
		g.drawString(font, Component.literal(arrow), x + DROPDOWN_W - 10, y + 2, 0xFF202020, false);
	}

	private void drawDropdownOverlay(GuiGraphics g, int mouseX, int mouseY) {
		int x = leftPos + DROPDOWN_X, y = topPos + OVERLAY_Y;
		int w = DROPDOWN_W;
		int h = OVERLAY_H;

		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF555555);
		g.fill(x, y, x + w, y + h, 0xFFEEEEEE);

		List<TeleporterEntry> entries = entries();
		boolean needsScrollbar = entries.size() > OVERLAY_VISIBLE_ROWS;
		int rowWidth = needsScrollbar ? w - SCROLLBAR_W - 2 : w - 2;

		if (entries.isEmpty()) {
			g.drawString(font, Component.literal("No teleporters found").withStyle(ChatFormatting.DARK_GRAY),
					x + 3, y + 3, 0xFF606060, false);
		}

		int rows = Math.min(OVERLAY_VISIBLE_ROWS, entries.size());
		for (int i = 0; i < rows; i++) {
			int idx = scroll + i;
			if (idx >= entries.size()) break;
			TeleporterEntry e = entries.get(idx);
			int rowY = y + 1 + i * OVERLAY_ROW_H;
			boolean hovered = isIn(mouseX, mouseY, x + 1, rowY, rowWidth, OVERLAY_ROW_H);
			if (hovered) {
				g.fill(x + 1, rowY, x + 1 + rowWidth, rowY + OVERLAY_ROW_H, 0xFFB8D6FF);
			}
			String label = truncate("▸ " + formatEntry(e.name(), e.pos(), e.dimension()), rowWidth - 4);
			g.drawString(font, Component.literal(label), x + 4, rowY + 2, 0xFF202020, false);
		}

		if (needsScrollbar) {
			int trackX = x + w - SCROLLBAR_W - 1;
			int trackY = y + 1;
			int trackH = h - 2;
			g.fill(trackX, trackY, trackX + SCROLLBAR_W, trackY + trackH, 0xFFB0B0B0);
			int thumbH = Math.max(10, trackH * OVERLAY_VISIBLE_ROWS / entries.size());
			int scrollMax = entries.size() - OVERLAY_VISIBLE_ROWS;
			int thumbY = trackY + (scrollMax <= 0 ? 0 : (trackH - thumbH) * scroll / scrollMax);
			g.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + thumbH, 0xFF606060);
		}
	}

	@Override
	protected void renderOverlayTooltips(GuiGraphics g, int mouseX, int mouseY) {
		super.renderOverlayTooltips(g, mouseX, mouseY);
		renderCustomTooltips(g, mouseX, mouseY);
	}

	private void renderCustomTooltips(GuiGraphics g, int mouseX, int mouseY) {
		TeleporterBlockEntity be = teleporter();
		if (isIn(mouseX, mouseY, leftPos + PUBLIC_BTN_X, topPos + PUBLIC_BTN_Y, 9, 10)) {
			Component tip = be != null && be.isPublic
					? Component.literal("Public. Anyone can link to this teleporter. Click to make private.")
					: Component.literal("Private. Only you can link to this teleporter. Click to make public.");
			g.renderTooltip(this.font, tip, mouseX, mouseY);
			return;
		}
		boolean hasLink = be != null && be.linkedPos != null && be.linkedDimension != null;
		if (hasLink && isIn(mouseX, mouseY, leftPos + UNLINK_BTN_X, topPos + UNLINK_BTN_Y, 9, 10)) {
			g.renderTooltip(this.font, Component.literal("Unlink destination"), mouseX, mouseY);
			return;
		}
		if (isIn(mouseX, mouseY, leftPos + NAME_X, topPos + NAME_Y, NAME_W, NAME_H)) {
			g.renderTooltip(this.font, Component.literal("Give this teleporter a name so you can find it in other teleporters' lists."), mouseX, mouseY);
			return;
		}
		if (dropdownOpen) {
			List<TeleporterEntry> entries = entries();
			int x = leftPos + DROPDOWN_X, y = topPos + OVERLAY_Y;
			boolean needsScrollbar = entries.size() > OVERLAY_VISIBLE_ROWS;
			int rowWidth = needsScrollbar ? DROPDOWN_W - SCROLLBAR_W - 2 : DROPDOWN_W - 2;
			int rows = Math.min(OVERLAY_VISIBLE_ROWS, entries.size());
			for (int i = 0; i < rows; i++) {
				int idx = scroll + i;
				if (idx >= entries.size()) break;
				int rowY = y + 1 + i * OVERLAY_ROW_H;
				if (isIn(mouseX, mouseY, x + 1, rowY, rowWidth, OVERLAY_ROW_H)) {
					TeleporterEntry e = entries.get(idx);
					String cost = FTBICUtils.formatEnergy(e.energyUse()).getString();
					g.renderTooltip(this.font, Component.literal(formatEntry(e.name(), e.pos(), e.dimension())
							+ "\nCost: " + cost + " per jump\nClick to link"), mouseX, mouseY);
					break;
				}
			}
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int mx = (int) mouseX;
		int my = (int) mouseY;
		TeleporterBlockEntity be = teleporter();

		if (dropdownOpen) {
			int x = leftPos + DROPDOWN_X, y = topPos + OVERLAY_Y;
			List<TeleporterEntry> entries = entries();
			boolean needsScrollbar = entries.size() > OVERLAY_VISIBLE_ROWS;
			int rowWidth = needsScrollbar ? DROPDOWN_W - SCROLLBAR_W - 2 : DROPDOWN_W - 2;
			if (isIn(mx, my, x, y, DROPDOWN_W, OVERLAY_H)) {
				int rows = Math.min(OVERLAY_VISIBLE_ROWS, entries.size());
				for (int i = 0; i < rows; i++) {
					int idx = scroll + i;
					if (idx >= entries.size()) break;
					int rowY = y + 1 + i * OVERLAY_ROW_H;
					if (isIn(mx, my, x + 1, rowY, rowWidth, OVERLAY_ROW_H)) {
						TeleporterEntry e = entries.get(idx);
						if (nameBox != null && !nameBox.getValue().equals(lastSentName)) {
							sendConfig(false);
						}
						PacketDistributor.sendToServer(new SelectTeleporterPayload(e.dimension(), e.pos()));
						dropdownOpen = false;
						return true;
					}
				}
				return true;
			}
			dropdownOpen = false;
		}

		if (isIn(mx, my, leftPos + DROPDOWN_X, topPos + DROPDOWN_Y, DROPDOWN_W, DROPDOWN_H)) {
			dropdownOpen = !dropdownOpen;
			scroll = 0;
			return true;
		}

		if (isIn(mx, my, leftPos + CLEAR_ITEMS_BTN_X, topPos + CLEAR_BTN_Y, CLEAR_ITEMS_BTN_W, CLEAR_BTN_H)) {
			PacketDistributor.sendToServer(new ClearTeleporterPayload(true, false));
			return true;
		}
		if (isIn(mx, my, leftPos + CLEAR_FLUIDS_BTN_X, topPos + CLEAR_BTN_Y, CLEAR_FLUIDS_BTN_W, CLEAR_BTN_H)) {
			PacketDistributor.sendToServer(new ClearTeleporterPayload(false, true));
			return true;
		}

		if (isIn(mx, my, leftPos + PUBLIC_BTN_X, topPos + PUBLIC_BTN_Y, 9, 10)) {
			togglePublic();
			return true;
		}

		boolean hasLink = be != null && be.linkedPos != null && be.linkedDimension != null;
		if (hasLink && isIn(mx, my, leftPos + UNLINK_BTN_X, topPos + UNLINK_BTN_Y, 9, 10)) {
			be.linkedPos = null;
			be.linkedDimension = null;
			be.linkedName = "";
			sendConfig(true);
			return true;
		}

		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
		if (dropdownOpen) {
			int max = Math.max(0, entries().size() - OVERLAY_VISIBLE_ROWS);
			scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, dx, dy);
	}
}
