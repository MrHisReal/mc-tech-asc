package dev.mctechasc;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ComputerUpload.ID)
public class ComputerUpload {
    public static final String ID = "mctechasc";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredBlock<ComputerBlock> COMPUTER = BLOCKS.registerBlock("computer", ComputerBlock::new,
            BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL));

    static {
        ITEMS.registerSimpleBlockItem("computer", COMPUTER);
    }

    public ComputerUpload(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(ComputerUpload::creativeItems);
        NeoForge.EVENT_BUS.addListener(Visits::useLogout);
        NeoForge.EVENT_BUS.addListener(BaseLamp::leverChanged);
    }

    private static void creativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(COMPUTER.get());
        }
    }
}
