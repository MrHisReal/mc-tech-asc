package dev.mctechasc;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class LampDisplayScreen extends Screen {
    private static final int EDGE = 0xFF1D2629;
    private static final int RIM = 0xFFA5AF9F;
    private static final int GRAPHITE = 0xFF373F42;
    private static final int CERAMIC = 0xFFDFDFCA;
    private static final int GLASS = 0xFF102B2A;
    private static final int RECESS = 0xFF273033;
    private static final int LABEL = 0xFFC1C9BC;
    private static final int TEXT = 0xFFF0F0DF;
    private static final int MINT = 0xFF98E7C5;
    private static final int TEXT_X = 40;

    private final LampDisplayEntity display;
    private LampReadout reading;
    private DoneButton done;
    private int left, top, panelWidth, panelHeight;
    private List<FormattedCharSequence> titleLines, leverLines, commandLines, cableLines, destinationLines;

    private LampDisplayScreen(LampDisplayEntity display) {
        super(display.readout().title());
        this.display = display;
    }

    static void open(LampDisplayEntity display) {
        Minecraft.getInstance().setScreen(new LampDisplayScreen(display));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        done = addRenderableWidget(new DoneButton());
        layoutReadout();
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(done);
    }

    private void layoutReadout() {
        reading = display.readout();
        int available = width - 8;
        panelWidth = Math.min(available, Math.max(176, font.width(CommonComponents.GUI_DONE) + 36));
        wrapRows();
        if (panelHeight > height - 8 && panelWidth < available) {
            panelWidth = available;
            wrapRows();
        }
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        done.setWidth(Math.min(panelWidth - 16, Math.max(84, font.width(done.getMessage()) + 20)));
        done.setPosition(left + (panelWidth - done.getWidth()) / 2, top + panelHeight - 27);
    }

    private void wrapRows() {
        int textWidth = panelWidth - TEXT_X - 12;
        titleLines = font.split(getTitle(), panelWidth - 18);
        leverLines = font.split(reading.leverLabel(), textWidth);
        commandLines = font.split(reading.command(), textWidth);
        cableLines = font.split(reading.cableLabel(), textWidth);
        destinationLines = font.split(reading.destination(), textWidth);
        int lines = titleLines.size() + leverLines.size() + commandLines.size() + cableLines.size() + destinationLines.size();
        panelHeight = 112 + (lines - 5) * font.lineHeight;
    }

    @Override
    public void tick() {
        if (minecraft.level == null || minecraft.level != display.getLevel() || display.isRemoved()
                || minecraft.player == null || !minecraft.player.isAlive()
                || !minecraft.player.canInteractWithBlock(display.getBlockPos(), 1.0)) {
            onClose();
        } else if (!display.readout().equals(reading)) {
            layoutReadout();
            triggerImmediateNarration(true);
        }
    }

    @Override
    public Component getNarrationMessage() {
        LampReadout current = display.readout();
        return Component.translatable("display.mctechasc.narration", getTitle(), current.leverLabel(),
                current.command(), current.cableLabel(), current.destination());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        int right = left + panelWidth;
        int bottom = top + panelHeight;
        graphics.fill(left, top, right, bottom, EDGE);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, RIM);
        graphics.fill(left + 2, top + 2, right - 2, bottom - 2, GRAPHITE);
        int headerEnd = top + 21 + (titleLines.size() - 1) * font.lineHeight;
        graphics.fill(left + 5, top + 5, right - 5, headerEnd, CERAMIC);
        drawLines(graphics, titleLines, left + 9, top + 9, EDGE);
        graphics.fill(left + 8, headerEnd + 5, right - 8, bottom - 33, GLASS);
        int y = headerEnd + 9;
        drawGlyph(graphics, reading.leverGlyph(), y + 2);
        y = drawLines(graphics, leverLines, left + TEXT_X, y, LABEL) + 1;
        y = drawLines(graphics, commandLines, left + TEXT_X, y, reading.powered() ? MINT : TEXT) + 3;
        graphics.fill(left + 12, y, right - 12, y + 1, RECESS);
        y += 5;
        drawGlyph(graphics, reading.cableGlyph(), y + 3);
        y = drawLines(graphics, cableLines, left + TEXT_X, y, LABEL) + 1;
        drawLines(graphics, destinationLines, left + TEXT_X, y, TEXT);
    }

    private int drawLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
        for (var line : lines) {
            graphics.drawString(font, line, x, y, color, false);
            y += font.lineHeight;
        }
        return y;
    }

    private void drawGlyph(GuiGraphics graphics, Component glyph, int y) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(left + 12, y, 0);
        pose.scale(2, 2, 1);
        graphics.drawString(font, glyph, 0, 0, TEXT, false);
        pose.popPose();
    }

    private final class DoneButton extends Button {
        DoneButton() {
            super(0, 0, 84, 20, CommonComponents.GUI_DONE, button -> onClose(), DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY(), end = x + getWidth(), bottom = y + getHeight();
            boolean highlight = isHovered() || (isFocused() && minecraft.getLastInputType().isKeyboard());
            graphics.fill(x + 3, y, end - 3, bottom, highlight ? GLASS : RECESS);
            int color = highlight ? MINT : CERAMIC;
            for (int edge : new int[] {x, x + 3, end - 4, end - 1}) {
                graphics.fill(edge, y, edge + 1, bottom, color);
            }
            for (int edge : new int[] {x, end - 7}) {
                graphics.fill(edge, y, edge + 7, y + 1, color);
                graphics.fill(edge, bottom - 1, edge + 7, bottom, color);
            }
            renderString(graphics, font, TEXT);
        }
    }
}
