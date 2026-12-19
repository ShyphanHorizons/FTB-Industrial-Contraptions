package com.ftbicolor;

import com.mojang.serialization.Codec;
import dev.ftb.mods.ftbic.block.ElectricBlock;
import dev.ftb.mods.ftbic.block.ElectricBlockInstance;
import dev.ftb.mods.ftbic.block.FTBICElectricBlocks;
import dev.ftb.mods.ftbic.block.FTBICBlocks;
import dev.ftb.mods.ftbic.block.SprayPaintable;
import dev.ftb.mods.ftbic.registry.ModCreativeTabs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Mod(FTBIColor.MODID)
public final class FTBIColor {
    public static final String MODID = "ftbicolor";
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    public static final BooleanProperty PAINTED = BooleanProperty.create("painted");

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final Supplier<net.minecraft.core.component.DataComponentType<String>> PICKED_COLOR =
            COMPONENTS.registerComponentType("picked_color",
                    builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredBlock<ColoredBlock> COLORED_MACHINE_BLOCK = BLOCKS.register("colored_machine_block",
            id -> new ColoredBlock(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(5F, 6F).requiresCorrectToolForDrops()));
    public static final DeferredBlock<ColoredBlock> COLORED_ADVANCED_MACHINE_BLOCK = BLOCKS.register("colored_advanced_machine_block",
            id -> new ColoredBlock(BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(5F, 6F).requiresCorrectToolForDrops()));
    public static final DeferredBlock<ColoredBlock> COLORED_REINFORCED_STONE = BLOCKS.register("colored_reinforced_stone",
            id -> new ColoredBlock(BlockBehaviour.Properties.of().sound(SoundType.STONE).strength(10F, 10_000_000_000F).requiresCorrectToolForDrops()));
    public static final DeferredBlock<ColoredBlock> COLORED_REINFORCED_GLASS = BLOCKS.register("colored_reinforced_glass",
            id -> new ColoredBlock(BlockBehaviour.Properties.of().sound(SoundType.GLASS).strength(10F, 10_000_000_000F).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredItem<BlockItem> COLORED_MACHINE_BLOCK_ITEM = ITEMS.register("colored_machine_block",
            id -> new ColoredBlockItem(COLORED_MACHINE_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> COLORED_ADVANCED_MACHINE_BLOCK_ITEM = ITEMS.register("colored_advanced_machine_block",
            id -> new ColoredBlockItem(COLORED_ADVANCED_MACHINE_BLOCK.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> COLORED_REINFORCED_STONE_ITEM = ITEMS.register("colored_reinforced_stone",
            id -> new ColoredBlockItem(COLORED_REINFORCED_STONE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> COLORED_REINFORCED_GLASS_ITEM = ITEMS.register("colored_reinforced_glass",
            id -> new ColoredBlockItem(COLORED_REINFORCED_GLASS.get(), new Item.Properties()));

    public static final Map<DyeColor, DeferredItem<ColorSprayPaintCanItem>> SPRAY_PAINT_CANS = new EnumMap<>(DyeColor.class);
    public static final List<DeferredItem<? extends Item>> CREATIVE_ITEMS = new ArrayList<>();

    static {
        CREATIVE_ITEMS.add(COLORED_MACHINE_BLOCK_ITEM);
        CREATIVE_ITEMS.add(COLORED_ADVANCED_MACHINE_BLOCK_ITEM);
        CREATIVE_ITEMS.add(COLORED_REINFORCED_STONE_ITEM);
        CREATIVE_ITEMS.add(COLORED_REINFORCED_GLASS_ITEM);
        for (DyeColor color : DyeColor.values()) {
            if (color == DyeColor.BLACK || color == DyeColor.WHITE) continue;
            DeferredItem<ColorSprayPaintCanItem> can = ITEMS.register(color.getName() + "_spray_paint_can",
                    id -> new ColorSprayPaintCanItem(new Item.Properties().stacksTo(1), color));
            SPRAY_PAINT_CANS.put(color, can);
            CREATIVE_ITEMS.add(can);
        }
    }

    public FTBIColor(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(FTBIColor::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != ModCreativeTabs.FTBIC_TAB.getKey()) return;
        for (DeferredItem<? extends Item> item : CREATIVE_ITEMS) event.accept(item.get());
    }

    public static boolean consumeVanillaCan(UseOnContext context, boolean dark) {
        return paintWithCan(context, dark ? DyeColor.BLACK : DyeColor.WHITE) != InteractionResult.PASS;
    }

    public static InteractionResult paintWithCan(UseOnContext context, DyeColor color) {
        if (!paint(context, color)) return InteractionResult.PASS;
        if (context.getLevel().isClientSide()) {
            float pitch = 2.6F + (context.getLevel().getRandom().nextFloat()
                    - context.getLevel().getRandom().nextFloat()) * 0.8F;
            context.getLevel().playSound(context.getPlayer(), context.getClickedPos(),
                    SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 0.5F, pitch);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.CONSUME;
    }

    public static boolean paint(UseOnContext context, DyeColor color) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (block == FTBICBlocks.MACHINE_BLOCK.get()) {
            level.setBlock(pos, COLORED_MACHINE_BLOCK.get().defaultBlockState()
                    .setValue(COLOR, color).setValue(PAINTED, true), 3);
            return true;
        }
        if (block == FTBICBlocks.ADVANCED_MACHINE_BLOCK.get()) {
            level.setBlock(pos, COLORED_ADVANCED_MACHINE_BLOCK.get().defaultBlockState()
                    .setValue(COLOR, color).setValue(PAINTED, true), 3);
            return true;
        }
        if (block == FTBICBlocks.REINFORCED_STONE.get()) {
            level.setBlock(pos, COLORED_REINFORCED_STONE.get().defaultBlockState()
                    .setValue(COLOR, color).setValue(PAINTED, true), 3);
            return true;
        }
        if (block == FTBICBlocks.REINFORCED_GLASS.get()) {
            level.setBlock(pos, COLORED_REINFORCED_GLASS.get().defaultBlockState()
                    .setValue(COLOR, color).setValue(PAINTED, true), 3);
            return true;
        }

        if (state.hasProperty(COLOR)) {
            BlockState target = state.setValue(COLOR, color);
            if (target.hasProperty(PAINTED)) target = target.setValue(PAINTED, true);
            if (target.hasProperty(SprayPaintable.DARK)) target = target.setValue(SprayPaintable.DARK, color == DyeColor.BLACK);
            if (target == state) return false;
            level.setBlock(pos, target, 3);
            return true;
        }

        if (block instanceof SprayPaintable paintable) {
            return paintable.paint(state, level, pos, color == DyeColor.BLACK);
        }
        return false;
    }

    public static final class ColoredBlock extends Block {
        public ColoredBlock(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(COLOR, DyeColor.WHITE).setValue(PAINTED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(COLOR, PAINTED);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            ItemStack stack = super.getCloneItemStack(level, pos, state);
            if (state.getValue(PAINTED) || state.getValue(COLOR) != DyeColor.WHITE) {
                stack.set(PICKED_COLOR.get(), state.getValue(COLOR).getSerializedName());
            }
            return stack;
        }
    }

    public static final class ColoredBlockItem extends BlockItem {
        public ColoredBlockItem(Block block, Item.Properties properties) {
            super(block, properties);
        }

        @Override
        protected BlockState getPlacementState(BlockPlaceContext context) {
            BlockState state = super.getPlacementState(context);
            if (state == null) return null;
            String selected = context.getItemInHand().get(PICKED_COLOR.get());
            DyeColor color = selected == null ? DyeColor.WHITE : DyeColor.byName(selected, DyeColor.WHITE);
            return state.setValue(COLOR, color).setValue(PAINTED, selected != null);
        }
    }

    public static final class ColorSprayPaintCanItem extends Item {
        private final DyeColor color;
        public ColorSprayPaintCanItem(Item.Properties properties, DyeColor color) {
            super(properties);
            this.color = color;
        }
        public DyeColor getColor() {
            return color;
        }
        @Override
        public InteractionResult useOn(UseOnContext context) {
            return paintWithCan(context, color);
        }
    }

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ClientColors {
        private ClientColors() {}

        @SubscribeEvent
        public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
            net.minecraft.client.color.block.BlockColor handler = (state, level, pos, tintIndex) ->
                    state.hasProperty(COLOR) ? state.getValue(COLOR).getTextureDiffuseColor() : -1;
            event.register(handler, COLORED_MACHINE_BLOCK.get(), COLORED_ADVANCED_MACHINE_BLOCK.get(),
                    COLORED_REINFORCED_STONE.get(), COLORED_REINFORCED_GLASS.get());
            for (ElectricBlockInstance instance : FTBICElectricBlocks.ALL) {
                event.register(handler, instance.block.get());
            }
        }

        @SubscribeEvent
        public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
            net.minecraft.client.color.item.ItemColor blockHandler = (stack, tintIndex) -> {
                String selected = stack.get(PICKED_COLOR.get());
                return selected == null ? DyeColor.WHITE.getTextureDiffuseColor()
                        : DyeColor.byName(selected, DyeColor.WHITE).getTextureDiffuseColor();
            };
            event.register(blockHandler, COLORED_MACHINE_BLOCK_ITEM.get(), COLORED_ADVANCED_MACHINE_BLOCK_ITEM.get(),
                    COLORED_REINFORCED_STONE_ITEM.get(), COLORED_REINFORCED_GLASS_ITEM.get());
        }
    }
}
