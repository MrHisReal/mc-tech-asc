package dev.mctechasc;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.items.wrapper.EmptyItemHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ComputerUpload.ID)
public class ComputerUpload {
    public static final String ID = "mctechasc";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredItem<AetherItem> AETHER = ITEMS.registerItem("aether", AetherItem::new);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final DeferredBlock<AetherCoreBlock> AETHER_CORE = BLOCKS.registerBlock("aether_core", AetherCoreBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AetherCoreEntity>> AETHER_CORE_ENTITY =
            BLOCK_ENTITIES.register("aether_core", () -> BlockEntityType.Builder.of(AetherCoreEntity::new, AETHER_CORE.get()).build(null));
    static final DeferredBlock<LampDisplayBlock> LAMP_DISPLAY = BLOCKS.registerBlock("lamp_display", LampDisplayBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LampDisplayEntity>> LAMP_DISPLAY_ENTITY =
            BLOCK_ENTITIES.register("lamp_display", () -> BlockEntityType.Builder.of(LampDisplayEntity::new, LAMP_DISPLAY.get()).build(null));
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    static final DeferredHolder<SoundEvent, SoundEvent> INTERIOR_FAN =
            SOUNDS.register("interior_fan", SoundEvent::createVariableRangeEvent);
    static final DeferredBlock<Block> CIRCUIT_PANEL = BLOCKS.registerSimpleBlock("circuit_panel",
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL));
    static final DeferredBlock<RotatedPillarBlock> FLOOR_TRACE = BLOCKS.registerBlock("floor_trace", RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F));
    static final DeferredBlock<Block> TRACE_ELBOW = BLOCKS.registerSimpleBlock("trace_elbow",
            BlockBehaviour.Properties.of().strength(2.0F).lightLevel(state -> 15));
    static final DeferredBlock<Block> LOGOUT_PLATE = BLOCKS.registerSimpleBlock("logout_plate",
            BlockBehaviour.Properties.of().strength(2.0F));
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredHolder<EntityType<?>, EntityType<OccupantBody>> BODY = ENTITIES.register("occupant_body",
            () -> EntityType.Builder.<OccupantBody>of(OccupantBody::new, MobCategory.MISC).sized(0.6F, 1.8F)
                    .eyeHeight(1.62F).build(ID + ":occupant_body"));
    static final DeferredBlock<ComputerBlock> COMPUTER = BLOCKS.registerBlock("computer", ComputerBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL));
    static final DeferredBlock<CableBlock> CABLE = BLOCKS.registerBlock("cable", CableBlock::new,
            BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.METAL).isRedstoneConductor((s, l, p) -> false));

    static {
        ITEMS.registerSimpleBlockItem("aether_core", AETHER_CORE);
        ITEMS.registerSimpleBlockItem("computer", COMPUTER);
        ITEMS.registerSimpleBlockItem("cable", CABLE);
    }

    public ComputerUpload(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(BodyInventory::registerTickets);
        // Hide display equipment from NeoForge's default extractable living-entity inventory.
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerEntity(
                Capabilities.ItemHandler.ENTITY, BODY.get(), (body, side) -> EmptyItemHandler.INSTANCE));
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(BODY.get(), Mob.createMobAttributes().build()));
        NeoForge.EVENT_BUS.addListener(BodyInventory::login);
        NeoForge.EVENT_BUS.addListener(BodyInventory::disconnect);
        NeoForge.EVENT_BUS.addListener(BodyInventory::clonePlayer);
        NeoForge.EVENT_BUS.addListener(BodyInventory::respawn);
        NeoForge.EVENT_BUS.addListener(OccupantBody::addZombieTarget);
        NeoForge.EVENT_BUS.addListener(BodyHit::onDamage);
        bus.addListener(ComputerUpload::creativeItems);
        NeoForge.EVENT_BUS.addListener(Interior::protectControls);
        NeoForge.EVENT_BUS.addListener(Visits::useLogout);
        NeoForge.EVENT_BUS.addListener(BaseLamp::leverChanged);
    }

    private static void creativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.acceptAll(AETHER.get().inventoryForms());
        }
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(AETHER_CORE.get());
            event.accept(COMPUTER.get());
            event.accept(CABLE.get());
        }
    }
}
