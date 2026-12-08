# Sola 1.0.5 — recovered protocol notes

`dev.sola` v1.0.5 (versionCode 6), 2,027 classes, dex-only (no native libs).
Static analysis only; nothing was executed.

This app talks to the scooter **directly over WiFi**, not through Ola's cloud. It
answers the questions the Ola Companion analysis could not.

## Transport

| Item | Value | Source |
|---|---|---|
| Discovery | TCP connect probe to port **50005** across the local /24 | `core/HotspotScanner.java:61,89,133` |
| Discovery timeout | 300 ms then 250 ms retry | same |
| RPC | **gRPC**, plaintext, max inbound 64 MiB | `core/Rpc.java:231` |
| Service | `wifican.WifiCanRpc/` | `core/Rpc.java:147,258` |
| Custom scheme | `olatool:///<hex-host>/<port>` | `core/Rpc.java:231` |
| Default RPC deadline | 15,000 ms for op-mode reads | `core/Rpc.java:355` |

### gRPC methods

| Method | Purpose |
|---|---|
| `CanDumpStream` | Streaming CAN frames (`FrameSink.frame/ended`) |
| `WriteCanFrame` | Transmit one CAN frame |
| `GetVehicleOperationMode` | Read current mode |
| `SetVehicleOperationMode` | Set mode (`normal` / `service` / `mfg`) |
| `GetVehicleIdentifiers` | VIN and identifiers |
| `GetSwVersion` | Software version |
| `ExecuteADBCommand` | **Run a shell command on the scooter** |

## UDS security access — the seed/key algorithm

`core/SeedKey.java`. This is the part the Ola cloud client never exposed.

### ECU addresses (ISO-TP)

| ECU | txId | rxId |
|---|---|---|
| BMS | 1934 (0x78E) | 1969 (0x7B1) |
| VCU | 1926 (0x786) | 1968 (0x7B0) |
| MCU | 1958 (0x7A6) | 1972 (0x7B4) |

### Vig tables (per ECU, selected by security level)

```
BMS  level 01: {54, 43, 79, 19}   other: {77, 13, 53, 47}
VCU  level 01: {99, 61, 69, 19}   other: {30, 43, 4, 62}
MCU  level 01: {39, 67, 2, 23}    other: {39, 67, 2, 23}
```

### Constants

```
MOD255_MULT = {7, 5, 1, 8}
XOR_CONST   = {23, 67, 8, 45}
```

### Algorithm (8-byte seed, "modern")

1. Split seed into four byte pairs, reordered:
   `pairs = [{s2,s1}, {s4,s3}, {s6,s5}, {s0,s7}]`
2. For each pair `i`:
   ```
   v      = ((hex2decPair(pair) - vig[i]) + 127) % 127      // +127 if negative
   work   = ((((v * 91) + 75) % 127) * MOD255_MULT[i]) % 255
   out[i] = work XOR XOR_CONST[i]
   ```
   where `hex2decPair(a,b) = asciiHexDigit(b)*16 + asciiHexDigit(a)`
3. Final scramble: `k = {out0^out1, out1^out2, out2^out3, out0^out3}`
4. Emit 8 ASCII hex chars, **low nibble first** per byte:
   ```
   for i in 0..3:
       append HEX_DIGITS[k[i] & 0x0F]
       append HEX_DIGITS[(k[i] >> 4) & 0x0F]
   ```

### Legacy path (seed length != 8)

Applies only when level is `01` or `03`, else returns zeros:

```
key[i] = ((seed[i] XOR 0x33) + 1) & 0xFF  XOR 0x96
```

## Provisioning (one-time, on the scooter)

`core/Provision.java` writes a script that installs the phone's ADB key and
switches the scooter to manufacturing security mode. It is reversible and
flashes nothing.

```sh
OLD=<previous mode>
umask 022
if [ -f /data/misc/adb/adbkeymoveos3_pub_prod ]; then
  printf '%s\n' <pubkey> > /data/misc/adb/adbkeymoveos3_pub_prod
  printf '%s\n' <pubkey> > /data/misc/adb/adb_keys
  stop adbd; start adbd
else
  printf '%s\n' <pubkey> > /data/local/tmp/olatool_adb_keys
  chmod 644 /data/local/tmp/olatool_adb_keys
  mount --bind /data/local/tmp/olatool_adb_keys /adb_keys
fi
setprop persist.ola.security.scootermode mfg
```

The ADB key format is derived manually: 2048-bit RSA required, with a computed
`n0inv` (`core/Provision.java`, `publicKeyLine`).

## Operation modes

`normal`, `service`, `mfg` — persisted in `persist.ola.security.scootermode`.

## CAN database (`assets/can_database.json`)

- **236 messages, 1,264 signals** with start bit, length, endianness, scaling, offset, min/max, units.
- Also `live_parameters.json` (59 KB), `dtc_ecu_list.json` (18 KB), `faults.json` (52 KB).

Selected signals relevant to the cloud model in `ScooterStatusResponseData`:

| Message | ID | Signal | Bit/len | Scale | Unit |
|---|---|---|---|---|---|
| `BMS00_Parameter_1` | 0x11C | `Pack_SOC_00` | 24:16 | 0.01 | % |
| `Overall_Battery_Status_Info` | 0x120 | `Overall_SOC` | 16:16 | 0.01 | % |
| `Vehicle_Mode` | 0x143 | `Odometer` | 24:24 | 1 | — |
| `Vehicle_Lock_State_BCM` | 0x144 | `Vehicle_state_BCM_ULock` | 0:3 | 1 | — |
| `Vehicle_Config_Data_1` | 0x211 | `Vehicle_Lock_and_Unlock` | 8:8 | 1 | — |
| `Vehicle_Config_Data_1` | 0x211 | `Boot_Unlock` | 16:8 | 1 | — |
| `BMS00_Parameter_4` | 0x160 | `Battery_Temperature_Min_00` | 24:16 | 0.1, off −50 | degC |
| `BMS00_Pack_Temp` | 0x1A4 | `BMS00_Pack_Temperature_01..04` | — | 0.1, off −50 | DegC |

## What this answers

| Open question from the Ola analysis | Answer |
|---|---|
| How does the app reach the scooter without the cloud? | WiFi hotspot + gRPC on port 50005, service `wifican.WifiCanRpc` |
| Can commands bypass Ola's servers? | Yes — `WriteCanFrame` and `ExecuteADBCommand` go direct |
| Is there a UDS security gate? | Yes, seed/key on BMS/VCU/MCU; algorithm fully recovered above |
| How are SOC/range/lock actually represented? | Raw CAN signals, table above |
| Is there a factory/service mode? | Yes: `normal`, `service`, `mfg` via `persist.ola.security.scootermode` |

## Limits of these observations

- Static only. No packet was sent, no scooter was contacted.
- Whether a given scooter exposes port 50005 depends on firmware and build variant;
  this client expects the `olatool` WiFi-CAN bridge to be present.
- `ExecuteADBCommand` + the provisioning script together imply **full root-level
  control** of the scooter once provisioned. Treat that as destructive and
  warranty-voiding.
