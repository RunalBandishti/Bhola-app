package com.ola.companion.sola

import android.content.Context
import org.json.JSONObject

/**
 * Loads the Sola 1.0.5 reference data bundled from the decompiled tool:
 * the CAN database, live parameters, DTC catalogue and fault definitions.
 * Parsed lazily from assets so the Tweaks toolkit can browse them offline.
 */
class SolaData(private val context: Context) {

    data class Dtc(val code: String, val description: String, val ecu: String)
    data class Fault(val id: String, val title: String, val description: String, val severity: String, val component: String, val fixable: Boolean)
    data class LiveParam(val name: String, val dbcName: String, val canId: String, val unit: String, val ecu: String)
    data class CanSignal(val message: String, val id: Int, val name: String, val startBit: Int, val length: Int, val unit: String)

    private fun read(name: String): String =
        context.assets.open("sola/$name").bufferedReader().use { it.readText() }

    val dtcs: List<Dtc> by lazy {
        val root = JSONObject(read("dtc_ecu_list.json"))
        buildList {
            root.keys().forEach { ecu ->
                val arr = root.getJSONArray(ecu)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(Dtc(o.optString("DTC Code"), o.optString("Description"), ecu))
                }
            }
        }
    }

    val faults: List<Fault> by lazy {
        val arr = JSONObject(read("faults.json")).getJSONArray("faults")
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    Fault(
                        o.optString("id"), o.optString("title"), o.optString("description"),
                        o.optString("severity"), o.optString("component"), o.optBoolean("fixable"),
                    ),
                )
            }
        }
    }

    val liveParams: List<LiveParam> by lazy {
        val root = JSONObject(read("live_parameters.json"))
        buildList {
            root.keys().forEach { ecu ->
                val arr = root.getJSONArray(ecu)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        LiveParam(
                            o.optString("Parameter Name"), o.optString("DBC Name"),
                            o.optString("CAN ID (Hex)"), o.optString("Unit"), ecu,
                        ),
                    )
                }
            }
        }
    }

    val canSignals: List<CanSignal> by lazy {
        val arr = JSONObject(read("can_database.json")).getJSONArray("messages")
        buildList {
            for (i in 0 until arr.length()) {
                val msg = arr.getJSONObject(i)
                val name = msg.optString("name")
                val id = msg.optInt("id")
                val sigs = msg.optJSONArray("signals") ?: continue
                for (j in 0 until sigs.length()) {
                    val s = sigs.getJSONObject(j)
                    add(CanSignal(name, id, s.optString("name"), s.optInt("startbit"), s.optInt("bitlength"), s.optString("units")))
                }
            }
        }
    }

    val counts: String by lazy {
        "${canSignals.size} CAN signals · ${liveParams.size} live params · ${dtcs.size} DTCs · ${faults.size} faults"
    }
}

/** VIN decoder ported from Sola `dev.sola.core.VinDecoder`. */
object VinDecoder {
    data class Identity(val model: String, val generation: String, val battery: String)

    private val VIN = Regex("[A-HJ-NPR-Z0-9]{17}")

    fun decode(raw: String?): Identity? {
        val vin = raw?.trim()?.uppercase() ?: return null
        if (!VIN.matches(vin)) return null
        val p = vin.substring(0, 5)
        fun gen(n: Int) = "Gen $n"
        return when (p) {
            "P53AB", "P53AC" -> Identity("Ola S1", gen(1), "3.0 kWh")
            "P53AD" -> Identity("Ola S1 family", gen(1), "")
            "P53AF" -> Identity("Ola S1 Pro / Pro Upgrade", gen(1), "4.0 kWh")
            "P53AU" -> Identity("Ola S1 Air", gen(2), "3.0 kWh")
            "P53AW" -> Identity("Ola S1 Pro", gen(2), "4.0 kWh")
            "P53BA" -> Identity("Ola S1 X+ Phase 1", gen(2), "3.0 kWh")
            "P53BB", "P53BC", "P53BG" -> Identity("Ola S1 X", gen(2), "2.0 / 3.0 kWh")
            "P53BD" -> Identity("Ola S1 X+ Phase 1", gen(2), "3.0 / 4.0 kWh")
            "P53BE" -> Identity("Ola S1 X+ Phase 2", gen(2), "3.0 kWh")
            "P53BF" -> Identity("Ola S1 X+ Phase 2", gen(2), "4.0 kWh")
            "P53BH", "P53BJ", "P53BK" -> Identity("Ola Roadster X", gen(3), "")
            "P53BP" -> Identity("Ola S1 Pro", gen(3), "3.0 kWh")
            "P53BR" -> Identity("Ola S1 Pro", gen(3), "4.0 kWh")
            "P53BS" -> Identity("Ola S1 Pro+", gen(3), "4.0 kWh")
            "P53BT" -> Identity("Ola S1 X+", gen(3), "4.0 kWh")
            "P53BU" -> Identity("Ola S1 X", gen(3), "4.0 kWh")
            "P53BV" -> Identity("Ola S1 X", gen(3), "3.0 kWh")
            else -> Identity("Ola S1 (unmapped $p)", "—", "")
        }
    }
}
