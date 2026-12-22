package online.educoreng.educore.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentPortalContrastTest {
    private fun ratio(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    @Test fun switchThumbAndTrackAreDistinguishableInEachState() {
        assertTrue(ratio(ParentSwitchOnThumb, ParentSwitchOnTrack) >= 3f)
        assertTrue(ratio(ParentSwitchOffThumb, ParentSwitchOffTrack) >= 3f)
    }

    @Test fun enabledTrackAndDisabledBorderStandOutAgainstTheDrawer() {
        val controlSurface = Color(0xFF152F4C)
        assertTrue(ratio(ParentSwitchOnTrack, controlSurface) >= 3f)
        assertTrue(ratio(ParentSwitchOffBorder, controlSurface) >= 3f)
        assertTrue(ratio(ParentSwitchOffBorder, ParentSwitchOffTrack) >= 3f)
    }
}
