package dev.ftb.mods.ftbic.block;

import dev.ftb.mods.ftbic.block.entity.ElectricBlockEntity;
import dev.ftb.mods.ftbic.util.ZapEnergyHandler;
import dev.ftb.mods.ftbic.util.EnergyTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;

public class CableBlock extends BaseCableBlock {
	public final EnergyTier tier;

	public CableBlock(BlockBehaviour.Properties props, EnergyTier tier, int border) {
		super(props, border);
		this.tier = tier;
		DyeColor defaultColor = tier == EnergyTier.IV ? DyeColor.WHITE : DyeColor.BLACK;
		registerDefaultState(defaultBlockState()
				.setValue(SprayPaintable.COLOR, defaultColor)
				.setValue(SprayPaintable.PAINTED, false));
	}

	public BlockState getBurntState(BlockState state) {
		return BurntCableBlock.getBurntCable(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
			LevelAccessor level, BlockPos pos, BlockPos facingPos) {
		state = super.updateShape(state, facing, facingState, level, pos, facingPos);
		if (facingState.getBlock() instanceof BurntCableBlock) {
			return state;
		}
		boolean connect = canCableConnectFrom(facingState, level, facingPos, facing.getOpposite());
		if (!(level instanceof Level lvl) || lvl.isClientSide() || state.getValue(CONNECTION[facing.ordinal()]) == connect) {
			return state.setValue(CONNECTION[facing.ordinal()], connect);
		}
		ElectricBlockEntity.electricNetworkUpdated(lvl, facingPos);
		return state.setValue(CONNECTION[facing.ordinal()], connect);
	}

	private boolean canCableConnectFrom(BlockState state, BlockGetter world, BlockPos pos, Direction face) {
		if (state.getBlock() instanceof CableBlock otherCable) {
			return otherCable.tier == this.tier;
		}
		if (state.getBlock() instanceof ElectricBlock) {
			return true;
		}
		if (state.getBlock() instanceof NuclearReactorChamberBlock) {
			return true;
		}
		if (!state.isAir()) {
			BlockEntity be = world.getBlockEntity(pos);
			if (be instanceof ZapEnergyHandler) {
				return true;
			}
			if (world instanceof Level lvl && !lvl.isClientSide()
					&& lvl.getCapability(Capabilities.EnergyStorage.BLOCK, pos, face) != null) {
				return true;
			}
		}
		return false;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Level world = ctx.getLevel();
		BlockPos pos = ctx.getClickedPos();
		BlockState state = defaultBlockState();
		for (Direction direction : Direction.values()) {
			BlockPos p = pos.relative(direction);
			BlockState s = world.getBlockState(p);
			if (canCableConnectFrom(s, world, p, direction.getOpposite())) {
				state = state.setValue(CONNECTION[direction.ordinal()], true);
			}
		}
		return state.setValue(BlockStateProperties.WATERLOGGED,
				world.getFluidState(pos).getType() == Fluids.WATER);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!level.isClientSide() && !state.is(oldState.getBlock())) {
			ElectricBlockEntity.electricNetworkUpdated(level, pos);
		}
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		super.onRemove(state, level, pos, newState, movedByPiston);
		if (!state.is(newState.getBlock()) && !level.isClientSide()) {
			ElectricBlockEntity.electricNetworkUpdated(level, pos);
		}
	}
}
