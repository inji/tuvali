package io.mosip.tuvali.wallet

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test

class SubscriptionSequenceTest {

  private val first = UUID.fromString("0000c001-0000-1000-8000-00805f9b34fb")
  private val second = UUID.fromString("0000c002-0000-1000-8000-00805f9b34fb")
  private val third = UUID.fromString("0000c003-0000-1000-8000-00805f9b34fb")

  private val subscribeCalls = mutableListOf<UUID>()
  private var completions = 0
  private val sequence = SubscriptionSequence({ subscribeCalls += it }, { completions++ })

  @Test
  fun `start subscribes to the first characteristic only`() {
    sequence.start(listOf(first, second, third))

    assertEquals(listOf(first), subscribeCalls)
  }

  @Test
  fun `subscribes to the next characteristic once the previous one reports back`() {
    sequence.start(listOf(first, second, third))

    sequence.onResult(first)

    assertEquals(listOf(first, second), subscribeCalls)
  }

  @Test
  fun `completes once the last characteristic reports back`() {
    sequence.start(listOf(first, second))
    sequence.onResult(first)

    sequence.onResult(second)

    assertEquals(1, completions)
  }

  @Test
  fun `ignores a result for a characteristic it is not waiting for`() {
    // e.g. an unsubscribe result, which the central also reports as a subscription success
    sequence.start(listOf(first, second))

    sequence.onResult(second)

    assertEquals(listOf(first), subscribeCalls)
    assertEquals(0, completions)
  }

  @Test
  fun `does not complete again for results that arrive after it completed`() {
    sequence.start(listOf(first))
    sequence.onResult(first)

    sequence.onResult(first)

    assertEquals(1, completions)
  }

  @Test
  fun `does not complete for a result that arrives after it was cancelled`() {
    sequence.start(listOf(first, second))
    sequence.onResult(first)
    sequence.cancel()

    sequence.onResult(second)

    assertEquals(0, completions)
  }

  @Test
  fun `start subscribes to nothing after the sequence is closed`() {
    sequence.close()

    sequence.start(listOf(first, second))

    assertEquals(emptyList<UUID>(), subscribeCalls)
  }

  @Test
  fun `does not complete for a result that arrives after it was closed`() {
    sequence.start(listOf(first))
    sequence.close()

    sequence.onResult(first)

    assertEquals(0, completions)
  }

  @Test
  fun `start subscribes again after a cancel`() {
    sequence.start(listOf(first))
    sequence.cancel()

    sequence.start(listOf(second))

    assertEquals(listOf(first, second), subscribeCalls)
  }
}
