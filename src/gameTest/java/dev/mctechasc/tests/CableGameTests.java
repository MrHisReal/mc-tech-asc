package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@Mod("mctechasc_tests")
@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class CableGameTests {
    @GameTest(template = "cable_room")
    public static void placeCableFromCreativeTab(GameTestHelper test) {
        var level = test.getLevel();
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), false, level.registryAccess());
        var redstone = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(CreativeModeTabs.REDSTONE_BLOCKS);
        var cableId = ResourceLocation.parse("mctechasc:cable");
        var cable = redstone.getDisplayItems().stream()
                .filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(cableId))
                .findFirst();
        test.assertTrue(cable.isPresent(), "Cable must appear in the Redstone Blocks Creative tab");
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, cable.orElseThrow().copy());
        var pos = new BlockPos(2, 5, 2);
        test.setBlock(pos, Blocks.AIR);
        test.setBlock(pos.below(), Blocks.STONE);
        use(player, test.absolutePos(pos.below()), Direction.UP);
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(test.getBlockState(pos).getBlock()).equals(cableId),
                "The Creative item must place a cable segment");
        test.succeed();
    }

    static void use(ServerPlayer player, BlockPos pos, Direction face) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
        player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    static final BlockPos COMPUTER = new BlockPos(2, 2, 2);
    static final BlockPos ADJACENT_LAMP = COMPUTER.north();

    static Block cable() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mctechasc:cable"));
    }

    static ServerPlayer placeComputer(GameTestHelper test) {
        var computer = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mctechasc:computer"));
        test.setBlock(COMPUTER, computer.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        test.setBlock(ADJACENT_LAMP, Blocks.REDSTONE_LAMP);
        var player = test.makeMockServerPlayerInLevel();
        var screen = test.absolutePos(COMPUTER).west();
        player.teleportTo(screen.getX() + 0.5, screen.getY(), screen.getZ() + 0.5);
        return player;
    }

    static BlockPos roomControl(ServerPlayer player, Block block) {
        BlockPos entry = player.blockPosition();
        return BlockPos.betweenClosedStream(entry.offset(-6, -1, -8), entry.offset(6, 3, 2))
                .filter(pos -> player.serverLevel().getBlockState(pos).is(block))
                .findFirst().orElseThrow().immutable();
    }

    static void flipLeverAndLogOut(GameTestHelper test, ServerPlayer player) {
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
        test.assertTrue(player.serverLevel() != test.getLevel(), "Screen must lead into the computer");
        use(player, roomControl(player, Blocks.LEVER), Direction.WEST);
        use(player, roomControl(player, Blocks.STONE_BUTTON), Direction.EAST);
        test.assertTrue(player.serverLevel() == test.getLevel(), "Log out must return to the base");
    }

    static void assertLamp(GameTestHelper test, BlockPos lamp, boolean expected) {
        test.assertBlockState(lamp, state -> state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT) == expected,
                () -> "Lamp at " + lamp + " should be " + (expected ? "lit" : "dark"));
    }

    @GameTest(template = "cable_room")
    public static void straightRunFollowsLever(GameTestHelper test) {
        checkRun(test, true, COMPUTER.east(4), COMPUTER.east(), COMPUTER.east(2), COMPUTER.east(3));
    }

    @GameTest(template = "cable_room")
    public static void bentRunFollowsLever(GameTestHelper test) {
        var bend = COMPUTER.east(2);
        checkRun(test, true, bend.south().above(), COMPUTER.east(), bend, bend.south());
    }

    @GameTest(template = "cable_room")
    public static void gapLeavesDistantLampDark(GameTestHelper test) {
        checkRun(test, false, COMPUTER.east(4), COMPUTER.east(), COMPUTER.east(3));
    }

    @GameTest(template = "cable_room")
    public static void diagonalContactLeavesDistantLampDark(GameTestHelper test) {
        checkRun(test, false, COMPUTER.east(3).south(), COMPUTER.east(), COMPUTER.east(2).south());
    }

    @GameTest(template = "cable_room")
    public static void sideOfComputerLeavesDistantLampDark(GameTestHelper test) {
        checkRun(test, false, COMPUTER.south(3), COMPUTER.south(), COMPUTER.south(2));
    }

    static void checkRun(GameTestHelper test, boolean connected, BlockPos lamp, BlockPos... segments) {
        var player = placeComputer(test);
        test.setBlock(lamp, Blocks.REDSTONE_LAMP);
        for (var segment : segments) {
            test.setBlock(segment, cable());
        }
        assertLamp(test, ADJACENT_LAMP, false);
        assertLamp(test, lamp, false);
        flipLeverAndLogOut(test, player);
        assertLamp(test, ADJACENT_LAMP, true);
        assertLamp(test, lamp, connected);
        flipLeverAndLogOut(test, player);
        test.runAfterDelay(5, () -> {
            assertLamp(test, ADJACENT_LAMP, false);
            assertLamp(test, lamp, false);
            test.succeed();
        });
    }
}
