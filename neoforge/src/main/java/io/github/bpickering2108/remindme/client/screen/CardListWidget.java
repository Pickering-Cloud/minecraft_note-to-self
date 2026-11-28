package io.github.bpickering2108.remindme.client.screen;

import io.github.bpickering2108.remindme.client.Guard;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A scrolling column of cards. Text is wrapped once when the cards or the width change, not every
 * frame, and only cards inside the visible area are drawn.
 */
final class CardListWidget extends AbstractScrollWidget {

    private static final int CARD_GAP = 6;
    private static final int CARD_PADDING = 5;
    private static final int BAR_WIDTH = 2;
    private static final int PARAGRAPH_GAP = 3;
    private static final int TEXT_COLOUR = 0xFFE0E0E0;
    private static final int CARD_BACKGROUND = 0x60000000;

    private final Font font;
    private final List<Laid> laid = new ArrayList<>();
    private int innerHeight;

    /** A card with its text already wrapped to the current width. */
    private record Laid(CardView card, List<FormattedCharSequence> titleLines,
            List<List<FormattedCharSequence>> paragraphs, int top, int height) {
    }

    CardListWidget(Font font, int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
        this.font = font;
    }

    void setCards(List<CardView> cards) {
        laid.clear();
        int textWidth = Math.max(10, width - totalInnerPadding() - BAR_WIDTH - 2 * CARD_PADDING);
        int y = 0;
        for (CardView card : cards) {
            List<FormattedCharSequence> titleLines = font.split(card.title(), textWidth);
            List<List<FormattedCharSequence>> paragraphs = new ArrayList<>();
            int height = 2 * CARD_PADDING + titleLines.size() * font.lineHeight;
            for (Component paragraph : card.paragraphs()) {
                List<FormattedCharSequence> lines = font.split(paragraph, textWidth);
                paragraphs.add(lines);
                height += PARAGRAPH_GAP + lines.size() * font.lineHeight;
            }
            laid.add(new Laid(card, titleLines, paragraphs, y, height));
            y += height + CARD_GAP;
        }
        innerHeight = Math.max(0, y - CARD_GAP);
        setScrollAmount(scrollAmount());
    }

    @Override
    protected int getInnerHeight() {
        return innerHeight;
    }

    @Override
    protected double scrollRate() {
        return font.lineHeight * 2.0;
    }

    @Override
    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            int left = getX() + innerPadding();
            int right = getX() + width - innerPadding();
            int originY = getY() + innerPadding();
            for (Laid card : laid) {
                int top = originY + card.top();
                if (!withinContentAreaTopBottom(top, top + card.height())) {
                    continue;
                }
                renderCard(graphics, card, left, right, top);
            }
        } catch (RuntimeException | LinkageError e) {
            // Drawing errors would otherwise crash the game.
            Guard.report("drawing CardListWidget", e);
        }
    }

    private void renderCard(GuiGraphics graphics, Laid card, int left, int right, int top) {
        graphics.fill(left, top, right, top + card.height(), CARD_BACKGROUND);
        graphics.fill(left, top, left + BAR_WIDTH, top + card.height(), card.card().accent());
        int x = left + BAR_WIDTH + CARD_PADDING;
        int y = top + CARD_PADDING;
        for (FormattedCharSequence line : card.titleLines()) {
            graphics.drawString(font, line, x, y, card.card().accent());
            y += font.lineHeight;
        }
        for (List<FormattedCharSequence> paragraph : card.paragraphs()) {
            y += PARAGRAPH_GAP;
            for (FormattedCharSequence line : paragraph) {
                graphics.drawString(font, line, x, y, TEXT_COLOUR);
                y += font.lineHeight;
            }
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
