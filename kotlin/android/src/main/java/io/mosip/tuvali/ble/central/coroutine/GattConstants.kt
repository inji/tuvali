package io.mosip.tuvali.ble.central.coroutine

import java.util.UUID

/** Client Characteristic Configuration Descriptor: writing it turns notifications or indications on. */
internal val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

// CCCD values are 16-bit little-endian: 0x0001 enables notifications, 0x0002 indications
internal val CCCD_ENABLE_NOTIFICATIONS = byteArrayOf(0x01, 0x00)
internal val CCCD_ENABLE_INDICATIONS = byteArrayOf(0x02, 0x00)
internal val CCCD_DISABLE = byteArrayOf(0x00, 0x00)

/** ATT MTU every Bluetooth LE link starts with, and our fallback when negotiation fails. */
internal const val DEFAULT_ATT_MTU = 23

/** Largest ATT MTU Android supports; we always ask for it (ISO 18013-5 clause 8.3.3.1.1.5). */
internal const val MAX_ATT_MTU = 517

/**
 * Largest ATT MTU we use. Data goes out in chunks of MTU minus 3 bytes, and an attribute value
 * can hold at most 512 bytes, so anything above 515 would make a chunk too long to write.
 */
internal const val MAX_USABLE_ATT_MTU = 515
