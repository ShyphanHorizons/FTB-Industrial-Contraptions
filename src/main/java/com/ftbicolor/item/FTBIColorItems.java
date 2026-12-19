package com.ftbicolor.item;

import com.ftbicolor.FTBIColor;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FTBIColorItems {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(FTBIColor.MOD_ID);
    public static final Map<DyeColor, DeferredItem<FTBIColorSprayPaintCanItem>> SPRAY_CANS = new EnumMap<>(DyeColor.class);
    public static final List<DeferredItem<FTBIColorSprayPaintCanItem>> ALL = new ArrayList<>();

    static {
        for (DyeColor color : DyeColor.values()) {
            if (color == DyeColor.WHITE || color == DyeColor.BLACK) continue;
            String name = color.getName() + "_spray_paint_can";
            DeferredItem<FTBIColorSprayPaintCanItem> item = REGISTRY.register(name,
                    id -> new FTBIColorSprayPaintCanItem(color, new Item.Properties().stacksTo(1)));
            SPRAY_CANS.put(color, item);
            ALL.add(item);
        }
    }

    private FTBIColorItems() {}
}
