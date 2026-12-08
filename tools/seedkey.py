#!/usr/bin/env python3
"""UDS seed/key for Ola S1 ECUs, transcribed from Sola 1.0.5 `dev.sola.core.SeedKey`.

Verified by structure only: no seed from a real scooter was used, so this reproduces
the client's arithmetic, not a confirmed server response.
"""
from __future__ import annotations

HEX_DIGITS = "0123456789ABCDEF"
MOD255_MULT = (7, 5, 1, 8)
XOR_CONST = (23, 67, 8, 45)

ECUS = {
    "BMS": {"tx": 1934, "rx": 1969, "01": (54, 43, 79, 19), "other": (77, 13, 53, 47)},
    "VCU": {"tx": 1926, "rx": 1968, "01": (99, 61, 69, 19), "other": (30, 43, 4, 62)},
    "MCU": {"tx": 1958, "rx": 1972, "01": (39, 67, 2, 23), "other": (39, 67, 2, 23)},
}


def _ascii_hex_digit(value: int) -> int:
    if 48 <= value <= 57:
        return value - 48
    if 65 <= value <= 70:
        return value - 55
    return 0


def _hex_pair(first: int, second: int) -> int:
    return _ascii_hex_digit(second) * 16 + _ascii_hex_digit(first)


def _modern(vig: tuple[int, ...], seed: bytes) -> str:
    ordered = (
        (seed[2], seed[1]),
        (seed[4], seed[3]),
        (seed[6], seed[5]),
        (seed[0], seed[7]),
    )
    work = []
    for index, (low, high) in enumerate(ordered):
        value = (_hex_pair(low, high) - vig[index] + 127) % 127
        scaled = (((value * 91) + 75) % 127) * MOD255_MULT[index] % 255
        work.append(scaled ^ XOR_CONST[index])

    mixed = (
        work[0] ^ work[1],
        work[1] ^ work[2],
        work[2] ^ work[3],
        work[0] ^ work[3],
    )
    out = []
    for value in mixed:
        out.append(HEX_DIGITS[value & 0x0F])
        out.append(HEX_DIGITS[(value >> 4) & 0x0F])
    return "".join(out)


def _legacy(seed: bytes, level: str) -> bytes:
    if level not in ("01", "03"):
        return bytes(len(seed))
    return bytes((((byte ^ 0x33) + 1) & 0xFF) ^ 0x96 for byte in seed)


def generate_key(ecu: str, level: str, seed: bytes) -> str:
    """Return the UDS key as hex text for the given ECU and security level."""
    if ecu not in ECUS:
        raise ValueError(f"unknown ECU {ecu!r}")
    if not seed:
        raise ValueError("seed must not be empty")
    if len(seed) == 8:
        vig = ECUS[ecu]["01" if level == "01" else "other"]
        return _modern(vig, seed)
    return _legacy(seed, level).hex().upper()


if __name__ == "__main__":
    sample = b"01234567"
    for name in ECUS:
        print(f"{name} level 01 -> {generate_key(name, '01', sample)}")
    print(f"legacy 4-byte   -> {generate_key('BMS', '01', bytes([0x11, 0x22, 0x33, 0x44]))}")
