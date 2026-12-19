package dev.ftb.mods.ftbic.item;

import dev.ftb.mods.ftbic.registry.ModDataComponents;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import dev.ftb.mods.ftbic.util.EnergyTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;


public class ElectricItem extends Item implements EnergyItemHandler {
	public final EnergyTier tier;
	public final double capacity;

	public ElectricItem(Properties props, EnergyTier tier, double capacity) {
		super(props.stacksTo(1));
		this.tier = tier;
		this.capacity = capacity;
	}

	@Override
	public double getEnergyCapacity(ItemStack stack) {
		return capacity;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return !isCreativeEnergyItem() && stack.has(ModDataComponents.ENERGY.get());
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		double cap = getEnergyCapacity(stack);
		if (cap <= 0D) return 0;
		return (int) Math.round(Mth.clamp((getEnergy(stack) / cap) * 13D, 0D, 13D));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0xFFEE3030;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		if (isCreativeEnergyItem()) {
			tooltip.add(Component.translatable("item.ftbic.tooltip.creative_energy")
					.withStyle(ChatFormatting.LIGHT_PURPLE));
		} else {
			double energy = getEnergy(stack);
			double cap = getEnergyCapacity(stack);
			tooltip.add(Component.translatable("item.ftbic.tooltip.energy",
							EnergyItemHandler.formatEnergy(energy), EnergyItemHandler.formatEnergy(cap))
					.withStyle(ChatFormatting.GRAY));
			tooltip.add(Component.translatable("item.ftbic.tooltip.tier", tier.name)
					.withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
