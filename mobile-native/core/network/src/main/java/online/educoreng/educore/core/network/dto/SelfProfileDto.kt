package online.educoreng.educore.core.network.dto

import com.squareup.moshi.Json

data class SelfProfileEnvelopeDto(val profile: SelfProfileDto)

data class SelfProfileDto(
    val id: Long,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val role: String? = null,
    @Json(name = "staff_id") val staffId: String? = null,
)
