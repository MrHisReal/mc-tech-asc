package dev.mctechasc;

import java.util.ArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;

/** The two independent readings shared by the wall and the inspection panel. */
public record LampReadout(boolean powered, @Nullable BlockPos offset) {
    private static final String KEY = "display.mctechasc.";
    private static final ResourceLocation GLYPHS = ResourceLocation.fromNamespaceAndPath(ComputerUpload.ID, "display");

    public boolean connected() {
        return offset != null;
    }

    public Component title() {
        return Component.translatable("block.mctechasc.lamp_display");
    }

    public Component leverLabel() {
        return Component.translatable(KEY + "lever");
    }

    public Component cableLabel() {
        return Component.translatable(KEY + "cable");
    }

    public Component command() {
        return Component.translatable(KEY + (powered ? "on" : "off"));
    }

    public Component destination() {
        if (offset == null) {
            return Component.translatable(KEY + "no_lamp");
        }
        var axes = new ArrayList<Component>(3);
        int total = Math.abs(offset.getX()) + Math.abs(offset.getY()) + Math.abs(offset.getZ());
        for (Direction positive : new Direction[] {Direction.EAST, Direction.SOUTH, Direction.UP}) {
            int delta = positive.getAxis().choose(offset.getX(), offset.getY(), offset.getZ());
            if (delta != 0) {
                int distance = Math.abs(delta);
                Direction direction = delta > 0 ? positive : positive.getOpposite();
                Component name = Component.translatable(KEY + direction.getName());
                if (distance == total) {
                    return Component.translatable(KEY + (distance == 1 ? "lamp_block" : "lamp_blocks"), distance, name);
                }
                axes.add(Component.translatable(KEY + "axis", distance, name));
            }
        }
        return Component.translatable(KEY + "lamp_offset",
                ComponentUtils.formatList(axes, Component.translatable(KEY + "separator")));
    }

    public Component leverGlyph() {
        return glyph(powered ? "\uE000" : "\uE001", 0xDFDFCA);
    }

    public Component cableGlyph() {
        return glyph(connected() ? "\uE002" : "\uE003", connected() ? 0x98E7C5 : 0xFFC17D);
    }

    private static Component glyph(String symbol, int color) {
        return Component.literal(symbol).withStyle(style -> style.withFont(GLYPHS).withColor(color));
    }
}
