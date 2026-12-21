package io.mosip.tuvali.wallet

import java.util.UUID

// Android runs one GATT operation at a time, so each CCCD write must finish before the next starts
internal class SubscriptionSequence(
  private val subscribe: (UUID) -> Unit,
  private val onComplete: () -> Unit,
) {
  private val pending = ArrayDeque<UUID>()
  private var closed = false

  @Synchronized
  fun start(characteristics: List<UUID>) {
    if (closed) return
    pending.clear()
    pending.addAll(characteristics)
    subscribeNextOrComplete()
  }

  // The central also reports unsubscribe results here, so only the awaited one moves the sequence on
  @Synchronized
  fun onResult(charUUID: UUID) {
    if (pending.firstOrNull() != charUUID) return
    pending.removeFirst()
    subscribeNextOrComplete()
  }

  @Synchronized
  fun cancel() {
    pending.clear()
  }

  @Synchronized
  fun close() {
    closed = true
    pending.clear()
  }

  private fun subscribeNextOrComplete() {
    val next = pending.firstOrNull()
    if (next == null) onComplete() else subscribe(next)
  }
}
