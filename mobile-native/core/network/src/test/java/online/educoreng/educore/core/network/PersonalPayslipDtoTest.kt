package online.educoreng.educore.core.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import online.educoreng.educore.core.network.dto.PersonalPayslipDetailDto
import online.educoreng.educore.core.network.dto.PersonalPayslipsDto
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalPayslipDtoTest {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    @Test
    fun releasedHistoryDecodesPeriodAndGrossAndNetAmounts() {
        val result = requireNotNull(
            moshi.adapter(PersonalPayslipsDto::class.java).fromJson(
                """{"payslips":[{"id":42,"period_id":6,"period_title":"March 2026",
                    "gross_pay":180000,"net_pay":165000,"status":"paid"}]}""",
            ),
        ).payslips.single()

        assertEquals(42L, result.id)
        assertEquals("March 2026", result.periodTitle)
        assertEquals(180000.0, result.grossPay, 0.01)
        assertEquals(165000.0, result.netPay, 0.01)
        assertEquals("paid", result.status)
    }

    @Test
    fun detailPreservesAllowancesAndItemisedDeductions() {
        val result = requireNotNull(
            moshi.adapter(PersonalPayslipDetailDto::class.java).fromJson(
                """{"id":42,"period_title":"March 2026","status":"paid","net_pay":165000,
                    "earnings":{"housing_allowance":20000},
                    "deductions":{"tax_deduction":12000,"breakdown":[{"label":"Staff loan","amount":"3000.00"}]}}""",
            ),
        )
        val items = result.deductions["breakdown"] as List<*>
        val deduction = items.single() as Map<*, *>

        assertEquals(20000.0, result.earnings["housing_allowance"])
        assertEquals(12000.0, result.deductions["tax_deduction"])
        assertEquals("Staff loan", deduction["label"])
        assertEquals("3000.00", deduction["amount"])
    }
}
