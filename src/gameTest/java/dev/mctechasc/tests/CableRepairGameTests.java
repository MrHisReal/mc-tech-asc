package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.tests.CableTestFixture.*;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class CableRepairGameTests {
    private static final BlockPos DISTANT_LAMP = COMPUTER.east(4);

    private static ServerPlayer placeRun(GameTestHelper test) {
        var player = placeComputer(test);
        player.setGameMode(GameType.CREATIVE);
        for (int offset = 1; offset <= 3; offset++) {
            test.setBlock(COMPUTER.east(offset), cable());
        }
        test.setBlock(DISTANT_LAMP, Blocks.REDSTONE_LAMP);
        return player;
    }

    @GameTest(template = "cable_room")
    public static void cuttingMiddleDisconnectsOnlyDistantLamp(GameTestHelper test) {
        checkCut(test, COMPUTER.east(2));
    }

    @GameTest(template = "cable_room")
    public static void cuttingComputerEndDisconnectsOnlyDistantLamp(GameTestHelper test) {
        checkCut(test, COMPUTER.east());
    }

    @GameTest(template = "cable_room")
    public static void cuttingLampEndDisconnectsOnlyDistantLamp(GameTestHelper test) {
        checkCut(test, COMPUTER.east(3));
    }

    private static void checkCut(GameTestHelper test, BlockPos segment) {
        var player = placeRun(test);
        flipLeverAndLogOut(test, player);
        assertLamp(test, DISTANT_LAMP, true);
        player.gameMode.destroyBlock(test.absolutePos(segment));
        assertLamp(test, DISTANT_LAMP, true);
        test.runAfterDelay(5, () -> {
            assertLamp(test, DISTANT_LAMP, false);
            assertLamp(test, ADJACENT_LAMP, true);
            enterRoom(test, player);
            var lever = player.serverLevel().getBlockState(roomControl(player, Blocks.LEVER));
            test.assertTrue(lever.getValue(BlockStateProperties.POWERED), "Lever must stay on after the cut");
            logOut(test, player);
            test.succeed();
        });
    }

    @GameTest(template = "cable_room")
    public static void repairingGapRestoresPowerImmediately(GameTestHelper test) {
        var player = placeRun(test);
        var gap = COMPUTER.east(2);
        flipLeverAndLogOut(test, player);
        player.gameMode.destroyBlock(test.absolutePos(gap));
        test.runAfterDelay(5, () -> {
            assertLamp(test, DISTANT_LAMP, false);
            replaceCable(test, player, gap);
            assertLamp(test, DISTANT_LAMP, true);
            test.succeed();
        });
    }

    private static void replaceCable(GameTestHelper test, ServerPlayer player, BlockPos gap) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cable()));
        use(player, test.absolutePos(gap.west()), Direction.EAST);
        test.assertBlockPresent(cable(), gap);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    @GameTest(template = "cable_room")
    public static void repairingGapWhileOffLeavesLampDark(GameTestHelper test) {
        var player = placeRun(test);
        var gap = COMPUTER.east(2);
        player.gameMode.destroyBlock(test.absolutePos(gap));
        test.assertBlockPresent(Blocks.AIR, gap);
        replaceCable(test, player, gap);
        assertLamp(test, DISTANT_LAMP, false);
        flipLeverAndLogOut(test, player);
        assertLamp(test, DISTANT_LAMP, true);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void independentRedstoneKeepsLampLitAfterCut(GameTestHelper test) {
        var player = placeRun(test);
        var power = DISTANT_LAMP.south();
        flipLeverAndLogOut(test, player);
        test.setBlock(power, Blocks.REDSTONE_BLOCK);
        player.gameMode.destroyBlock(test.absolutePos(COMPUTER.east(2)));
        test.runAfterDelay(5, () -> {
            assertLamp(test, DISTANT_LAMP, true);
            player.gameMode.destroyBlock(test.absolutePos(power));
            test.runAfterDelay(5, () -> {
                assertLamp(test, DISTANT_LAMP, false);
                test.succeed();
            });
        });
    }

    @GameTest(template = "cable_room")
    public static void removingPoweredComputerWithdrawsDistantPower(GameTestHelper test) {
        var player = placeRun(test);
        flipLeverAndLogOut(test, player);
        assertLamp(test, DISTANT_LAMP, true);
        player.gameMode.destroyBlock(test.absolutePos(COMPUTER));
        test.runAfterDelay(5, () -> {
            assertLamp(test, DISTANT_LAMP, false);
            assertLamp(test, ADJACENT_LAMP, true);
            test.succeed();
        });
    }

    @GameTest(template = "cable_room")
    public static void placingLampOnPoweredCableLightsItImmediately(GameTestHelper test) {
        var player = placeRun(test);
        flipLeverAndLogOut(test, player);
        player.gameMode.destroyBlock(test.absolutePos(DISTANT_LAMP));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.REDSTONE_LAMP));
        use(player, test.absolutePos(DISTANT_LAMP.west()), Direction.EAST);
        assertLamp(test, DISTANT_LAMP, true);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void reconnectedCableTakesControlOfRetainedLamp(GameTestHelper test) {
        var player = placeRun(test);
        flipLeverAndLogOut(test, player);
        var gap = COMPUTER.east(2);
        player.gameMode.destroyBlock(test.absolutePos(gap));
        var oldComputer = DISTANT_LAMP.south();
        test.setBlock(oldComputer, test.getBlockState(COMPUTER));
        player.gameMode.destroyBlock(test.absolutePos(oldComputer));
        test.runAfterDelay(5, () -> {
            assertLamp(test, DISTANT_LAMP, true);
            replaceCable(test, player, gap);
            flipLeverAndLogOut(test, player);
            assertLamp(test, DISTANT_LAMP, true);
            test.runAfterDelay(5, () -> {
                assertLamp(test, DISTANT_LAMP, false);
                test.succeed();
            });
        });
    }
}
