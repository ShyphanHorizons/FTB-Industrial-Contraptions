package com.ftbicolor.item;

import dev.ftb.mods.ftbic.block.SprayPaintable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/** Reusable spray can applying one dye color without replacing a machine or its block entity. */
public final class FTBIColorSprayPaintCanItem extends Item {
    private final DyeColor color;

    public FTBIColorSprayPaintCanItem(DyeColor color, Properties properties) {
        super(properties);
        this.color = color;
    }

    public DyeColor color() {
        return color;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (!(state.getBlock() instanceof SprayPaintable paintable)
                || !state.hasProperty(SprayPaintable.COLOR)) {
            return InteractionResult.PASS;
        }

        boolean changed = paintable.paint(state, context.getLevel(), context.getClickedPos(), color);
        if (!changed) {
            return InteractionResult.SUCCESS;
        }
        return context.getLevel().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
}
