package com.smitg.translateapp.core;

/**
 * Policy for WindowManager overlay flags and attach order.
 *
 * Phone "app keeps stopping" crashes for overlay translators:
 * <ul>
 *   <li>{@code ForegroundServiceStartNotAllowedException} on Android 15+ when
 *       {@code startForeground()} runs before a visible {@code TYPE_APPLICATION_OVERLAY}
 *       window exists (SYSTEM_ALERT_WINDOW exemption was narrowed)</li>
 *   <li>{@code IllegalArgumentException} on Android 15+/OEM builds when
 *       {@code FLAG_LAYOUT_NO_LIMITS} or {@code FLAG_LAYOUT_IN_SCREEN} is used
 *       with {@code TYPE_APPLICATION_OVERLAY}</li>
 *   <li>{@code WindowManager.BadTokenException} when the overlay is attached
 *       without {@code Settings.canDrawOverlays()}</li>
 *   <li>{@code InflateException} when a Material layout is inflated from a Service</li>
 * </ul>
 */
public final class OverlayWindowPolicy {

    /** Android 15 (Vanilla Ice Cream). */
    public static final int API_VANILLA_ICE_CREAM = 35;

    /** Android 14 (Upside Down Cake) — FGS types become mandatory. */
    public static final int API_UPSIDE_DOWN_CAKE = 34;

    private OverlayWindowPolicy() {}

    /**
     * {@code FLAG_LAYOUT_NO_LIMITS} is rejected for overlay windows on API 35+.
     * Some OEM Android 14 builds backport the ban, so {@link #overlayFlags(int)}
     * never sets this bit.
     */
    public static boolean allowsLayoutNoLimits(int apiLevel) {
        return apiLevel < API_VANILLA_ICE_CREAM;
    }

    /** {@code FLAG_LAYOUT_IN_SCREEN} is rejected for overlay windows on API 35+. */
    public static boolean allowsLayoutInScreen(int apiLevel) {
        return apiLevel < API_VANILLA_ICE_CREAM;
    }

    /**
     * Safe collapsed-bubble flags: {@code FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL}.
     * Layout-extend flags are never included — OEM Android 15/16 kills the process
     * with {@code IllegalArgumentException} on {@code addView}.
     */
    public static int overlayFlags(int apiLevel) {
        final int FLAG_NOT_FOCUSABLE = 0x00000008;
        final int FLAG_NOT_TOUCH_MODAL = 0x00000020;
        return FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL;
    }

    /** Expanded panel needs IME focus; still not modal. */
    public static int overlayFlagsFocusable(int apiLevel) {
        final int FLAG_NOT_TOUCH_MODAL = 0x00000020;
        return FLAG_NOT_TOUCH_MODAL;
    }

    /**
     * Android 15+ apps that hold {@code SYSTEM_ALERT_WINDOW} must show a visible
     * overlay window before promoting a service to the foreground.
     */
    public static boolean mustShowOverlayBeforeForeground(int apiLevel) {
        return apiLevel >= API_VANILLA_ICE_CREAM;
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
