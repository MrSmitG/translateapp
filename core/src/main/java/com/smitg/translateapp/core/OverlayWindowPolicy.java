package com.smitg.translateapp.core;

/**
 * Policy for WindowManager overlay flags and attach rules.
 *
 * The "app keeps stopping" dialog for overlay translators is usually one of:
 * <ul>
 *   <li>{@code IllegalArgumentException} on Android 15+ when
 *       {@code FLAG_LAYOUT_NO_LIMITS} or {@code FLAG_LAYOUT_IN_SCREEN} is used
 *       with {@code TYPE_APPLICATION_OVERLAY}</li>
 *   <li>{@code WindowManager.BadTokenException} when the overlay is attached
 *       without {@code SYSTEM_ALERT_WINDOW} ({@code Settings.canDrawOverlays()})</li>
 *   <li>{@code ForegroundServiceDidNotStartInTimeException} when
 *       {@code startForeground()} is delayed after {@code startForegroundService()}</li>
 *   <li>{@code MissingForegroundServiceTypeException} on Android 14+ when the
 *       overlay service is missing {@code foregroundServiceType="specialUse"}</li>
 * </ul>
 */
public final class OverlayWindowPolicy {

    /** Android 15 (Vanilla Ice Cream). */
    public static final int API_VANILLA_ICE_CREAM = 35;

    /** Android 14 (Upside Down Cake) — FGS types become mandatory. */
    public static final int API_UPSIDE_DOWN_CAKE = 34;

    private OverlayWindowPolicy() {}

    /**
     * {@code WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS} (0x00000200)
     * is rejected for {@code TYPE_APPLICATION_OVERLAY} starting at API 35.
     */
    public static boolean allowsLayoutNoLimits(int apiLevel) {
        return apiLevel < API_VANILLA_ICE_CREAM;
    }

    /**
     * {@code WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN} (0x00000100)
     * is rejected for {@code TYPE_APPLICATION_OVERLAY} starting at API 35.
     */
    public static boolean allowsLayoutInScreen(int apiLevel) {
        return apiLevel < API_VANILLA_ICE_CREAM;
    }

    /**
     * Safe overlay flags for a floating bubble. Always includes
     * {@code FLAG_NOT_FOCUSABLE} (0x00000008) and {@code FLAG_NOT_TOUCH_MODAL}
     * (0x00000020). Layout-extend flags are omitted on API 35+ so {@code addView}
     * does not throw {@code IllegalArgumentException}.
     */
    public static int overlayFlags(int apiLevel) {
        final int FLAG_NOT_FOCUSABLE = 0x00000008;
        final int FLAG_NOT_TOUCH_MODAL = 0x00000020;
        final int FLAG_LAYOUT_IN_SCREEN = 0x00000100;
        final int FLAG_LAYOUT_NO_LIMITS = 0x00000200;

        int flags = FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL;
        if (allowsLayoutInScreen(apiLevel)) {
            flags |= FLAG_LAYOUT_IN_SCREEN;
        }
        if (allowsLayoutNoLimits(apiLevel)) {
            flags |= FLAG_LAYOUT_NO_LIMITS;
        }
        return flags;
    }

    /** Never attach an overlay window without the draw-over-apps permission. */
    public static boolean canAttachOverlay(boolean canDrawOverlays) {
        return canDrawOverlays;
    }

    /** Android 14+ requires an explicit foreground service type. */
    public static boolean requiresForegroundServiceType(int apiLevel) {
        return apiLevel >= API_UPSIDE_DOWN_CAKE;
    }
}
