package dev.ftb.mods.ftbic.item;

import dev.ftb.mods.ftbic.util.EnergyArmorMaterial;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;

public class DummyEnergyArmorItem extends ArmorItem {
	public final EnergyArmorMaterial material;
	public final EquipmentSlot slot;

	public DummyEnergyArmorItem(Properties props, EnergyArmorMaterial material, EquipmentSlot slot,
			Holder<ArmorMaterial> armorMaterial) {
		super(armorMaterial, armorType(slot), props.stacksTo(1));
		this.material = material;
		this.slot = slot;
	}

	private static ArmorItem.Type armorType(EquipmentSlot slot) {
		return switch (slot) {
			case HEAD -> ArmorItem.Type.HELMET;
			case CHEST -> ArmorItem.Type.CHESTPLATE;
			case LEGS -> ArmorItem.Type.LEGGINGS;
			case FEET -> ArmorItem.Type.BOOTS;
			default -> throw new IllegalArgumentException("Unsupported armor slot: " + slot);
		};
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return slot;
	}

	public EnergyArmorMaterial getEnergyArmorMaterial() {
		return material;
	}
}
