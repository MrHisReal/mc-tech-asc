package dev.mctechasc.tests;

import java.util.Arrays;
import java.util.stream.Collectors;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.tests.CableGameTests.*;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class LampSignGameTests {
    @GameTest(template = "cable_room")
    public static void signAndLeverFollowCutAndReroutedCableOnReturn(GameTestHelper test) {
        var player = placeComputer(test);
        test.setBlock(COMPUTER.east(4), Blocks.REDSTONE_LAMP);
        for (int x = 1; x <= 3; x++) {
            test.setBlock(COMPUTER.east(x), cable());
        }
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
        assertControls(test, player, "Lamp 4 blocks east", false);
        use(player, roomControl(player, Blocks.LEVER), Direction.WEST);
        use(player, roomControl(player, Blocks.STONE_BUTTON), Direction.EAST);
        test.setBlock(COMPUTER.east(2), Blocks.AIR);
        assertLamp(test, ADJACENT_LAMP, true);
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
        assertControls(test, player, "No cabled lamp", true);
        use(player, roomControl(player, Blocks.STONE_BUTTON), Direction.EAST);

        for (int x = 1; x <= 3; x++) {
            test.setBlock(COMPUTER.east(x).south(), cable());
        }
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
        assertControls(test, player, "Lamp 4 blocks east", true);
        use(player, roomControl(player, Blocks.LEVER), Direction.WEST);
        use(player, roomControl(player, Blocks.STONE_BUTTON), Direction.EAST);
        test.runAfterDelay(5, () -> {
            assertLamp(test, ADJACENT_LAMP, false);
            assertLamp(test, COMPUTER.east(4), false);
            test.succeed();
        });
    }

    @GameTest(template = "cable_room")
    public static void bentRunSignShowsAllThreeWorldOffsets(GameTestHelper test) {
        var player = placeComputer(test);
        var bend = COMPUTER.east(2);
        test.setBlock(COMPUTER.east(), cable());
        test.setBlock(bend, cable());
        test.setBlock(bend.south(), cable());
        test.setBlock(bend.south().above(), Blocks.REDSTONE_LAMP);
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
        assertControls(test, player, "2 east 1 south 1 up", false);
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void firstVisitToPoweredComputerShowsItsCommandedState(GameTestHelper test) {
        var player = placeComputer(test);
        test.setBlock(COMPUTER, test.getBlockState(COMPUTER).setValue(BlockStateProperties.POWERED, true));
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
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
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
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

    private static void assertControls(GameTestHelper test, ServerPlayer player, String endpoint, boolean powered) {
        var interior = player.serverLevel();
        var lever = roomControl(player, Blocks.LEVER);
        test.assertTrue(interior.getBlockState(lever).getValue(BlockStateProperties.POWERED) == powered,
                "Lever should show the computer's commanded state");
        var sign = (SignBlockEntity) interior.getBlockEntity(lever.above());
        test.assertTrue(sign != null, "Expected a sign above the lever");
        String text = Arrays.stream(sign.getFrontText().getMessages(false))
                .map(Component::getString).filter(line -> !line.isBlank()).collect(Collectors.joining(" "));
        test.assertTrue(text.equals("Base lamp " + endpoint), "Unexpected lamp sign: " + text);
    }
}
