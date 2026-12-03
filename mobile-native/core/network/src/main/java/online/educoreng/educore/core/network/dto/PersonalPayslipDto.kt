package online.educoreng.educore.core.network.dto

import com.squareup.moshi.Json

data class PersonalPayslipsDto(val payslips: List<PersonalPayslipDto> = emptyList())
data class PersonalPayslipDto(
    val id: Long,
    @Json(name = "period_title") val periodTitle: String? = null,
    @Json(name = "net_pay") val netPay: Double,
    @Json(name = "gross_pay") val grossPay: Double,
    val status: String? = null,
)
data class PersonalPayslipDetailDto(
    val id: Long,
    @Json(name = "period_title") val periodTitle: String? = null,
    val status: String? = null,
    val earnings: Map<String, Double> = emptyMap(),
    val deductions: Map<String, Any?> = emptyMap(),
    @Json(name = "net_pay") val netPay: Double,
)
