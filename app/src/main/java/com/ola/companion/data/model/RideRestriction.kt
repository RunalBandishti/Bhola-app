package com.ola.companion.data.model

import com.google.gson.annotations.SerializedName

/**
 * Models for the only scooter-side "mode lock" the original app has:
 * RIDE_RESTRICTIONS / MODE. Two booleans decide whether Sport and Hyper are
 * allowed; ECO and NORMAL can never be blocked. There is no API to switch the
 * active drive mode, nor to read it, so this is the whole of "mode control".
 *
 * Polarity (true == that mode is allowed) is inferred from the original's toast
 * wording and cannot be proven statically — surface it to the user as explicit
 * "Allow Sport / Allow Hyper" switches rather than a hidden "lock".
 */

// GET thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS
data class RideRestrictionsResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: List<RideRestrictionItem>? = null,
)

data class RideRestrictionItem(
    @SerializedName("itemId") val itemId: String? = null,
    @SerializedName("isEnabled") val isEnabled: Boolean? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("details") val details: List<RideRestrictionDetail>? = null,
)

data class RideRestrictionDetail(
    @SerializedName("requestId") val requestId: String? = null,
    @SerializedName("isSportsModeEnabled") val isSportsModeEnabled: Boolean? = null,
    @SerializedName("isHyperModeEnabled") val isHyperModeEnabled: Boolean? = null,
)

// Separate create/update bodies so Gson never emits a null requestId on create.
data class ModeRestrictionDetails(
    @SerializedName("isSportsModeEnabled") val isSportsModeEnabled: Boolean,
    @SerializedName("isHyperModeEnabled") val isHyperModeEnabled: Boolean,
)

// POST thor-stc/v1/users/profiles/channel/settings/  (no requestId yet)
data class CreateModeRestrictionRequest(
    @SerializedName("details") val details: ModeRestrictionDetails,
    @SerializedName("secondaryProfileId") val secondaryProfileId: String,
    @SerializedName("isEnabled") val isEnabled: Boolean = true,
    @SerializedName("itemId") val itemId: String = "MODE",
    @SerializedName("settingsId") val settingsId: String = "RIDE_RESTRICTIONS",
)

// PUT thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS/items/MODE
data class UpdateModeRestrictionRequest(
    @SerializedName("details") val details: ModeRestrictionDetails,
    @SerializedName("secondaryProfileId") val secondaryProfileId: String,
    @SerializedName("requestId") val requestId: String,
    @SerializedName("isEnabled") val isEnabled: Boolean = true,
)

// Response to both create and update.
data class ModeRestrictionWriteResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: ModeRestrictionWriteData? = null,
)

data class ModeRestrictionWriteData(
    @SerializedName("requestUUID") val requestUUID: String? = null,
    @SerializedName("status") val status: String? = null,
)

/**
 * Parsed snapshot of the MODE restriction for the UI, with the original's rules
 * applied: an absent item means "never configured" (not "all blocked"), and the
 * two flags default to false only inside a present item.
 */
data class ModeRestriction(
    val configured: Boolean,
    val allowSport: Boolean,
    val allowHyper: Boolean,
    val requestId: String?,
    val pushed: Boolean,
) {
    companion object {
        /** Not configured: no MODE item was ever written from any app. */
        val UNSET = ModeRestriction(configured = false, allowSport = true, allowHyper = true, requestId = null, pushed = true)

        fun from(response: RideRestrictionsResponse?): ModeRestriction {
            val item = response?.data?.firstOrNull { it.itemId.equals("MODE", ignoreCase = true) }
                ?: return UNSET
            val detail = item.details?.firstOrNull()
            return ModeRestriction(
                configured = true,
                allowSport = detail?.isSportsModeEnabled ?: false,
                allowHyper = detail?.isHyperModeEnabled ?: false,
                requestId = detail?.requestId?.takeUnless(String::isBlank),
                pushed = item.status.equals("PUSHED", ignoreCase = true),
            )
        }
    }
}
