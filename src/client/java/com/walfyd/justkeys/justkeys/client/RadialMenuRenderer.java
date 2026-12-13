package com.walfyd.justkeys.justkeys.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public class RadialMenuRenderer {
    private static final int OUTER_RADIUS = 55;
    private static final int INNER_RADIUS = 26; // радиус центрального кружка

    private static final int COLOR_SECTOR = 0x99202020;
    private static final int COLOR_SECTOR_HOVER = 0xCCFFD54A;
    private static final int COLOR_CENTER = 0xAA1A1A1A;
    private static final int COLOR_CENTER_BORDER = 0xFFFFD54A;
    private static final int COLOR_DIVIDER = 0xFF000000;
    private static final int COLOR_POINTER = 0xFFFFFFFF;

    private static final double[] BOUNDARY_ANGLES = {30, 150, 270}; // границы между секторами

    public static void render(GuiGraphicsExtractor context) {
        if (!RadialMenuManager.isOpen()) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        int cx = context.guiWidth() / 2;
        int cy = context.guiHeight() / 2;

        int selected = RadialMenuManager.getCurrentSegment();

        drawRing(context, cx, cy, selected);
        drawDividers(context, cx, cy);
        drawCenterDisk(context, cx, cy);
        drawIcons(context, cx, cy, client, selected);

        int pointerX = cx + (int) RadialMenuManager.getVectorX();
        int pointerY = cy - (int) RadialMenuManager.getVectorY();
        context.fill(pointerX - 2, pointerY - 2, pointerX + 2, pointerY + 2, COLOR_POINTER);
    }

    // Кольцо из 3 секторов, построчно (scanline) — даёт идеально гладкий круг
    private static void drawRing(GuiGraphicsExtractor context, int cx, int cy, int selected) {
        for (int sy = -OUTER_RADIUS; sy <= OUTER_RADIUS; sy++) {
            int rowY = cy + sy;
            double my = -sy;

            int runStartX = Integer.MIN_VALUE;
            int runColor = 0;

            for (int sx = -OUTER_RADIUS; sx <= OUTER_RADIUS; sx++) {
                double dist = Math.hypot(sx, my);
                int color = 0;
                if (dist <= OUTER_RADIUS && dist >= INNER_RADIUS) {
                    int segment = RadialMenuManager.segmentAt(sx, my);
                    color = (segment == selected) ? COLOR_SECTOR_HOVER : COLOR_SECTOR;
                }

                if (color != runColor) {
                    if (runColor != 0) {
                        context.fill(cx + runStartX, rowY, cx + sx, rowY + 1, runColor);
                    }
                    runStartX = sx;
                    runColor = color;
                }
            }
            if (runColor != 0) {
                context.fill(cx + runStartX, rowY, cx + OUTER_RADIUS + 1, rowY + 1, runColor);
            }
        }
    }

    // Тонкие тёмные линии-разрезы между секторами
    private static void drawDividers(GuiGraphicsExtractor context, int cx, int cy) {
        for (double angleDeg : BOUNDARY_ANGLES) {
            double rad = Math.toRadians(angleDeg);
            double dx = Math.cos(rad);
            double dy = Math.sin(rad);
            for (int r = INNER_RADIUS; r <= OUTER_RADIUS; r++) {
                int px = cx + (int) (dx * r);
                int py = cy - (int) (dy * r);
                context.fill(px - 1, py - 1, px + 1, py + 1, COLOR_DIVIDER);
            }
        }
    }

    // Центральный кружок (сплошной диск)
    private static void drawCenterDisk(GuiGraphicsExtractor context, int cx, int cy) {
        for (int sy = -INNER_RADIUS; sy <= INNER_RADIUS; sy++) {
            int rowY = cy + sy;
            double halfWidth = Math.sqrt(Math.max(0, INNER_RADIUS * INNER_RADIUS - sy * sy));
            int xStart = cx - (int) halfWidth;
            int xEnd = cx + (int) halfWidth;
            context.fill(xStart, rowY, xEnd, rowY + 1, COLOR_CENTER);
        }
        // Обводка центра
        for (int sy = -INNER_RADIUS; sy <= INNER_RADIUS; sy++) {
            double halfWidth = Math.sqrt(Math.max(0, INNER_RADIUS * INNER_RADIUS - sy * sy));
            int rowY = cy + sy;
            int xL = cx - (int) halfWidth;
            int xR = cx + (int) halfWidth;
            context.fill(xL - 1, rowY, xL + 1, rowY + 1, COLOR_CENTER_BORDER);
            context.fill(xR - 1, rowY, xR + 1, rowY + 1, COLOR_CENTER_BORDER);
        }
    }

    private static void drawIcons(GuiGraphicsExtractor context, int cx, int cy, Minecraft client, int selected) {
        ItemStack centerStack = RadialMenuManager.getSnapshotCenter();
        ItemStack topStack = RadialMenuManager.getSnapshotTop();
        ItemStack leftStack = RadialMenuManager.getSnapshotLeft();
        ItemStack rightStack = RadialMenuManager.getSnapshotRight();

        int midRadius = (INNER_RADIUS + OUTER_RADIUS) / 2;

        context.item(centerStack, cx - 8, cy - 8);

        drawIconAtAngle(context, cx, cy, midRadius, 90, topStack);
        drawIconAtAngle(context, cx, cy, midRadius, 210, leftStack);
        drawIconAtAngle(context, cx, cy, midRadius, 330, rightStack);
    }

    private static void drawIconAtAngle(GuiGraphicsExtractor context, int cx, int cy, int radius, double angleDeg, ItemStack stack) {
        double rad = Math.toRadians(angleDeg);
        int x = cx + (int) (Math.cos(rad) * radius) - 8;
        int y = cy - (int) (Math.sin(rad) * radius) - 8;
        context.item(stack, x, y);
    }
}