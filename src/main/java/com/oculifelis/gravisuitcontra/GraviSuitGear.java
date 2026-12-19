package com.oculifelis.gravisuitcontra;

import com.mojang.serialization.Codec;
import dev.ftb.mods.ftbic.item.ElectricItem;
import dev.ftb.mods.ftbic.item.EnergyArmorItem;
import dev.ftb.mods.ftbic.item.FTBICArmorMaterials;
import dev.ftb.mods.ftbic.item.BatteryItem;
import dev.ftb.mods.ftbic.util.EnergyItemHandler;
import dev.ftb.mods.ftbic.util.EnergyTier;
import dev.ftb.mods.ftbic.registry.ModDataComponents;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GraviSuitGear {
    private GraviSuitGear() {}

    public record Flight(double flightCost, double hoverCost, double thrust, double maxClimb,
                         double hoverFall, float flySpeed) {}
    public record Shield(double idleCost, double damageCost, double deathCost) {}
    public record Mode(String name, int radius, float speed, float cost, int level) {}
    public record GearStats(double capacity, double transfer, double useCost, float digSpeed,
                            Flight flight, Shield shield, List<Mode> modes,
                            double xpFactor, int maxBlocks) {
        public static GearStats pack(double capacity, double transfer, Flight flight) {
            return new GearStats(capacity, transfer, 0D, 1F, flight, null, List.of(), 0D, 0);
        }
        public static GearStats armor(double capacity, double transfer, Flight flight, Shield shield) {
            return new GearStats(capacity, transfer, 0D, 1F, flight, shield, List.of(), 0D, 0);
        }
        public static GearStats tool(double capacity, double useCost, float digSpeed,
                                     List<Mode> modes, double xpFactor, int maxBlocks) {
            return new GearStats(capacity, 0D, useCost, digSpeed, null, null, modes, xpFactor, maxBlocks);
        }
        public Mode mode(int index) {
            if (modes.isEmpty()) return new Mode("normal", 0, 1F, 1F, 0);
            return modes.get(Math.floorMod(index, modes.size()));
        }
        public int level(int xp) {
            return xpFactor <= 0D || xp <= 0 ? 0 : (int) Math.floor(Math.sqrt(xp / xpFactor));
        }
    }

    public interface HasGearStats { GearStats defaultStats(); }
    public interface JetpackGear {}

    public static final class Components {
        public static final DeferredRegister.DataComponents REGISTRY =
                DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, GraviSuitContra.MODID);
        public static final Supplier<net.minecraft.core.component.DataComponentType<Integer>> MODE =
                REGISTRY.registerComponentType("mode", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
        public static final Supplier<net.minecraft.core.component.DataComponentType<Integer>> XP =
                REGISTRY.registerComponentType("xp", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
        public static final Supplier<net.minecraft.core.component.DataComponentType<Boolean>> FLIGHT =
                REGISTRY.registerComponentType("flight", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
        public static final Supplier<net.minecraft.core.component.DataComponentType<Boolean>> HOVER =
                REGISTRY.registerComponentType("hover", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
        public static final Supplier<net.minecraft.core.component.DataComponentType<Boolean>> SHIELD =
                REGISTRY.registerComponentType("shield", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
        private Components() {}
    }

    public static final class ModItems {
        public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(GraviSuitContra.MODID);
        public static final DeferredRegister<CreativeModeTab> TABS =
                DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GraviSuitContra.MODID);
        public static final List<DeferredItem<? extends Item>> ALL = new ArrayList<>();
        public static final List<DeferredItem<? extends Item>> ENERGY = new ArrayList<>();

        public static final GearStats GRAVITATION_STATS = GearStats.armor(
                30_000_000D, 2_048D, new Flight(25D, 0D, 0D, 0.4D, 0.1D, 0.1F),
                new Shield(40D, 20_000D, 2_000_000D));
        public static final GearStats JETPACK_STATS = GearStats.pack(
                3_000_000D, 0D, new Flight(10D, 3D, 0.15D, 0.45D, 0.12D, 0.05F));
        public static final GearStats CARBON_JETPACK_STATS = GearStats.pack(
                3_000_000D, 0D, new Flight(10D, 3D, 0.15D, 0.45D, 0.12D, 0.05F));
        public static final GearStats ADVANCED_LAPPACK_STATS = GearStats.pack(3_000_000D, 512D, null);
        public static final GearStats ULTIMATE_LAPPACK_STATS = GearStats.pack(60_000_000D, 2_048D, null);
        public static final GearStats EPIC_LAPPACK_STATS = GearStats.pack(600_000_000D, 8_192D, null);
        public static final GearStats DRILL_STATS = GearStats.tool(400_000D, 80D, 16F, List.of(
                new Mode("normal", 0, 1F, 1F, 0),
                new Mode("low_power", 0, 0.5F, 0.4F, 0),
                new Mode("fine", 0, 0.15F, 1F, 0),
                new Mode("big_holes", 1, 0.4F, 1F, 0),
                new Mode("are_you_serious", 2, 0.25F, 1F, 1),
                new Mode("world_shatterer", 3, 0.15F, 1F, 2)), 200D, 0);
        public static final GearStats CHAINSAW_STATS = GearStats.tool(400_000D, 80D, 14F, List.of(
                new Mode("normal", 0, 1F, 1F, 0),
                new Mode("treecapitator", 0, 1F, 1F, 0)), 0D, 256);
        public static final GearStats VAJRA_STATS = GearStats.tool(3_000_000D, 3_000D, 2_000F, List.of(
                new Mode("normal", 0, 1F, 1F, 0),
                new Mode("silk", 0, 1F, 1F, 0)), 0D, 0);

        public static final DeferredItem<GravitationChestplateItem> GRAVITATION_CHESTPLATE =
                energy(item("gravitation_chestplate", p -> new GravitationChestplateItem(p.rarity(Rarity.EPIC).fireResistant(), GRAVITATION_STATS)));
        public static final DeferredItem<JetpackItem> ADVANCED_JETPACK =
                energy(item("advanced_jetpack", p -> new JetpackItem(p.rarity(Rarity.UNCOMMON), JETPACK_STATS)));
        public static final DeferredItem<AdvancedCarbonChestplateItem> ADVANCED_CARBON_CHESTPLATE =
                energy(item("advanced_carbon_chestplate", p -> new AdvancedCarbonChestplateItem(p.rarity(Rarity.RARE), CARBON_JETPACK_STATS)));
        public static final DeferredItem<ChestEnergyItem> ADVANCED_LAPPACK =
                energy(item("advanced_lappack", p -> new ChestEnergyItem(p, ADVANCED_LAPPACK_STATS)));
        public static final DeferredItem<ChestEnergyItem> ULTIMATE_LAPPACK =
                energy(item("ultimate_lappack", p -> new ChestEnergyItem(p.rarity(Rarity.RARE), ULTIMATE_LAPPACK_STATS)));
        public static final DeferredItem<ChestEnergyItem> EPIC_LAPPACK =
                energy(item("epic_lappack", p -> new ChestEnergyItem(p.rarity(Rarity.EPIC).fireResistant(), EPIC_LAPPACK_STATS)));
        public static final DeferredItem<DrillItem> ADVANCED_DRILL =
                energy(item("advanced_drill", p -> new DrillItem(p.rarity(Rarity.UNCOMMON), EnergyTier.HV, DRILL_STATS)));
        public static final DeferredItem<ChainsawItem> ADVANCED_CHAINSAW =
                energy(item("advanced_chainsaw", p -> new ChainsawItem(p.rarity(Rarity.UNCOMMON), EnergyTier.HV, CHAINSAW_STATS)));
        public static final DeferredItem<VajraItem> VAJRA =
                energy(item("vajra", p -> new VajraItem(p.rarity(Rarity.EPIC).fireResistant(), EnergyTier.EV, VAJRA_STATS)));

        public static final DeferredItem<Item> SUPERCONDUCTOR_COVER = part("superconductor_cover");
        public static final DeferredItem<Item> SUPERCONDUCTOR = part("superconductor");
        public static final DeferredItem<Item> COOLING_CORE = part("cooling_core");
        public static final DeferredItem<Item> MAGNETRON = part("magnetron");
        public static final DeferredItem<Item> GRAVITATION_ENGINE = part("gravitation_engine");
        public static final DeferredItem<Item> VAJRA_CORE = part("vajra_core");
        public static final DeferredItem<Item> ENGINE_BOOSTER = part("engine_booster");

        public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
                () -> CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.gravisuitcontra"))
                        .icon(() -> new ItemStack(GRAVITATION_CHESTPLATE.get()))
                        .displayItems((params, output) -> {
                            for (DeferredItem<? extends Item> item : ALL) {
                                output.accept(item.get());
                                if (ENERGY.contains(item) && item.get() instanceof EnergyItemHandler handler) {
                                    ItemStack full = new ItemStack(item.get());
                                    handler.setEnergy(full, handler.getEnergyCapacity(full));
                                    output.accept(full);
                                }
                            }
                        }).build());

        private static <T extends Item> DeferredItem<T> item(String name, java.util.function.Function<Item.Properties, T> factory) {
            DeferredItem<T> registered = REGISTRY.register(name, id -> factory.apply(new Item.Properties()));
            ALL.add(registered);
            return registered;
        }
        private static <T extends Item> DeferredItem<T> energy(DeferredItem<T> item) {
            ENERGY.add(item);
            return item;
        }
        private static DeferredItem<Item> part(String name) {
            return item(name, Item::new);
        }
        public static void registerCapabilities(RegisterCapabilitiesEvent event) {
            for (DeferredItem<? extends Item> item : ENERGY) {
                event.registerItem(Capabilities.EnergyStorage.ITEM,
                        (stack, context) -> stack.getItem() instanceof EnergyItemHandler handler
                                ? new EnergyAdapter(stack, handler) : null, item.get());
            }
        }
        private ModItems() {}
    }

    public static final class ChestEnergyItem extends ArmorItem implements EnergyItemHandler, HasGearStats {
        private final GearStats stats;
        public ChestEnergyItem(Item.Properties properties, GearStats stats) {
            super(FTBICArmorMaterials.CARBON, ArmorItem.Type.CHESTPLATE, properties.stacksTo(1));
            this.stats = stats;
        }
        @Override public GearStats defaultStats() { return stats; }
        @Override public double getEnergyCapacity(ItemStack stack) { return stats(stack).capacity(); }
        @Override public boolean canExtractEnergy() { return true; }
        @Override public boolean isBarVisible(ItemStack stack) { return stack.has(ModDataComponents.ENERGY.get()); }
        @Override public int getBarWidth(ItemStack stack) {
            double cap = getEnergyCapacity(stack);
            return cap <= 0D ? 0 : (int) Math.round(Math.max(0D, Math.min(13D, getEnergy(stack) / cap * 13D)));
        }
        @Override public int getBarColor(ItemStack stack) { return 0xFFEE3030; }
        @Override @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("item.ftbic.tooltip.energy",
                    EnergyItemHandler.formatEnergy(getEnergy(stack)),
                    EnergyItemHandler.formatEnergy(getEnergyCapacity(stack))).withStyle(net.minecraft.ChatFormatting.GRAY));
            if (stats(stack).transfer() > 0D) {
                tooltip.add(Component.translatable("tooltip.gravisuitcontra.charges",
                        EnergyItemHandler.formatEnergy(stats(stack).transfer())).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            }
        }
        protected GearStats stats(ItemStack stack) { return defaultStats(); }
    }

    public static final class JetpackItem extends ChestEnergyItem implements JetpackGear {
        public JetpackItem(Item.Properties props, GearStats stats) { super(props, stats); }
        @Override @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            toggleTooltip("tooltip.gravisuitcontra.hover", stack.getOrDefault(Components.HOVER.get(), false), tooltip);
        }
    }

    public static final class AdvancedCarbonChestplateItem extends EnergyArmorItem implements HasGearStats, JetpackGear {
        private final GearStats stats;
        public AdvancedCarbonChestplateItem(Item.Properties props, GearStats stats) {
            super(props, dev.ftb.mods.ftbic.util.EnergyArmorMaterial.CARBON, FTBICArmorMaterials.CARBON);
            this.stats = stats;
        }
        @Override public GearStats defaultStats() { return stats; }
        @Override public double getEnergyCapacity(ItemStack stack) { return stats.capacity(); }
        @Override @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            toggleTooltip("tooltip.gravisuitcontra.hover", stack.getOrDefault(Components.HOVER.get(), false), tooltip);
        }
    }

    public static final class GravitationChestplateItem extends EnergyArmorItem implements HasGearStats {
        private final GearStats stats;
        public GravitationChestplateItem(Item.Properties props, GearStats stats) {
            super(props, dev.ftb.mods.ftbic.util.EnergyArmorMaterial.QUANTUM, FTBICArmorMaterials.QUANTUM);
            this.stats = stats;
        }
        @Override public GearStats defaultStats() { return stats; }
        @Override public double getEnergyCapacity(ItemStack stack) { return stats.capacity(); }
        @Override @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("tooltip.gravisuitcontra.flight",
                    Component.translatable(stack.getOrDefault(Components.FLIGHT.get(), false) ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off")));
            tooltip.add(Component.translatable("tooltip.gravisuitcontra.shield",
                    Component.translatable(stack.getOrDefault(Components.SHIELD.get(), false) ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off")));
        }
    }

    public static class ElectricToolItem extends ElectricItem implements HasGearStats {
        private final GearStats stats;
        public ElectricToolItem(Item.Properties props, EnergyTier tier, GearStats stats) {
            super(props.stacksTo(1), tier, 0D);
            this.stats = stats;
        }
        @Override public GearStats defaultStats() { return stats; }
        @Override public double getEnergyCapacity(ItemStack stack) { return stats.capacity(); }
        @Override public boolean canExtractEnergy() { return true; }
        public boolean handles(BlockState state) { return false; }
        public GearStats.Mode mode(ItemStack stack) {
            int current = stack.getOrDefault(Components.MODE.get(), 0);
            GearStats.Mode selected = stats.mode(current);
            int level = stats.level(stack.getOrDefault(Components.XP.get(), 0));
            if (selected.level() <= level) return selected;
            for (GearStats.Mode candidate : stats.modes()) if (candidate.level() <= level) return candidate;
            return stats.mode(0);
        }
        public int level(ItemStack stack) { return stats.level(stack.getOrDefault(Components.XP.get(), 0)); }
        public double blockCost(ItemStack stack) { return stats.useCost() * mode(stack).cost(); }
        public boolean powered(ItemStack stack) { return getEnergy(stack) >= blockCost(stack); }
        public boolean useBlock(ItemStack stack) {
            double cost = blockCost(stack);
            if (getEnergy(stack) < cost) return false;
            setEnergy(stack, getEnergy(stack) - cost);
            return true;
        }
        @Override public float getDestroySpeed(ItemStack stack, BlockState state) {
            return !handles(state) || !powered(stack) ? 1F : stats.digSpeed() * mode(stack).speed();
        }
        @Override public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
            return handles(state) && powered(stack);
        }
        @Override public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
            if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0F) useBlock(stack);
            return true;
        }
        @Override public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (!attacker.level().isClientSide() && !(attacker instanceof Player player && player.isCreative())) useBlock(stack);
        }
        public GearStats.Mode cycleMode(ItemStack stack) {
            int current = stack.getOrDefault(Components.MODE.get(), 0);
            int level = level(stack);
            for (int step = 1; step <= Math.max(1, stats.modes().size()); step++) {
                int next = Math.floorMod(current + step, Math.max(1, stats.modes().size()));
                if (stats.mode(next).level() <= level) {
                    stack.set(Components.MODE.get(), next);
                    return stats.mode(next);
                }
            }
            return stats.mode(current);
        }
        @Override @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            if (stats.modes().size() > 1) tooltip.add(Component.translatable("tooltip.gravisuitcontra.mode", modeName(mode(stack))).withStyle(net.minecraft.ChatFormatting.AQUA));
            if (stats.xpFactor() > 0D) tooltip.add(Component.translatable("tooltip.gravisuitcontra.level", level(stack), stack.getOrDefault(Components.XP.get(), 0)).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    }

    public static final class DrillItem extends ElectricToolItem {
        public DrillItem(Item.Properties props, EnergyTier tier, GearStats stats) { super(props, tier, stats); }
        @Override public boolean handles(BlockState state) {
            return (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL))
                    && !state.is(BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
        }
    }
    public static final class ChainsawItem extends ElectricToolItem {
        public static final String TREECAPITATOR = "treecapitator";
        public ChainsawItem(Item.Properties props, EnergyTier tier, GearStats stats) { super(props, tier, stats); }
        @Override public boolean handles(BlockState state) {
            return state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.LEAVES)
                    || state.is(BlockTags.WOOL) || state.is(BlockTags.SWORD_EFFICIENT)
                    || state.is(net.minecraft.world.level.block.Blocks.COBWEB);
        }
        public boolean treecapitator(ItemStack stack) { return TREECAPITATOR.equals(mode(stack).name()); }
    }
    public static final class VajraItem extends ElectricToolItem {
        public VajraItem(Item.Properties props, EnergyTier tier, GearStats stats) { super(props, tier, stats); }
        @Override public boolean handles(BlockState state) { return true; }
        public boolean silk(ItemStack stack) { return "silk".equals(mode(stack).name()); }
    }

    public static final class KeyPayload implements CustomPacketPayload {
        public static final byte FLIGHT_OR_HOVER = 0;
        public static final byte MODE_OR_SHIELD = 1;
        public static final byte THRUST = 2;
        public static final byte HOVER_TICK = 3;
        public static final Type<KeyPayload> TYPE = new Type<>(GraviSuitContra.id("key"));
        public static final StreamCodec<FriendlyByteBuf, KeyPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.BYTE, p -> p.key, KeyPayload::new);
        private final byte key;
        public KeyPayload(byte key) { this.key = key; }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar(GraviSuitContra.MODID).playToServer(TYPE, STREAM_CODEC, KeyPayload::handle);
        }
        private static void handle(KeyPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    if (payload.key == THRUST) JetpackLogic.tick(player, true, true);
                    else if (payload.key == HOVER_TICK) JetpackLogic.tick(player, false, true);
                    else GearEvents.handleKey(player, payload.key);
                }
            });
        }
    }

    public static final class JetpackLogic {
        private JetpackLogic() {}
        public static boolean tick(Player player, boolean jumping, boolean applyMotion) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof JetpackGear) || !(chest.getItem() instanceof EnergyItemHandler handler)
                    || !(chest.getItem() instanceof HasGearStats hasStats) || hasStats.defaultStats().flight() == null) return false;
            Flight flight = hasStats.defaultStats().flight();
            if (player.getAbilities().flying || player.isSpectator() || player.isPassenger() || player.isFallFlying()) return false;
            boolean server = !player.level().isClientSide();
            boolean creative = player.isCreative();
            double energy = handler.getEnergy(chest);
            Vec3 velocity = player.getDeltaMovement();
            if (jumping && (creative || energy >= flight.flightCost())) {
                if (applyMotion) {
                    double nextY = Math.min(velocity.y + flight.thrust(), flight.maxClimb());
                    player.setDeltaMovement(velocity.x, Math.max(nextY, velocity.y), velocity.z);
                }
                if (server) {
                    if (!creative) handler.setEnergy(chest, Math.max(0D, energy - flight.flightCost()));
                    player.resetFallDistance();
                }
                return true;
            }
            boolean hover = chest.getOrDefault(Components.HOVER.get(), false);
            if (!hover || player.onGround() || (!creative && energy < flight.hoverCost())) return false;
            if (velocity.y < -flight.hoverFall()) {
                if (applyMotion) player.setDeltaMovement(velocity.x, -flight.hoverFall(), velocity.z);
                if (server) {
                    if (!creative) handler.setEnergy(chest, Math.max(0D, energy - flight.hoverCost()));
                    player.resetFallDistance();
                }
                return true;
            }
            return false;
        }
    }

    public static final class GearEvents {
        private static final String FLIGHT_FLAG = "gravisuitcontra_flight";
        private static boolean breaking;
        private GearEvents() {}
        public static void register(IEventBus bus) {
            bus.addListener(GearEvents::onPlayerTick);
            bus.addListener(EventPriority.HIGH, GearEvents::onDamage);
            bus.addListener(GearEvents::onDeath);
            bus.addListener(EventPriority.LOWEST, GearEvents::onBreak);
        }
        private static void onPlayerTick(PlayerTickEvent.Post event) {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            tickFlight(player);
            tickCharging(player);
            tickShield(player);
        }
        private static void tickFlight(ServerPlayer player) {
            boolean granted = player.getPersistentData().getBoolean(FLIGHT_FLAG);
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            Flight flight = null;
            if (chest.getItem() instanceof GravitationChestplateItem item
                    && chest.getOrDefault(Components.FLIGHT.get(), false)) flight = item.defaultStats().flight();
            boolean want = flight != null && chest.getItem() instanceof EnergyItemHandler h
                    && (player.isCreative() || h.getEnergy(chest) >= flight.flightCost());
            if (player.isCreative() || player.isSpectator()) {
                if (granted) {
                    player.getAbilities().setFlyingSpeed(0.05F);
                    player.getPersistentData().remove(FLIGHT_FLAG);
                    player.onUpdateAbilities();
                }
                return;
            }
            if (want) {
                player.getAbilities().mayfly = true;
                player.getAbilities().setFlyingSpeed(flight.flySpeed());
                player.getPersistentData().putBoolean(FLIGHT_FLAG, true);
                if (player.getAbilities().flying && !player.isCreative()) {
                    EnergyItemHandler h = (EnergyItemHandler) chest.getItem();
                    h.setEnergy(chest, Math.max(0D, h.getEnergy(chest) - flight.flightCost()));
                    player.resetFallDistance();
                    if (h.getEnergy(chest) < flight.flightCost()) revokeFlight(player, false);
                }
                player.onUpdateAbilities();
            } else if (granted) {
                boolean keepMayfly = chest.getItem() instanceof EnergyItemHandler h
                        && chest.is(dev.ftb.mods.ftbic.item.FTBICItems.QUANTUM_CHESTPLATE.get()) && h.getEnergy(chest) > 0D;
                revokeFlight(player, keepMayfly);
            }
        }
        private static void revokeFlight(ServerPlayer player, boolean keepMayfly) {
            if (!keepMayfly) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
            player.getAbilities().setFlyingSpeed(0.05F);
            player.getPersistentData().remove(FLIGHT_FLAG);
            player.onUpdateAbilities();
        }
        public static double tickCharging(Player player) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof HasGearStats stats) || !(chest.getItem() instanceof EnergyItemHandler source)
                    || stats.defaultStats().transfer() <= 0D) return 0D;
            double budget = Math.min(stats.defaultStats().transfer(), source.getEnergy(chest));
            if (budget <= 0D) return 0D;
            double moved = 0D;
            Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            seen.add(chest);
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize() && moved < budget; i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.isEmpty() || !seen.add(stack) || !(stack.getItem() instanceof EnergyItemHandler target)
                        || !target.canInsertEnergy() || stack.getItem() instanceof BatteryItem) continue;
                double amount = target.insertEnergy(stack, Math.min(budget - moved, target.getEnergyCapacity(stack) - target.getEnergy(stack)), false);
                moved += amount;
            }
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (moved >= budget) break;
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isEmpty() || !seen.add(stack) || !(stack.getItem() instanceof EnergyItemHandler target)
                        || !target.canInsertEnergy() || stack.getItem() instanceof BatteryItem || stack == chest) continue;
                double amount = target.insertEnergy(stack, Math.min(budget - moved, target.getEnergyCapacity(stack) - target.getEnergy(stack)), false);
                moved += amount;
            }
            if (moved > 0D) source.setEnergy(chest, Math.max(0D, source.getEnergy(chest) - moved));
            return moved;
        }
        private static boolean wearsShieldSet(LivingEntity entity) {
            return entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof GravitationChestplateItem
                    && entity.getItemBySlot(EquipmentSlot.HEAD).is(dev.ftb.mods.ftbic.item.FTBICItems.QUANTUM_HELMET.get())
                    && entity.getItemBySlot(EquipmentSlot.LEGS).is(dev.ftb.mods.ftbic.item.FTBICItems.QUANTUM_LEGGINGS.get())
                    && entity.getItemBySlot(EquipmentSlot.FEET).is(dev.ftb.mods.ftbic.item.FTBICItems.QUANTUM_BOOTS.get());
        }
        private static Shield activeShield(LivingEntity entity) {
            ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof GravitationChestplateItem gear)
                    || !chest.getOrDefault(Components.SHIELD.get(), false) || !wearsShieldSet(entity)) return null;
            return gear.defaultStats().shield();
        }
        private static void tickShield(ServerPlayer player) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof GravitationChestplateItem gear)
                    || !chest.getOrDefault(Components.SHIELD.get(), false) || player.isCreative() || player.isSpectator()) return;
            Shield shield = gear.defaultStats().shield();
            if (shield == null || !wearsShieldSet(player) || gear.getEnergy(chest) < shield.idleCost()) {
                chest.set(Components.SHIELD.get(), false);
                player.displayClientMessage(Component.translatable("message.gravisuitcontra.shield_down"), true);
                return;
            }
            gear.setEnergy(chest, gear.getEnergy(chest) - shield.idleCost());
        }
        private static void onDamage(LivingDamageEvent.Pre event) {
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    || (entity instanceof Player player && (player.isCreative() || player.isSpectator()))) return;
            Shield shield = activeShield(entity);
            if (shield == null) return;
            ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
            GravitationChestplateItem gear = (GravitationChestplateItem) chest.getItem();
            float damage = event.getNewDamage();
            double cost = shield.damageCost() * damage;
            if (damage > 0F && gear.getEnergy(chest) >= cost) {
                gear.setEnergy(chest, gear.getEnergy(chest) - cost);
                event.setNewDamage(0F);
            }
        }
        private static void onDeath(LivingDeathEvent event) {
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    || (entity instanceof Player player && (player.isCreative() || player.isSpectator()))) return;
            Shield shield = activeShield(entity);
            if (shield == null || shield.deathCost() <= 0D) return;
            ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
            GravitationChestplateItem gear = (GravitationChestplateItem) chest.getItem();
            if (gear.getEnergy(chest) >= shield.deathCost()) {
                gear.setEnergy(chest, gear.getEnergy(chest) - shield.deathCost());
                entity.setHealth(entity.getMaxHealth());
                event.setCanceled(true);
            }
        }
        public static void handleKey(ServerPlayer player, byte key) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (key == KeyPayload.FLIGHT_OR_HOVER) {
                if (chest.getItem() instanceof GravitationChestplateItem) {
                    boolean on = !chest.getOrDefault(Components.FLIGHT.get(), false);
                    chest.set(Components.FLIGHT.get(), on);
                    player.displayClientMessage(Component.translatable("message.gravisuitcontra.flight",
                            Component.translatable(on ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off")), true);
                } else if (chest.getItem() instanceof JetpackGear) {
                    boolean on = !chest.getOrDefault(Components.HOVER.get(), false);
                    chest.set(Components.HOVER.get(), on);
                    player.displayClientMessage(Component.translatable("message.gravisuitcontra.hover",
                            Component.translatable(on ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off")), true);
                }
            } else if (key == KeyPayload.MODE_OR_SHIELD) {
                ItemStack held = player.getMainHandItem();
                if (held.getItem() instanceof ElectricToolItem tool) {
                    Mode mode = tool.cycleMode(held);
                    player.displayClientMessage(Component.translatable("message.gravisuitcontra.mode", modeName(mode)), true);
                } else if (chest.getItem() instanceof GravitationChestplateItem gear) {
                    boolean on = chest.getOrDefault(Components.SHIELD.get(), false);
                    if (!on && !wearsShieldSet(player)) {
                        player.displayClientMessage(Component.translatable("message.gravisuitcontra.shield_needs_set"), true);
                        return;
                    }
                    Shield shield = gear.defaultStats().shield();
                    if (!on && !player.isCreative() && (shield == null || gear.getEnergy(chest) < shield.idleCost())) {
                        player.displayClientMessage(Component.translatable("message.gravisuitcontra.shield_down"), true);
                        return;
                    }
                    chest.set(Components.SHIELD.get(), !on);
                    player.displayClientMessage(Component.translatable("message.gravisuitcontra.shield",
                            Component.translatable(on ? "tooltip.gravisuitcontra.off" : "tooltip.gravisuitcontra.on")), true);
                }
            }
        }
        private static void onBreak(BlockEvent.BreakEvent event) {
            if (breaking || !(event.getPlayer() instanceof ServerPlayer player)) return;
            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof ElectricToolItem tool) || !tool.powered(held)) return;
            BlockState state = event.getState();
            if (!tool.handles(state)) return;
            if (tool instanceof ChainsawItem saw && saw.treecapitator(held) && state.is(BlockTags.LOGS)) {
                fellTree(player, event.getPos());
            } else if (tool.mode(held).radius() > 0) {
                breakArea(player, event.getPos(), Direction.getApproximateNearest(player.getLookAngle()).getOpposite());
            }
        }
        public static int breakArea(ServerPlayer player, BlockPos origin, Direction face) {
            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof ElectricToolItem tool)) return 0;
            int radius = tool.mode(held).radius();
            if (radius <= 0) return 0;
            Level level = player.level();
            float originHardness = level.getBlockState(origin).getDestroySpeed(level, origin);
            Direction.Axis axis = face.getAxis();
            boolean creative = player.isCreative();
            double reserve = creative ? 0D : tool.blockCost(held) * 2D;
            int count = 0;
            breaking = true;
            try {
                for (int a = -radius; a <= radius; a++) for (int b = -radius; b <= radius; b++) {
                    if (a == 0 && b == 0) continue;
                    BlockPos pos = switch (axis) {
                        case X -> origin.offset(0, a, b);
                        case Y -> origin.offset(a, 0, b);
                        case Z -> origin.offset(a, b, 0);
                    };
                    if (!level.isLoaded(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || !tool.handles(state)) continue;
                    float hardness = state.getDestroySpeed(level, pos);
                    if (hardness < 0F || hardness > originHardness + 1.5F) continue;
                    if (!creative && tool.getEnergy(held) < reserve) return count;
                    if (player.gameMode.destroyBlock(pos)) count++;
                }
            } finally {
                breaking = false;
                if (!creative && count > 0 && tool.defaultStats().xpFactor() > 0D) {
                    held.set(Components.XP.get(), held.getOrDefault(Components.XP.get(), 0) + count);
                }
            }
            return count;
        }
        public static int fellTree(ServerPlayer player, BlockPos origin) {
            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof ElectricToolItem tool)) return 0;
            int max = Math.max(0, tool.defaultStats().maxBlocks());
            Level level = player.level();
            boolean creative = player.isCreative();
            double reserve = creative ? 0D : tool.blockCost(held) * 2D;
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            Set<BlockPos> visited = new HashSet<>();
            queue.add(origin);
            visited.add(origin);
            int count = 0;
            breaking = true;
            try {
                while (!queue.isEmpty() && count < max) {
                    BlockPos at = queue.removeFirst();
                    for (Direction direction : Direction.values()) {
                        BlockPos pos = at.relative(direction);
                        if (!visited.add(pos) || !level.isLoaded(pos)) continue;
                        BlockState state = level.getBlockState(pos);
                        if (!state.is(BlockTags.LOGS)) continue;
                        queue.addLast(pos);
                        if (!creative && tool.getEnergy(held) < reserve) return count;
                        if (player.gameMode.destroyBlock(pos)) count++;
                        if (count >= max) break;
                    }
                }
            } finally {
                breaking = false;
            }
            return count;
        }
    }

    private static final class EnergyAdapter implements IEnergyStorage {
        private final ItemStack stack;
        private final EnergyItemHandler handler;
        private EnergyAdapter(ItemStack stack, EnergyItemHandler handler) { this.stack = stack; this.handler = handler; }
        @Override public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!handler.canInsertEnergy()) return 0;
            return (int) Math.floor(handler.insertEnergy(stack, Math.max(0, maxReceive), simulate));
        }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            if (!handler.canExtractEnergy()) return 0;
            return (int) Math.floor(handler.extractEnergy(stack, Math.max(0, maxExtract), simulate));
        }
        @Override public int getEnergyStored() { return (int) Math.min(Integer.MAX_VALUE, Math.floor(handler.getEnergy(stack))); }
        @Override public int getMaxEnergyStored() { return (int) Math.min(Integer.MAX_VALUE, Math.floor(handler.getEnergyCapacity(stack))); }
        @Override public boolean canExtract() { return handler.canExtractEnergy(); }
        @Override public boolean canReceive() { return handler.canInsertEnergy(); }
    }

    public static GearStats stats(ItemStack stack) {
        return stack.getItem() instanceof HasGearStats item ? item.defaultStats() : null;
    }
    public static Mode mode(ItemStack stack) {
        GearStats stats = stats(stack);
        return stats == null ? new Mode("normal", 0, 1F, 1F, 0)
                : stats.mode(stack.getOrDefault(Components.MODE.get(), 0));
    }
    public static Component modeName(Mode mode) { return Component.translatable("mode.gravisuitcontra." + mode.name()); }
    private static void toggleTooltip(String key, boolean on, List<Component> tooltip) {
        tooltip.add(Component.translatable(key,
                Component.translatable(on ? "tooltip.gravisuitcontra.on" : "tooltip.gravisuitcontra.off"))
                .withStyle(on ? net.minecraft.ChatFormatting.AQUA : net.minecraft.ChatFormatting.DARK_GRAY));
    }
}