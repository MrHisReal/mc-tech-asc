package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.mctechasc.tests.CableTestFixture.*;

@GameTestHolder("mctechasc_tests")
@PrefixGameTestTemplate(false)
public class RoomTraceGameTests {
    @GameTest(template = "cable_room")
    public static void floorLeadsFromEntranceAroundLitElbowToLeverAndBack(GameTestHelper test) {
        var player = placeComputer(test);
        var origin = player.position();
        player.setYRot(71);
        player.setXRot(-12);
        enterRoom(test, player);
        var entry = player.blockPosition();
        var room = player.serverLevel();
        var bend = entry.below().north(6);
        for (int step = 0; step < 6; step++) {
            assertStraight(test, room, entry.below().north(step), Direction.Axis.Z);
        }
        test.assertTrue(room.getBlockState(bend).is(block("trace_elbow"))
                && room.getBlockState(bend).getLightEmission(room, bend) == 15, "Expected a lit elbow at the turn");
        for (int step = 1; step <= 4; step++) {
            assertStraight(test, room, bend.east(step), Direction.Axis.X);
        }
        test.assertTrue(room.getBlockState(bend.east(4).above(2)).is(Blocks.LEVER), "Expected the wall lever");
        test.assertTrue(room.getBlockState(bend.east(4).above(5)).is(Blocks.OCHRE_FROGLIGHT), "Expected task light");
        test.assertTrue(room.getBlockState(entry.west(2)).is(block("logout_plate")), "Expected mounted exit button");
        logOut(test, player);
        test.assertTrue(player.position().equals(origin) && player.getYRot() == 71 && player.getXRot() == -12,
                "Log out should restore position and facing");
        test.succeed();
    }

    private static void assertStraight(GameTestHelper test, ServerLevel room, BlockPos pos, Direction.Axis axis) {
        var tile = room.getBlockState(pos);
        test.assertTrue(tile.is(block("floor_trace")) && tile.getValue(BlockStateProperties.AXIS) == axis,
                "Expected a " + axis + " trace tile at " + pos);
    }

    @GameTest(template = "cable_room")
    public static void reenteringUpgradesAnExistingRoomInPlace(GameTestHelper test) {
        var player = placeComputer(test);
        enterRoom(test, player);
        var entry = player.blockPosition();
        var room = player.serverLevel();
        var lever = roomControl(player, Blocks.LEVER);
        var leverSupport = room.getBlockState(lever.east());
        flipLever(player);
        logOut(test, player);
        restoreLegacyRoom(test, room, entry);
        room.setBlockAndUpdate(entry.below().north(), Blocks.BRICKS.defaultBlockState());
        room.setBlockAndUpdate(entry.south(), Blocks.GOLD_BLOCK.defaultBlockState());
        enterRoom(test, player);
        test.assertTrue(player.blockPosition().equals(entry), "Expected the same saved room");
        assertStraight(test, room, entry.below().north(2), Direction.Axis.Z);
        assertStraight(test, room, entry.below().north(6).east(3), Direction.Axis.X);
        test.assertTrue(room.getBlockState(entry.below().north(6)).is(block("trace_elbow")), "Expected lit elbow");
        test.assertTrue(room.getBlockState(entry.west(2)).is(block("logout_plate")), "Expected mounted exit button");
        test.assertTrue(room.getBlockState(lever).getValue(BlockStateProperties.POWERED)
                && room.getBlockState(lever.east()).equals(leverSupport), "Expected the powered lever on its support");
        test.assertTrue(room.getBlockState(entry.south()).is(Blocks.GOLD_BLOCK), "Expected the visitor's block");
        test.assertTrue(room.getBlockState(entry.below().north()).is(Blocks.BRICKS), "Expected the visitor's floor");
        room.setBlockAndUpdate(entry.below(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        logOut(test, player);
        enterRoom(test, player);
        test.assertTrue(room.getBlockState(entry.below()).is(Blocks.SMOOTH_QUARTZ), "Migration should run once");
        logOut(test, player);
        test.succeed();
    }

    private static void restoreLegacyRoom(GameTestHelper test, ServerLevel room, BlockPos entry) {
        LegacyRoomSave.load(room, test.getLevel(), test.absolutePos(COMPUTER), entry);
        var floor = entry.below();
        var bend = floor.north(6);
        for (int step = 0; step < 6; step++) {
            room.setBlockAndUpdate(floor.north(step), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        for (int step = 1; step <= 4; step++) {
            room.setBlockAndUpdate(bend.east(step), Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        room.setBlockAndUpdate(bend, Blocks.SEA_LANTERN.defaultBlockState());
        room.setBlockAndUpdate(entry.west(2), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
    }

    @GameTest(template = "cable_room")
    public static void loggingInDuringAnOldVisitPreservesBothEndsOfTheVisit(GameTestHelper test) {
        var player = placeComputer(test);
        var origin = player.position();
        player.setYRot(-85);
        player.setXRot(27);
        enterRoom(test, player);
        var room = player.serverLevel();
        var entry = player.blockPosition();
        flipLever(player);
        restoreLegacyRoom(test, room, entry);
        player.teleportTo(player.getX(), player.getY(), player.getZ() - 3);
        var resumed = player.position();
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
        test.assertTrue(player.position().equals(resumed), "Expected to resume at the visitor's saved position");
        assertStraight(test, room, entry.below(), Direction.Axis.Z);
        test.assertTrue(room.getBlockState(entry.west(2)).is(block("logout_plate")), "Expected mounted exit button");
        test.assertTrue(room.getBlockState(roomControl(player, Blocks.LEVER)).getValue(BlockStateProperties.POWERED),
                "Expected the restored lever command");
        use(player, entry.west(), Direction.EAST);
        test.assertTrue(player.serverLevel() == test.getLevel() && player.position().equals(origin)
                && player.getYRot() == -85 && player.getXRot() == 27,
                "Expected the original return position and facing");
        test.succeed();
    }

    @GameTest(template = "cable_room")
    public static void visitorCanKeepQuartzOnTheTraceThroughLoginAndReentry(GameTestHelper test) {
        var player = placeComputer(test);
        enterRoom(test, player);
        var floor = player.blockPosition().below();
        var room = player.serverLevel();
        room.setBlockAndUpdate(floor, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
        test.assertTrue(room.getBlockState(floor).is(Blocks.SMOOTH_QUARTZ), "Login should preserve the visitor's quartz");
        logOut(test, player);
        enterRoom(test, player);
        test.assertTrue(room.getBlockState(floor).is(Blocks.SMOOTH_QUARTZ), "Reentry should preserve the visitor's quartz");
        test.succeed();
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mctechasc", name));
    }
}
