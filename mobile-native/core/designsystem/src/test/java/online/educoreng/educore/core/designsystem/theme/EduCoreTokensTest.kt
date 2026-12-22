package online.educoreng.educore.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EduCoreTokensTest {
    @Test
    fun all_text_roles_use_scalable_sizes_and_regular_or_medium_weight() {
        with(EduCoreTypography) {
            val roles = listOf(
                displayLarge, displayMedium, displaySmall,
                headlineLarge, headlineMedium, headlineSmall,
                titleLarge, titleMedium, titleSmall,
                bodyLarge, bodyMedium, bodySmall,
                labelLarge, labelMedium, labelSmall,
            )
            roles.forEach { style ->
                assertEquals(FontFamily.SansSerif, style.fontFamily)
                assertTrue(style.fontSize.isSp && style.fontSize.value in 11f..24f)
                assertTrue(style.lineHeight.isSp && style.lineHeight.value > style.fontSize.value)
                assertTrue(style.fontWeight == FontWeight.Normal || style.fontWeight == FontWeight.Medium)
            }
            assertTrue(bodySmall.fontSize.value >= 13f)
            assertTrue(headlineLarge.fontSize.value <= 22f)
        }
    }

    @Test
    fun spacing_scale_is_monotonic_and_touch_target_is_accessible() {
        val spacing = listOf(
            EduCoreSpacing.Xs,
            EduCoreSpacing.Sm,
            EduCoreSpacing.Md,
            EduCoreSpacing.Lg,
            EduCoreSpacing.Xl,
            EduCoreSpacing.Xxl,
            EduCoreSpacing.Xxxl,
        ).map { it.value }

        assertEquals(spacing.sorted(), spacing)
        assertTrue(EduCoreSizes.TouchTarget.value >= 48f)
    }

    @Test
    fun institutional_brand_tokens_are_stable() {
        assertEquals(Color(0xFF0B1F3A), EduCoreColors.Navy900)
        assertEquals(Color(0xFFD4A017), EduCoreColors.Gold600)
    }
}
