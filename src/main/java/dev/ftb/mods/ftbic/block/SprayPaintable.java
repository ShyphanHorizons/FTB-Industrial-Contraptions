package dev.ftb.mods.ftbic.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.item.DyeColor;

public interface SprayPaintable {
	BooleanProperty DARK = BooleanProperty.create("dark");
	EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

	default boolean paint(BlockState state, Level level, BlockPos pos, DyeColor color) {
		BlockState target = state;
		if (target.hasProperty(DARK)) {
			boolean dark = color == DyeColor.BLACK;
			if (target.getValue(DARK) != dark) target = target.setValue(DARK, dark);
		}
		if (target.hasProperty(COLOR) && target.getValue(COLOR) != color) {
			target = target.setValue(COLOR, color);
		}
		if (target == state) return false;
		level.setBlock(pos, target, 3);
		return true;
	}

	default boolean paint(BlockState state, Level level, BlockPos pos, boolean dark) {
		if (state.getValue(DARK) != dark) {
			level.setBlock(pos, state.setValue(DARK, dark), 3);
			return true;
		}
		return false;
	}
}
