package dev.ftb.mods.ftbic.util;

import net.minecraft.resources.ResourceLocation;

public class CraftingMaterial {
	public final String id;
	public final ItemTagKeyWrapper ore;
	public final ItemTagKeyWrapper ingot;
	public final ItemTagKeyWrapper gem;
	public final ItemTagKeyWrapper dust;
	public final ItemTagKeyWrapper plate;
	public final ItemTagKeyWrapper gear;
	public final ItemTagKeyWrapper rod;

	public CraftingMaterial(String s) {
		id = s;
		ore = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "ores/" + id));
		ingot = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "ingots/" + id));
		gem = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "gems/" + id));
		dust = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "dusts/" + id));
		plate = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "plates/" + id));
		gear = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "gears/" + id));
		rod = ItemTagKeyWrapper.create(ResourceLocation.fromNamespaceAndPath("c", "rods/" + id));
	}
}
