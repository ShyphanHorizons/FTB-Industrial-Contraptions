package dev.ftb.mods.ftbic.item;

import dev.ftb.mods.ftbic.util.EnergyArmorMaterial;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Equipable;

public class DummyEnergyArmorItem extends Item implements Equipable {
	public final EnergyArmorMaterial material;
	public final EquipmentSlot slot;

	public DummyEnergyArmorItem(Properties props, EnergyArmorMaterial material, EquipmentSlot slot) {
		super(props.stacksTo(1));
		this.material = material;
		this.slot = slot;
	}

	@Override
	public EquipmentSlot getEquipmentSlot() { return slot; }

	public EnergyArmorMaterial getMaterial() {
		return material;
	}
}
