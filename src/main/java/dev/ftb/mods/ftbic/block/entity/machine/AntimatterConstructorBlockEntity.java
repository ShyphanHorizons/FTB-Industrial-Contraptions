package dev.ftb.mods.ftbic.block.entity.machine;

import dev.ftb.mods.ftbic.FTBICConfig;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.item.FTBICItems;
import dev.ftb.mods.ftbic.recipe.AntimatterBoostRecipe;
import dev.ftb.mods.ftbic.recipe.FTBICRecipes;
import dev.ftb.mods.ftbic.screen.AntimatterConstructorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Consumes energy to build antimatter. Accepted boost ingredients add a finite
 * amount of boosted energy-work; boost charge is consumed alongside energy,
 * not used as the boost multiplier itself.
 */
public class AntimatterConstructorBlockEntity extends ElectricBlockEntityRef {
    public static final double PRODUCTION_THRESHOLD = 1_000_000D;

    public double progress = 0D;
    public double boostCharge = 0D;

    public AntimatterConstructorBlockEntity(BlockPos pos, BlockState state) {
        super(FTBICElectricBlocks.ANTIMATTER_CONSTRUCTOR, pos, state);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv) {
        return new AntimatterConstructorMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (progress > 0D) tag.putDouble("Progress", progress);
        if (boostCharge > 0D) tag.putDouble("BoostCharge", boostCharge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = Math.max(0D, tag.getDouble("Progress"));
        boostCharge = Math.max(0D, tag.getDouble("BoostCharge"));
    }

    private double boostFor(ItemStack stack) {
        if (stack.isEmpty() || !(level instanceof ServerLevel server)) return 0D;
        @SuppressWarnings("unchecked")
        RecipeType<AntimatterBoostRecipe> type =
                (RecipeType<AntimatterBoostRecipe>) (RecipeType<?>) FTBICRecipes.ANTIMATTER_BOOST.get();
        for (RecipeHolder<AntimatterBoostRecipe> holder : server.getRecipeManager().getAllRecipesFor(type)) {
            if (holder.value().ingredient().test(stack)) {
                return Math.max(0D, holder.value().boost());
            }
        }
        return 0D;
    }

    /**
     * Tries to place one antimatter into the output slot. If the slot is full
     * or holds a different item, production pauses without wasting energy.
     */
    private boolean tryOutput() {
        if (outputItems.length == 0) return false;

        ItemStack result = new ItemStack(FTBICItems.ANTIMATTER.item.get());
        ItemStack current = outputItems[0];
        if (current.isEmpty()) {
            outputItems[0] = result;
        } else if (current.getItem() == result.getItem()
                && current.getCount() < current.getMaxStackSize()) {
            current.grow(1);
        } else {
            return false;
        }

        progress = Math.max(0D, progress - PRODUCTION_THRESHOLD);
        setChanged();
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide()) return;

        // A boost item is consumed once and supplies a finite amount of
        // boosted work. It is not a permanent multiplier.
        if (boostCharge <= 0D && inputItems.length > 0 && !inputItems[0].isEmpty()) {
            double newBoost = boostFor(inputItems[0]);
            if (newBoost > 0D) {
                boostCharge = newBoost;
                inputItems[0].shrink(1);
                if (inputItems[0].isEmpty()) inputItems[0] = ItemStack.EMPTY;
                setChanged();
            }
        }

        // If a completed unit cannot be inserted, hold the accumulated work
        // and stop drawing power until the output slot is cleared.
        if (progress >= PRODUCTION_THRESHOLD && !tryOutput()) return;
        if (energy <= 0D) return;

        double drain = Math.min(energy, Math.max(0D, electricBlockInstance.maxEnergyInput.get()));
        if (drain <= 0D) return;

        double boostMultiplier = Math.max(1D, FTBICConfig.MACHINES.ANTIMATTER_CONSTRUCTOR_BOOST.get());
        double boostedPart = Math.min(boostCharge, drain);
        double normalPart = drain - boostedPart;

        energy -= drain;
        boostCharge -= boostedPart;
        progress += boostedPart * boostMultiplier + normalPart;
        active = true;
        setChanged();

        if (progress >= PRODUCTION_THRESHOLD) {
            tryOutput();
        }
    }
}
