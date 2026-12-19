package com.ftbicolor;

import com.ftbicolor.item.FTBIColorItems;
import dev.ftb.mods.ftbic.registry.ModCreativeTabs;
import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(FTBIColor.MOD_ID)
public final class FTBIColor {
    public static final String MOD_ID = "ftbicolor";

    public FTBIColor(IEventBus modBus) {
        FTBIColorItems.REGISTRY.register(modBus);
        modBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModCreativeTabs.FTBIC_TAB.getKey())) {
            FTBIColorItems.SPRAY_CANS.values().forEach(item -> event.accept(item.get()));
        }
    }
}
