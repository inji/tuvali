package io.mosip.tuvali.wallet

import java.util.UUID

// Android runs one GATT operation at a time, so each CCCD write must finish before the next starts
internal class SubscriptionSequence(
  private val subscribe: (UUID) -> Unit,
  private val onComplete: () -> Unit,
) {
  private val lock = Any()
  private val pending = ArrayDeque<UUID>()
  private var closed = false

  fun start(characteristics: List<UUID>) {
    val nextStep = synchronized(lock) {
      if (closed) return
      pending.clear()
      pending.addAll(characteristics)
      takeNextStep()
    }
    nextStep()
  }

  // The central also reports unsubscribe results here, so only the awaited one moves the sequence on
  fun onResult(charUUID: UUID) {
    val nextStep = synchronized(lock) {
      if (pending.firstOrNull() != charUUID) return
      pending.removeFirst()
      takeNextStep()
    }
    nextStep()
  }

  fun cancel() {
    synchronized(lock) { pending.clear() }
  }

  fun close() {
    synchronized(lock) {
      closed = true
      pending.clear()
    }
  }

  // Callbacks run after the lock is released: they can reach code that stops the wallet and calls close()
  private fun takeNextStep(): () -> Unit {
    val next = pending.firstOrNull()
    return if (next == null) onComplete else { { subscribe(next) } }
  }
}
