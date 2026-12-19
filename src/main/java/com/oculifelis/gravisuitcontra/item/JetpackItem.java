package com.oculifelis.gravisuitcontra.item;

import com.oculifelis.gravisuitcontra.data.GearStats;
import com.oculifelis.gravisuitcontra.registry.ModComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Chest gear that thrusts upward while jump is held and can hover. Numbers come from its flight stats. */
public class JetpackItem extends ChestEnergyItem implements JetpackGear {
    public JetpackItem(Properties props, GearStats defaults) {
        super(props, defaults);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        GearTooltips.toggle("tooltip.gravisuitcontra.hover", stack.getOrDefault(ModComponents.HOVER.get(), false), tooltip::add);
    }
}
