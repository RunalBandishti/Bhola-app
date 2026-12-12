package com.ola.companion.data.model

import java.time.Instant
import java.time.format.DateTimeParseException

class ScooterPosition private constructor(
    val latitude: Double,
    val longitude: Double,
    val statusUpdatedAt: Instant?,
) {
    companion object {
        private const val LOCATION_NOT_CAPTURED = "LOCATION_NOT_CAPTURED"

        /**
         * Builds a position from a status poll. The original's maps read the
         * `location` "lat,lng" string; we prefer it and fall back to the discrete
         * latitude/longitude fields.
         */
        fun fromStatus(status: ScooterStatus): ScooterPosition? {
            parseLocationString(status.location)?.let { (lat, lon) ->
                fromCoords(lat, lon, status.lastUpdated)?.let { return it }
            }
            return fromStatus(status.latitude, status.longitude, status.lastUpdated)
        }

        fun fromStatus(latitude: String?, longitude: String?, lastUpdated: String?): ScooterPosition? {
            val lat = latitude?.trim()?.toDoubleOrNull() ?: return null
            val lon = longitude?.trim()?.toDoubleOrNull() ?: return null
            return fromCoords(lat, lon, lastUpdated)
        }

        private fun parseLocationString(location: String?): Pair<Double, Double>? {
            val text = location?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (text.equals(LOCATION_NOT_CAPTURED, ignoreCase = true)) return null
            val parts = text.split(",")
            if (parts.size != 2) return null
            val lat = parts[0].trim().toDoubleOrNull() ?: return null
            val lon = parts[1].trim().toDoubleOrNull() ?: return null
            return lat to lon
        }

        private fun fromCoords(lat: Double, lon: Double, lastUpdated: String?): ScooterPosition? {
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0 || (lat == 0.0 && lon == 0.0)) return null
            return ScooterPosition(lat, lon, parseReportTime(lastUpdated))
        }

        private fun parseReportTime(value: String?): Instant? {
            val time = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            time.toLongOrNull()?.let { epoch ->
                if (epoch <= 0) return null
                return if (epoch < 100_000_000_000L) Instant.ofEpochSecond(epoch) else Instant.ofEpochMilli(epoch)
            }
            return try {
                Instant.parse(time)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
