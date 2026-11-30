package dev.mctechasc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ComputerUpload.ID, value = Dist.CLIENT)
final class LampDisplayRenderer implements BlockEntityRenderer<LampDisplayEntity> {
    private static final int WIDTH = 96;
    private static final int TEXT_X = 15;
    private static final int CERAMIC = 0xFFDFDFCA;
    private final Font font;

    LampDisplayRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @SubscribeEvent
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ComputerUpload.LAMP_DISPLAY_ENTITY.get(), LampDisplayRenderer::new);
    }

    @Override
    public void render(LampDisplayEntity display, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        LampReadout reading = display.readout();
        var title = font.split(reading.title(), WIDTH);
        var lever = font.split(reading.leverLabel().copy().append(" ").append(reading.command()), WIDTH - TEXT_X);
        var cable = font.split(reading.cableLabel(), WIDTH - TEXT_X);
        var destination = font.split(reading.destination(), WIDTH - TEXT_X);
        int height = (title.size() + lever.size() + cable.size() + destination.size()) * font.lineHeight + 8;
        float scale = Math.min(0.82F / WIDTH, 0.68F / height);

        pose.pushPose();
        // The glass is one model unit behind the west-facing frame.
        pose.translate(14.0F / 16 - 0.002F, 0.5F + height * scale / 2, 0.5F - WIDTH * scale / 2);
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.scale(scale, -scale, scale);
        int y = drawLines(title, 0, 0, pose, buffers) + 4;
        drawGlyph(reading.leverGlyph(), y, pose, buffers);
        y = drawLines(lever, TEXT_X, y, pose, buffers) + 4;
        drawGlyph(reading.cableGlyph(), y, pose, buffers);
        y = drawLines(cable, TEXT_X, y, pose, buffers);
        drawLines(destination, TEXT_X, y, pose, buffers);
        pose.popPose();
    }

    private int drawLines(List<FormattedCharSequence> lines, int x, int y, PoseStack pose, MultiBufferSource buffers) {
        for (var line : lines) {
            font.drawInBatch(line, x, y, CERAMIC, false, pose.last().pose(), buffers,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            y += font.lineHeight;
        }
        return y;
    }

    private void drawGlyph(Component glyph, int y, PoseStack pose, MultiBufferSource buffers) {
        font.drawInBatch(glyph, 0, y, -1, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }
}
