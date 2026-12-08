package demo.dataspace.connector

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import java.time.Instant
import java.util.UUID

/**
 * The data a provider wants to share, e.g. "Battery PCF, Cell A".
 * In the real Eclipse Dataspace Connector (EDC) this is called an "Asset".
 * The content never leaves the connector unless there is a valid contract.
 */
@Entity
class Asset(
    @Id val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    @Column(columnDefinition = "text") val content: String,
    val createdAt: Instant = Instant.now(),
)

/** The rule that decides who may get an asset. Real connectors express this in ODRL; here it's an enum. */
enum class Policy(val label: String) {
    OPEN("Open to everyone"),
    CATENA_X_MEMBERS_ONLY("Catena-X members only"),
}

/**
 * "This asset is available under this policy". Offers are what other connectors see in the catalog.
 * (In EDC: a "contract definition" links assets to policies.)
 */
@Entity
class ContractOffer(
    @Id val id: String = UUID.randomUUID().toString(),
    val assetId: String,
    @Enumerated(EnumType.STRING) val policy: Policy,
    val createdAt: Instant = Instant.now(),
)

/** Which side of the contract this connector was on. */
enum class Role { PROVIDER, CONSUMER }

enum class NegotiationState { REQUESTED, FINALIZED, TERMINATED }

/**
 * A contract negotiation. BOTH connectors store their own copy:
 * the consumer (role = CONSUMER) and the provider (role = PROVIDER).
 * If it ends FINALIZED, there is an agreementId: the "contract" that later allows a transfer.
 */
@Entity
class Negotiation(
    @Id val id: String = UUID.randomUUID().toString(),
    @Enumerated(EnumType.STRING) val role: Role,
    val counterpartyId: String,
    val offerId: String,
    val assetName: String,
    @Enumerated(EnumType.STRING) var state: NegotiationState,
    var agreementId: String? = null,
    var reason: String? = null,
    val createdAt: Instant = Instant.now(),
)

/** Every protocol message this connector received from another connector. Only for the demo UI. */
@Entity
class MessageLog(
    @Id val id: String = UUID.randomUUID().toString(),
    val fromParticipant: String,
    val method: String,
    val path: String,
    val status: Int,
    val summary: String,
    val createdAt: Instant = Instant.now(),
)
