package demo.dataspace.connector

data class PolicyDecision(val allowed: Boolean, val reason: String)

/**
 * Decides if a consumer may get a contract for an offer.
 * The provider runs this, never the consumer: the data owner enforces its own rules.
 */
object PolicyEngine {
    fun evaluate(policy: Policy, consumerMemberships: List<String>): PolicyDecision =
        when (policy) {
            Policy.OPEN ->
                PolicyDecision(true, "Policy is open to everyone")
            Policy.CATENA_X_MEMBERS_ONLY ->
                if ("catena-x" in consumerMemberships) {
                    PolicyDecision(true, "Consumer is a Catena-X member")
                } else {
                    PolicyDecision(false, "Consumer is not a Catena-X member")
                }
        }
}
