package com.walfyd.justkeys.justkeys.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

public class RadialMenuManager {
    public static final int SEGMENT_NONE = -1;
    public static final int SEGMENT_TOP = 0;
    public static final int SEGMENT_LEFT = 1;
    public static final int SEGMENT_RIGHT = 2;

    private static boolean open = false;
    private static double accumX = 0;
    private static double accumY = 0;
    private static int currentSegment = SEGMENT_NONE;   // куда сейчас указывает мышь
    private static int appliedSegment = SEGMENT_NONE;   // какой своп реально применён к хотбару
    private static int hotbarIndex = 0;                 // слот хотбара, с которым меню было открыто

    private static final double DEAD_ZONE = 16.0;
    private static final double MAX_RADIUS = 55.0;
    private static final double SENSITIVITY_SCALE = 0.55;

    // Снапшот — фиксируется один раз при открытии, рендер всегда берёт данные отсюда
    private static ItemStack snapshotCenter = ItemStack.EMPTY;
    private static ItemStack snapshotTop = ItemStack.EMPTY;
    private static ItemStack snapshotLeft = ItemStack.EMPTY;
    private static ItemStack snapshotRight = ItemStack.EMPTY;

    public static boolean isOpen() { return open; }

    /** Opens the menu. Does nothing (and stays closed) when there is no player to act on. */
    public static void open() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        open = true;
        accumX = 0;
        accumY = 0;
        currentSegment = SEGMENT_NONE;
        appliedSegment = SEGMENT_NONE;

        // Все свопы (и их отмена) идут с одним и тем же слотом хотбара, даже если выбранный слот
        // сменится, пока меню открыто, иначе отмена обменяла бы не ту пару слотов.
        hotbarIndex = client.player.getInventory().getSelectedSlot();
        snapshotCenter = client.player.getInventory().getStack(hotbarIndex).copy();
        snapshotTop = client.player.getInventory().getStack(9 + hotbarIndex).copy();
        snapshotLeft = client.player.getInventory().getStack(18 + hotbarIndex).copy();
        snapshotRight = client.player.getInventory().getStack(27 + hotbarIndex).copy();
    }

    public static void close() {
        open = false;
        accumX = 0;
        accumY = 0;
        currentSegment = SEGMENT_NONE;
        appliedSegment = SEGMENT_NONE; // применённый своп в хотбаре остаётся как есть — это и нужно
    }

    public static void addMouseDelta(double dx, double dy) {
        if (!open) return;
        accumX += dx * SENSITIVITY_SCALE;
        accumY -= dy * SENSITIVITY_SCALE;
        double dist = Math.hypot(accumX, accumY);
        if (dist > MAX_RADIUS) {
            double scale = MAX_RADIUS / dist;
            accumX *= scale;
            accumY *= scale;
        }
        updateSelection();
    }

    /** Segment containing the direction (x, y) (y up): top 30-150°, left 150-270°, right otherwise. */
    public static int segmentAt(double x, double y) {
        double angle = Math.toDegrees(Math.atan2(y, x));
        if (angle < 0) angle += 360;
        if (angle >= 30 && angle < 150) return SEGMENT_TOP;
        if (angle >= 150 && angle < 270) return SEGMENT_LEFT;
        return SEGMENT_RIGHT;
    }

    private static void updateSelection() {
        double dist = Math.hypot(accumX, accumY);
        int newSegment;
        if (dist < DEAD_ZONE) {
            newSegment = SEGMENT_NONE;
        } else {
            newSegment = segmentAt(accumX, accumY);
        }

        currentSegment = newSegment;
        // Если прошлая попытка не удалась, повторяем её при следующем движении мыши.
        if (appliedSegment != currentSegment) {
            applySegment(currentSegment);
        }
    }

    // Переключение "активного" свопа: отменяем старый (повторным свопом), применяем новый.
    // appliedSegment меняется только после реально отправленного обмена, поэтому внутреннее
    // состояние не расходится с инвентарём.
    private static void applySegment(int target) {
        if (target == appliedSegment) return;

        if (appliedSegment != SEGMENT_NONE) {
            if (!performSwap(appliedSegment)) return; // отмена не удалась: состояние не трогаем
            appliedSegment = SEGMENT_NONE;
        }
        if (target != SEGMENT_NONE && performSwap(target)) {
            appliedSegment = target;
        }
    }

    public static int getCurrentSegment() { return currentSegment; }
    public static double getVectorX() { return accumX; }
    public static double getVectorY() { return accumY; }

    public static ItemStack getSnapshotCenter() { return snapshotCenter; }
    public static ItemStack getSnapshotTop() { return snapshotTop; }
    public static ItemStack getSnapshotLeft() { return snapshotLeft; }
    public static ItemStack getSnapshotRight() { return snapshotRight; }

    /** @return true if the swap click was actually sent. */
    private static boolean performSwap(int segment) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.interactionManager == null) return false;
        if (client.player.currentScreenHandler != client.player.playerScreenHandler) return false;

        client.interactionManager.clickSlot(
                client.player.playerScreenHandler.syncId,
                getMainInventorySlotId(segment, hotbarIndex),
                hotbarIndex,
                SlotActionType.SWAP,
                client.player
        );
        return true;
    }

    private static int getMainInventorySlotId(int segment, int hotbarIndex) {
        return switch (segment) {
            case SEGMENT_TOP -> 9 + hotbarIndex;
            case SEGMENT_LEFT -> 18 + hotbarIndex;
            case SEGMENT_RIGHT -> 27 + hotbarIndex;
            default -> 9 + hotbarIndex;
        };
    }
}