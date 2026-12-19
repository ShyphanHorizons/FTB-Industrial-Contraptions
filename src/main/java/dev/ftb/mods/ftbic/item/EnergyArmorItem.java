package dev.ftb.mods.ftbic.item;

import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.util.EnergyArmorMaterial;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class EnergyArmorItem extends ArmorItem implements EnergyItemHandler {
	public final EnergyArmorMaterial material;

	public EnergyArmorItem(Properties props, EnergyArmorMaterial material, Holder<ArmorMaterial> armorMaterial) {
		super(armorMaterial, ArmorItem.Type.CHESTPLATE, props.stacksTo(1));
		this.material = material;
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.CHEST;
	}

	public EnergyArmorMaterial getEnergyArmorMaterial() {
		return material;
	}

	public void damageEnergyItem(ItemStack stack, double amount) {
		setEnergy(stack, Math.max(0D, getEnergy(stack) - amount));
	}

	@Override
	public double getEnergyCapacity(ItemStack stack) {
		return switch (material) {
			case CARBON -> FTBICConfig.EQUIPMENT.CARBON_ARMOR_CAPACITY.get();
			case QUANTUM -> FTBICConfig.EQUIPMENT.QUANTUM_ARMOR_CAPACITY.get();
		};
	}

	@Override
	public boolean canExtractEnergy() {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		double energy = getEnergy(stack);
		double cap = getEnergyCapacity(stack);
		tooltip.add(Component.translatable("item.ftbic.tooltip.energy",
					EnergyItemHandler.formatEnergy(energy), EnergyItemHandler.formatEnergy(cap))
				.withStyle(ChatFormatting.GRAY));
	}
}
