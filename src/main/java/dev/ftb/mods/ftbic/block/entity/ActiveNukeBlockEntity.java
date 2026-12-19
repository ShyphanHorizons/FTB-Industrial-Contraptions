package dev.ftb.mods.ftbic.block.entity;

import dev.ftb.mods.ftbic.util.NuclearFallout;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public class ActiveNukeBlockEntity extends BlockEntity {
	private boolean armed = false;
	private int fuseTicks = 0;
	private double radius = 0D;
	private UUID ownerId = Util.NIL_UUID;
	private String ownerName = "";

	public ActiveNukeBlockEntity(BlockPos pos, BlockState state) {
		super(FTBICBlockEntities.ACTIVE_NUKE.get(), pos, state);
	}

	public void arm(int fuseTicks, double radius, UUID ownerId, String ownerName) {
		this.armed = true;
		this.fuseTicks = fuseTicks;
		this.radius = radius;
		this.ownerId = ownerId == null ? Util.NIL_UUID : ownerId;
		this.ownerName = ownerName == null ? "" : ownerName;
		setChanged();
	}

	public void serverTick() {
		if (!armed || !(level instanceof ServerLevel server)) return;
		if (fuseTicks > 0) {
			fuseTicks--;
			return;
		}
		detonate(server);
	}

	private void detonate(ServerLevel server) {
		armed = false;
		server.removeBlock(worldPosition, false);
		server.explode(null, null, null,
				worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D,
				(float) radius, true, Level.ExplosionInteraction.BLOCK);
		NuclearFallout.apply(server, worldPosition, radius);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putBoolean("Armed", armed);
		tag.putInt("FuseTicks", fuseTicks);
		tag.putDouble("Radius", radius);
		if (!Util.NIL_UUID.equals(ownerId)) tag.putUUID("OwnerId", ownerId);
		if (!ownerName.isEmpty()) tag.putString("OwnerName", ownerName);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		armed = tag.getBoolean("Armed");
		fuseTicks = tag.getInt("FuseTicks");
		radius = tag.getDouble("Radius");
		ownerId = tag.hasUUID("OwnerId") ? tag.getUUID("OwnerId") : Util.NIL_UUID;
		ownerName = tag.getString("OwnerName");
	}
}
