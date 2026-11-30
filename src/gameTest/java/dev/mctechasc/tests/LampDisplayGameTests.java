package dev.mctechasc.tests;

import dev.mctechasc.LampDisplayEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.tests.CableTestFixture.*;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class LampDisplayGameTests {
    @GameTest(template = "cable_room")
    public static void returningVisitReplacesOldSignInPlace(GameTestHelper test) {
        var player = placeComputer(test);
        enterRoom(test, player);
        var lever = roomControl(player, Blocks.LEVER);
        var interior = player.serverLevel();
        flipLever(player);
        interior.setBlockAndUpdate(lever.above(), Blocks.DARK_OAK_WALL_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        logOut(test, player);
        enterRoom(test, player);
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(interior.getBlockState(lever.above()).getBlock())
                .toString().equals("mctechasc:lamp_display"), "Expected a recessed display at the old sign position");
        test.assertTrue(interior.getBlockState(lever).getValue(BlockStateProperties.POWERED),
                "Refreshing a saved room must preserve its ON command");
        logOut(test, player);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void wallAndLeverFollowCutAndReroutedCableOnReturn(GameTestHelper test) {
        var player = placeComputer(test);
        test.setBlock(COMPUTER.east(4), Blocks.REDSTONE_LAMP);
        for (int x = 1; x <= 3; x++) {
            test.setBlock(COMPUTER.east(x), cable());
        }
        enterRoom(test, player);
        assertControls(test, player, "Lamp 4 blocks east", false);
        flipLever(player);
        assertControls(test, player, "Lamp 4 blocks east", true);
        logOut(test, player);
        test.setBlock(COMPUTER.east(2), Blocks.AIR);
        assertLamp(test, ADJACENT_LAMP, true);
        enterRoom(test, player);
        assertControls(test, player, "No cabled lamp", true);
        logOut(test, player);

        for (int x = 1; x <= 3; x++) {
            test.setBlock(COMPUTER.east(x).south(), cable());
        }
        enterRoom(test, player);
        assertControls(test, player, "Lamp 4 blocks east", true);
        flipLever(player);
        logOut(test, player);
        test.runAfterDelay(5, () -> {
            assertLamp(test, ADJACENT_LAMP, false);
            assertLamp(test, COMPUTER.east(4), false);
            test.succeed();
        });
    }

    @GameTest(template = "cable_room")
    public static void bentRunDisplayShowsAllThreeWorldOffsets(GameTestHelper test) {
        var player = placeComputer(test);
        var bend = COMPUTER.east(2);
        test.setBlock(COMPUTER.east(), cable());
        test.setBlock(bend, cable());
        test.setBlock(bend.south(), cable());
        test.setBlock(bend.south().above(), Blocks.REDSTONE_LAMP);
        enterRoom(test, player);
        assertControls(test, player, "Lamp 2 east, 1 south, 1 up", false);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void firstVisitToPoweredComputerShowsItsCommandedState(GameTestHelper test) {
        var player = placeComputer(test);
        test.setBlock(COMPUTER, test.getBlockState(COMPUTER).setValue(BlockStateProperties.POWERED, true));
        enterRoom(test, player);
        assertControls(test, player, "No cabled lamp", true);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void occupiedReadoutFollowsCommandEvenWithIndependentlyLitLamp(GameTestHelper test) {
        var player = placeComputer(test);
        var lamp = COMPUTER.east(3);
        test.setBlock(lamp, Blocks.REDSTONE_LAMP);
        test.setBlock(lamp.east(), Blocks.REDSTONE_BLOCK);
        test.setBlock(COMPUTER.east(), cable());
        test.setBlock(COMPUTER.east(2), cable());
        enterRoom(test, player);
        assertLamp(test, lamp, true);
        assertControls(test, player, "Lamp 3 blocks east", false);
        test.setBlock(COMPUTER, test.getBlockState(COMPUTER).setValue(BlockStateProperties.POWERED, true));
        assertControls(test, player, "Lamp 3 blocks east", true);
        test.setBlock(COMPUTER.east(2), Blocks.AIR);
        assertLamp(test, lamp, true);
        assertControls(test, player, "No cabled lamp", true);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void occupiedRoomShowsEditsToTheCableAndEndpoint(GameTestHelper test) {
        var player = placeComputer(test);
        var lamp = COMPUTER.east(4);
        test.setBlock(lamp, Blocks.REDSTONE_LAMP);
        test.setBlock(COMPUTER.east(), cable());
        test.setBlock(COMPUTER.east(3), cable());
        enterRoom(test, player);
        assertControls(test, player, "No cabled lamp", false);
        test.setBlock(COMPUTER.east(2), cable());
        assertControls(test, player, "Lamp 4 blocks east", false);
        test.setBlock(lamp, Blocks.AIR);
        assertControls(test, player, "No cabled lamp", false);
        test.setBlock(lamp, Blocks.REDSTONE_LAMP);
        assertControls(test, player, "Lamp 4 blocks east", false);
        test.setBlock(COMPUTER.east(2), Blocks.AIR);
        assertControls(test, player, "No cabled lamp", false);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void editingSecondPortUpdatesTheOccupiedRoomAndLamp(GameTestHelper test) {
        var player = placeComputer(test);
        var lamp = COMPUTER.east(4);
        test.setBlock(lamp, Blocks.REDSTONE_LAMP);
        for (int x = 1; x <= 3; x++) {
            test.setBlock(COMPUTER.east(x), cable());
        }
        enterRoom(test, player);
        flipLever(player);
        assertLamp(test, lamp, true);
        var second = COMPUTER.east(2).south();
        test.setBlock(second, test.getBlockState(COMPUTER).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BlockStateProperties.POWERED, false));
        assertControls(test, player, "No cabled lamp", true);
        test.runAfterDelay(5, () -> {
            assertLamp(test, lamp, false);
            assertLamp(test, ADJACENT_LAMP, true);
            test.setBlock(second, Blocks.AIR);
            assertControls(test, player, "Lamp 4 blocks east", true);
            assertLamp(test, lamp, true);
            test.succeed();
        });
    }

    @GameTest(template = "cable_room")
    public static void rotatingOccupiedComputerSwitchesItsLiveCablePort(GameTestHelper test) {
        var player = placeComputer(test);
        var eastLamp = COMPUTER.east(3);
        var southLamp = COMPUTER.south(3);
        for (var side : new Direction[] {Direction.EAST, Direction.SOUTH}) {
            test.setBlock(COMPUTER.relative(side, 3), Blocks.REDSTONE_LAMP);
            test.setBlock(COMPUTER.relative(side, 2), cable());
            test.setBlock(COMPUTER.relative(side), cable());
        }
        enterRoom(test, player);
        flipLever(player);
        assertLamp(test, eastLamp, true);
        assertLamp(test, southLamp, false);
        var computer = test.getBlockState(COMPUTER);
        test.setBlock(COMPUTER, computer.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        assertControls(test, player, "Lamp 3 blocks south", true);
        assertLamp(test, southLamp, true);
        test.runAfterDelay(5, () -> {
            assertLamp(test, eastLamp, false);
            test.setBlock(COMPUTER, computer.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            assertControls(test, player, "No cabled lamp", true);
            test.runAfterDelay(5, () -> {
                assertLamp(test, southLamp, false);
                test.setBlock(COMPUTER, computer);
                assertControls(test, player, "Lamp 3 blocks east", true);
                assertLamp(test, eastLamp, true);
                assertLamp(test, ADJACENT_LAMP, true);
                test.succeed();
            });
        });
    }

    private static void assertControls(GameTestHelper test, ServerPlayer player, String endpoint, boolean powered) {
        var interior = player.serverLevel();
        var lever = roomControl(player, Blocks.LEVER);
        test.assertTrue(interior.getBlockState(lever).getValue(BlockStateProperties.POWERED) == powered,
                "Lever should show the computer's commanded state");
        var display = (LampDisplayEntity) interior.getBlockEntity(lever.above());
        test.assertTrue(display != null, "Expected a display above the lever");
        var readout = display.readout();
        test.assertTrue(readout.title().getString().equals("Base lamp"), "Expected the Base lamp heading");
        test.assertTrue(readout.command().getString().equals(powered ? "ON" : "OFF"), "Unexpected command row");
        test.assertTrue(readout.destination().getString().equals(endpoint), "Unexpected destination: " + readout.destination().getString());
    }
}
