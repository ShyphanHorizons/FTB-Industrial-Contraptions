package dev.ftb.mods.ftbic.block;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Plain paintable casing block used by the colorations port. */
public class SprayPaintableBlock extends Block implements SprayPaintable {
    public SprayPaintableBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(COLOR, DyeColor.WHITE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR);
    }
}
