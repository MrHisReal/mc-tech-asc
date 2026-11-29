package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;

final class Interior {
    static BlockPos logoutButton(BlockPos entry) {
        return entry.west();
    }

    static void build(ServerLevel level, BlockPos entry) {
        for (int x = -2; x <= 3; x++) {
            for (int z = -4; z <= 2; z++) {
                level.setBlockAndUpdate(entry.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(entry.offset(x, 3, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                if (x == -2 || x == 3 || z == -4 || z == 2) {
                    for (int y = 0; y < 3; y++) {
                        level.setBlockAndUpdate(entry.offset(x, y, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                    }
                }
            }
        }
        level.setBlockAndUpdate(entry.above(3), Blocks.SEA_LANTERN.defaultBlockState());
        BlockPos button = logoutButton(entry);
        level.setBlockAndUpdate(button, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.WALL)
                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        sign(level, button.above(), Direction.EAST, "Log out");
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
