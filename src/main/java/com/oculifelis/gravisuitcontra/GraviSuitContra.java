package com.oculifelis.gravisuitcontra;

import dev.ftb.mods.ftbic.FTBIC;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(GraviSuitContra.MODID)
public final class GraviSuitContra {
    public static final String MODID = "gravisuitcontra";

    public GraviSuitContra(IEventBus modBus) {
        GraviSuitGear.Components.REGISTRY.register(modBus);
        GraviSuitGear.ModItems.REGISTRY.register(modBus);
        GraviSuitGear.ModItems.TABS.register(modBus);
        modBus.addListener(GraviSuitGear.ModItems::registerCapabilities);
        modBus.addListener(GraviSuitGear.KeyPayload::register);
        GraviSuitGear.GearEvents.register(NeoForge.EVENT_BUS);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
