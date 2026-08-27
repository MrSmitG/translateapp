package com.smitg.translateapp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OverlayWindowPolicyTest {

    private static final int FLAG_NOT_FOCUSABLE = 0x00000008;
    private static final int FLAG_NOT_TOUCH_MODAL = 0x00000020;
    private static final int FLAG_LAYOUT_IN_SCREEN = 0x00000100;
    private static final int FLAG_LAYOUT_NO_LIMITS = 0x00000200;

    @Test
    public void android15RejectsLayoutNoLimits() {
        assertTrue(OverlayWindowPolicy.allowsLayoutNoLimits(34));
        assertFalse(OverlayWindowPolicy.allowsLayoutNoLimits(35));
        assertFalse(OverlayWindowPolicy.allowsLayoutNoLimits(36));
    }

    @Test
    public void android15RejectsLayoutInScreen() {
        assertTrue(OverlayWindowPolicy.allowsLayoutInScreen(34));
        assertFalse(OverlayWindowPolicy.allowsLayoutInScreen(35));
    }

    @Test
    public void overlayFlagsNeverIncludeForbiddenBitsOnAnyApi() {
        for (int api : new int[] {26, 33, 34, 35, 36}) {
            int flags = OverlayWindowPolicy.overlayFlags(api);
            assertEquals("api " + api, 0, flags & FLAG_LAYOUT_IN_SCREEN);
            assertEquals("api " + api, 0, flags & FLAG_LAYOUT_NO_LIMITS);
            assertEquals("api " + api, FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL, flags);
        }
    }

    @Test
    public void focusableFlagsOmitNotFocusable() {
        int flags = OverlayWindowPolicy.overlayFlagsFocusable(35);
        assertEquals(0, flags & FLAG_NOT_FOCUSABLE);
        assertTrue((flags & FLAG_NOT_TOUCH_MODAL) != 0);
        assertEquals(0, flags & FLAG_LAYOUT_NO_LIMITS);
    }

    @Test
    public void android15RequiresVisibleOverlayBeforeForeground() {
        assertFalse(OverlayWindowPolicy.mustShowOverlayBeforeForeground(34));
        assertTrue(OverlayWindowPolicy.mustShowOverlayBeforeForeground(35));
        assertTrue(OverlayWindowPolicy.mustShowOverlayBeforeForeground(36));
    }

    @Test
    public void cannotAttachOverlayWithoutPermission() {
        assertFalse(OverlayWindowPolicy.canAttachOverlay(false));
        assertTrue(OverlayWindowPolicy.canAttachOverlay(true));
    }

    @Test
    public void android14RequiresForegroundServiceType() {
        assertFalse(OverlayWindowPolicy.requiresForegroundServiceType(33));
        assertTrue(OverlayWindowPolicy.requiresForegroundServiceType(34));
        assertTrue(OverlayWindowPolicy.requiresForegroundServiceType(35));
    }
}
