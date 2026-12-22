package online.educoreng.educore.core.designsystem.layout

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveSpacingTest {
    @Test fun `screen margins scale without wasting compact width`() {
        assertEquals(8.dp, eduCoreHorizontalPadding(320))
        assertEquals(12.dp, eduCoreHorizontalPadding(480))
        assertEquals(16.dp, eduCoreHorizontalPadding(700))
        assertEquals(20.dp, eduCoreHorizontalPadding(1024))
    }
    @Test fun `drawer stays narrow at standard size and adapts to larger text`() {
        assertEquals(240.dp, eduCoreDrawerWidth(320, 1f))
        assertEquals(270.dp, eduCoreDrawerWidth(360, 1f))
        assertEquals(288.dp, eduCoreDrawerWidth(480, 1f))
        assertEquals(288.dp, eduCoreDrawerWidth(1024, 1f))
        assertTrue(eduCoreDrawerWidth(320, 1.5f) > eduCoreDrawerWidth(320, 1f))
        assertTrue(eduCoreDrawerWidth(320, 2f) < 320.dp)
        assertEquals(320.dp, eduCoreDrawerWidth(1024, 2f))
    }
    @Test fun `large text reserves more space without shrinking default layouts`() {
        assertEquals(166.dp, eduCoreScaledLayoutWidth(166.dp, 0.85f))
        assertEquals(166.dp, eduCoreScaledLayoutWidth(166.dp, 1f))
        assertEquals(249.dp, eduCoreScaledLayoutWidth(166.dp, 1.5f))
        assertEquals(332.dp, eduCoreScaledLayoutWidth(166.dp, 2f))
    }
}
