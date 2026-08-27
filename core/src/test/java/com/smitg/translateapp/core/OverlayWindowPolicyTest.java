package com.smitg.translateapp.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OverlayWindowPolicyTest {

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
    public void overlayFlagsNeverIncludeForbiddenBitsOnApi35() {
        final int FLAG_LAYOUT_IN_SCREEN = 0x00000100;
        final int FLAG_LAYOUT_NO_LIMITS = 0x00000200;
        int flags = OverlayWindowPolicy.overlayFlags(35);
        assertEquals(0, flags & FLAG_LAYOUT_IN_SCREEN);
        assertEquals(0, flags & FLAG_LAYOUT_NO_LIMITS);
        assertTrue((flags & 0x00000008) != 0); // NOT_FOCUSABLE
        assertTrue((flags & 0x00000020) != 0); // NOT_TOUCH_MODAL
    }

    @Test
    public void overlayFlagsIncludeLegacyLayoutBitsBelowApi35() {
        final int FLAG_LAYOUT_IN_SCREEN = 0x00000100;
        final int FLAG_LAYOUT_NO_LIMITS = 0x00000200;
        int flags = OverlayWindowPolicy.overlayFlags(34);
        assertTrue((flags & FLAG_LAYOUT_IN_SCREEN) != 0);
        assertTrue((flags & FLAG_LAYOUT_NO_LIMITS) != 0);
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
