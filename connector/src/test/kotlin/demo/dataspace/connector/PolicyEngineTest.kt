package demo.dataspace.connector

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PolicyEngineTest {
    @Test
    fun `open policy allows everyone`() {
        assertTrue(PolicyEngine.evaluate(Policy.OPEN, emptyList()).allowed)
    }

    @Test
    fun `members-only policy allows a Catena-X member`() {
        assertTrue(PolicyEngine.evaluate(Policy.CATENA_X_MEMBERS_ONLY, listOf("catena-x")).allowed)
    }

    @Test
    fun `members-only policy rejects a non-member`() {
        val decision = PolicyEngine.evaluate(Policy.CATENA_X_MEMBERS_ONLY, emptyList())
        assertFalse(decision.allowed)
    }
}
