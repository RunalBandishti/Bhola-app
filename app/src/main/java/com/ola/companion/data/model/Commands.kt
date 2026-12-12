package com.ola.companion.data.model

import com.google.gson.annotations.SerializedName

/**
 * Remote command body for `POST /v1/commander/issuecommand`, the endpoint the
 * original uses for lock / unlock / open-trunk. Exactly three keys, no vehicle id
 * in the body — the scooter is selected by the X-UDA-UUID header.
 *
 * commandType: "LockVehicleCommand" | "OpenTrunkCommand"
 * params.status: "LOCK" | "UNLOCK" | "OPEN"
 */
data class IssueCommandRequest(
    @SerializedName("commandType") val commandType: String,
    @SerializedName("params") val params: IssueCommandParams,
    @SerializedName("source") val source: String = "CAPP",
)

data class IssueCommandParams(
    @SerializedName("status") val status: String,
)

/**
 * Body for `POST v1/users/actions` — find-my-scooter (blink / horn) and
 * deactivate-alarm.
 *
 * action: "BLINK_LIGHTS_COMMAND" | "SPEAKER_AND_FLASH_BLINKERS_ON" | "DEACTIVATE_ALARM"
 * actionType: "ON" | "TAMPERED" | "FALL"
 */
data class VehicleActionRequest(
    @SerializedName("action") val action: String,
    @SerializedName("action_type") val actionType: String,
)

/** The known remote commands, with the exact wire strings the original sends. */
enum class ScooterCommand(val commandType: String, val status: String) {
    LOCK("LockVehicleCommand", "LOCK"),
    UNLOCK("LockVehicleCommand", "UNLOCK"),
    OPEN_TRUNK("OpenTrunkCommand", "OPEN"),
    ;

    fun toRequest() = IssueCommandRequest(commandType, IssueCommandParams(status))
}
