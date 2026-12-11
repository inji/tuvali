package io.mosip.tuvali.ble.central.impl

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import io.mockk.every
import io.mockk.verify
import io.mosip.tuvali.testutils.ble.MockAndroidBluetooth
import io.mosip.tuvali.testutils.toHex
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GattClientSubscribeTest {

  private val serviceUuid = UUID.fromString("0000b001-0000-1000-8000-00805f9b34fb")
  private val indicateUuid = UUID.fromString("0000b002-0000-1000-8000-00805f9b34fb")
  private val notifyUuid = UUID.fromString("0000b003-0000-1000-8000-00805f9b34fb")
  private val noCccdUuid = UUID.fromString("0000b004-0000-1000-8000-00805f9b34fb")

  private val bluetooth = MockAndroidBluetooth()
  private val client = GattClient(bluetooth.context)

  private val service = bluetooth.addService(serviceUuid)
  private val indicating = bluetooth.addCharacteristic(service, indicateUuid, BluetoothGattCharacteristic.PROPERTY_INDICATE)
  private val notifying = bluetooth.addCharacteristic(service, notifyUuid, BluetoothGattCharacteristic.PROPERTY_NOTIFY)
  // Tuvali's Android verifier creates its characteristics without a CCCD
  private val withoutCccd = bluetooth.addCharacteristic(
    service, noCccdUuid, BluetoothGattCharacteristic.PROPERTY_INDICATE, withCccd = false
  )

  private val subscribed = mutableListOf<UUID>()
  private val failed = mutableListOf<Pair<UUID, Int>>()

  @Before
  fun connect() {
    client.connect(bluetooth.device, {}, {})
  }

  private fun subscribeTo(charUuid: UUID) =
    client.subscribe(serviceUuid, charUuid, { _, _ -> }, { subscribed += it }, { uuid, err -> failed += uuid to err })

  @Test
  fun `subscribe turns notifications on locally`() {
    subscribeTo(indicateUuid)

    verify { bluetooth.gatt.setCharacteristicNotification(indicating, true) }
  }

  @Test
  fun `subscribe writes 0x0002 to the CCCD of an indicate-only characteristic`() {
    subscribeTo(indicateUuid)

    assertEquals("0200", bluetooth.cccdValueOf(indicating)?.toHex())
  }

  @Test
  fun `subscribe writes 0x0001 to the CCCD of a notify characteristic`() {
    subscribeTo(notifyUuid)

    assertEquals("0100", bluetooth.cccdValueOf(notifying)?.toHex())
  }

  @Test
  fun `subscribe reports success only after Android confirms the CCCD write`() {
    subscribeTo(indicateUuid)
    val subscribedBeforeConfirmation = subscribed.toList()

    bluetooth.reportCccdWrite(indicating)

    assertTrue(subscribedBeforeConfirmation.isEmpty())
    assertEquals(listOf(indicateUuid), subscribed)
  }

  @Test
  fun `subscribe reports failure when Android rejects the CCCD write`() {
    subscribeTo(indicateUuid)

    bluetooth.reportCccdWrite(indicating, BluetoothGatt.GATT_WRITE_NOT_PERMITTED)

    assertEquals(listOf(indicateUuid to BluetoothGatt.GATT_WRITE_NOT_PERMITTED), failed)
    assertTrue(subscribed.isEmpty())
  }

  @Test
  fun `subscribe reports failure when Android cannot start the CCCD write`() {
    every { bluetooth.gatt.writeDescriptor(any()) } returns false

    subscribeTo(indicateUuid)

    assertEquals(listOf(indicateUuid to BluetoothGatt.GATT_FAILURE), failed)
  }

  @Test
  fun `subscribe reports success at once for a characteristic without a CCCD and writes no descriptor`() {
    subscribeTo(noCccdUuid)

    assertEquals(listOf(noCccdUuid), subscribed)
    verify(exactly = 0) { bluetooth.gatt.writeDescriptor(any()) }
  }
}
