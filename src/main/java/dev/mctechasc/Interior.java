package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.event.level.BlockEvent;

final class Interior {
    static BlockPos logoutButton(BlockPos entry) {
        return entry.west();
    }

    static void protectControls(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Visits.INTERIOR
                && RoomDirectory.isControlAt(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    static boolean isControlAt(BlockPos entry, BlockPos pos) {
        return isControlOrSupport(logoutButton(entry), Direction.WEST, pos)
                || isControlOrSupport(BaseLamp.lever(entry), Direction.EAST, pos);
    }

    private static boolean isControlOrSupport(BlockPos control, Direction backing, BlockPos pos) {
        BlockPos support = control.relative(backing);
        return pos.equals(control) || pos.equals(control.above()) || pos.equals(support) || pos.equals(support.above());
    }

    static void build(ServerLevel level, BlockPos entry) {
        for (int x = -2; x <= 5; x++) {
            for (int z = -8; z <= 2; z++) {
                boolean chassis = x == -2 || x == 5 || z == -8 || z == 2 || (x >= 1 && z >= -5);
                level.setBlockAndUpdate(entry.offset(x, -1, z), Blocks.DEEPSLATE_TILES.defaultBlockState());
                for (int y = 0; y < 4; y++) {
                    Block block = chassis ? wallPanel(x, y, z) : Blocks.AIR;
                    level.setBlockAndUpdate(entry.offset(x, y, z), block.defaultBlockState());
                }
                Block ceiling = z % 4 == 0 ? Blocks.POLISHED_BASALT : Blocks.POLISHED_DEEPSLATE;
                level.setBlockAndUpdate(entry.offset(x, 4, z), ceiling.defaultBlockState());
            }
        }

        installRoomSurfaces(level, entry, false);
        level.setBlockAndUpdate(entry.south().above(4), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        level.setBlockAndUpdate(entry.north(6).east(4).above(4), Blocks.OCHRE_FROGLIGHT.defaultBlockState());

        BlockPos button = logoutButton(entry);
        level.setBlockAndUpdate(button, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.WALL)
                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        sign(level, button.above(), Direction.EAST, "Log out");
        BlockPos lever = BaseLamp.lever(entry);
        level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.WALL)
                .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(lever.above(), ComputerUpload.LAMP_DISPLAY.get().defaultBlockState());
    }

    static void upgradeRoomSurfaces(ServerLevel level, BlockPos entry) {
        installRoomSurfaces(level, entry, true);
    }

    private static void installRoomSurfaces(ServerLevel level, BlockPos entry, boolean upgrading) {
        BlockPos floor = entry.below();
        BlockPos bend = floor.north(6);
        var straight = ComputerUpload.FLOOR_TRACE.get().defaultBlockState();
        for (int step = 0; step < 6; step++) {
            surface(level, floor.north(step), straight.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z),
                    Blocks.SMOOTH_QUARTZ, upgrading);
        }
        surface(level, bend, ComputerUpload.TRACE_ELBOW.get().defaultBlockState(), Blocks.SEA_LANTERN, upgrading);
        for (int step = 1; step <= 4; step++) {
            surface(level, bend.east(step), straight.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X),
                    Blocks.SMOOTH_QUARTZ, upgrading);
        }
        surface(level, logoutButton(entry).west(), ComputerUpload.LOGOUT_PLATE.get().defaultBlockState(),
                Blocks.POLISHED_DEEPSLATE, upgrading);
    }

    private static void surface(ServerLevel level, BlockPos pos, BlockState state, Block original, boolean upgrading) {
        if (!upgrading || level.getBlockState(pos).is(original)) {
            level.setBlockAndUpdate(pos, state);
        }
    }

    private static Block wallPanel(int x, int y, int z) {
        if (y == 1 || (y == 2 && (x + z) % 4 == 0)) {
            return ComputerUpload.CIRCUIT_PANEL.get();
        }
        return y == 3 ? Blocks.POLISHED_BASALT : Blocks.POLISHED_DEEPSLATE;
    }

    static void sign(ServerLevel level, BlockPos pos, Direction outward, String text) {
        level.setBlockAndUpdate(pos, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, outward));
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            sign.setText(sign.getFrontText().setMessage(1, Component.literal(text)).setHasGlowingText(true)
                    .setColor(net.minecraft.world.item.DyeColor.WHITE), true);
            sign.setWaxed(true);
            level.sendBlockUpdated(pos, sign.getBlockState(), sign.getBlockState(), 3);
        }
    }
}
