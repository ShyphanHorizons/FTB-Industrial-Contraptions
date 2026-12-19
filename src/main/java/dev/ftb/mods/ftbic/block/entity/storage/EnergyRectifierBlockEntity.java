package dev.ftb.mods.ftbic.block.entity.storage;

import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.block.ElectricBlockInstance;
import dev.ftb.mods.ftbic.block.entity.generator.GeneratorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

public class EnergyRectifierBlockEntity extends GeneratorBlockEntity {
	public long feBuffer = 0L;

	public EnergyRectifierBlockEntity(ElectricBlockInstance type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public long getFeBufferCapacity() {
		double rate = FTBICConfig.ENERGY.ZAP_TO_FE_CONVERSION_RATE.get();
		return (long) Math.ceil(electricBlockInstance.maxEnergyInput.get() * rate * 4D);
	}

	public long insertFE(long amount, boolean simulate) {
		if (amount <= 0L) return 0L;
		long room = getFeBufferCapacity() - feBuffer;
		if (room <= 0L) return 0L;
		long accepted = Math.min(amount, room);
		if (!simulate) {
			feBuffer += accepted;
			setChanged();
		}
		return accepted;
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide()) return;
		drainFEToZaps();
	}

	private void drainFEToZaps() {
		if (feBuffer <= 0L) return;
		double rate = FTBICConfig.ENERGY.ZAP_TO_FE_CONVERSION_RATE.get();
		double zapRoom = energyCapacity - energy;
		if (zapRoom <= 0D) return;
		double feNeeded = zapRoom * rate;
		long feToConsume = (long) Math.min(feBuffer, feNeeded);
		if (feToConsume <= 0L) return;
		double zapsAdded = feToConsume / rate;
		energy += zapsAdded;
		feBuffer -= feToConsume;
		setChanged();
	}

	@Override
	public boolean isValidEnergyOutputSide(Direction direction) {
		BlockState st = getBlockState();
		Direction inputFace = st.getValue(BlockStateProperties.FACING);
		return direction != inputFace;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (feBuffer > 0L) tag.putLong("FeBuffer", feBuffer);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		feBuffer = Math.max(0L, tag.getLong("FeBuffer"));
	}
}
