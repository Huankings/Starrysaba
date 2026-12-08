package org.aussiebox.starexpress.client.gui.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.aussiebox.starexpress.StarryExpress;
import org.aussiebox.starexpress.client.gui.screen.GuidebookScreen;
import org.jetbrains.annotations.NotNull;

public class GuidebookButtonWidget extends Button {
    private static final int ICON_SIZE = 16;
    private static final int FRAME_SIZE = 30;
    private static final int FRAME_INSET = (FRAME_SIZE - ICON_SIZE) / 2;
    private static final int HIGHLIGHT_COLOR = 0x45E7ACDC;
    private static final ResourceLocation FRAME = StarryExpress.id("gui/guidebook_slot");
    private static final ResourceLocation BOOK = StarryExpress.id("gui/guidebook_book");
    private static final Component OPEN_GUIDEBOOK = Component.translatable("guidebook.tooltip.open");

    public GuidebookButtonWidget(int x, int y) {
        super(x, y, ICON_SIZE, ICON_SIZE, OPEN_GUIDEBOOK,
                button -> Minecraft.getInstance().setScreen(new GuidebookScreen()), DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics context, int mouseX, int mouseY, float delta) {
        int x = this.getX();
        int y = this.getY();

        // 30×30 贴图从点击区向外延伸 7 像素。书图标和高亮共用中心的 16×16 内格。
        context.blitSprite(FRAME, x - FRAME_INSET, y - FRAME_INSET, FRAME_SIZE, FRAME_SIZE);
        if (this.active && this.isHoveredOrFocused()) {
            context.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, HIGHLIGHT_COLOR);
        }
        context.blitSprite(BOOK, x, y, ICON_SIZE, ICON_SIZE);

        if (this.isHovered()) {
            var font = Minecraft.getInstance().font;
            context.renderTooltip(font, OPEN_GUIDEBOOK, font.width(OPEN_GUIDEBOOK) / 2 - 10, y + ICON_SIZE);
        }
    }
}
