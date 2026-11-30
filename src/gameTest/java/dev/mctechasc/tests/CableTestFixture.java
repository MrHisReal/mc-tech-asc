package dev.mctechasc.tests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class CableTestFixture {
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

    static void enterRoom(GameTestHelper test, ServerPlayer player) {
        use(player, test.absolutePos(COMPUTER), Direction.WEST);
        test.assertTrue(player.serverLevel() != test.getLevel(), "Screen must lead into the computer");
    }

    static void flipLever(ServerPlayer player) {
        use(player, roomControl(player, Blocks.LEVER), Direction.WEST);
    }

    static void logOut(GameTestHelper test, ServerPlayer player) {
        use(player, roomControl(player, Blocks.STONE_BUTTON), Direction.EAST);
        test.assertTrue(player.serverLevel() == test.getLevel(), "Log out must return to the base");
    }

    static void flipLeverAndLogOut(GameTestHelper test, ServerPlayer player) {
        enterRoom(test, player);
        flipLever(player);
        logOut(test, player);
    }

    static void assertLamp(GameTestHelper test, BlockPos lamp, boolean expected) {
        test.assertBlockState(lamp, state -> state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT) == expected,
                () -> "Lamp at " + lamp + " should be " + (expected ? "lit" : "dark"));
    }
}
