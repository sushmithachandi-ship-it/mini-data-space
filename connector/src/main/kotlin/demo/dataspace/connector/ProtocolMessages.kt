package demo.dataspace.connector

// The messages connectors send to EACH OTHER.
// In real data spaces this is standardised as the "Dataspace Protocol" (DSP).
// Here it is plain JSON over HTTP so it stays readable.

data class CatalogEntry(
    val offerId: String,
    val assetId: String,
    val assetName: String,
    val description: String,
    val policy: Policy,
    val policyLabel: String,
)

data class Catalog(
    val participantId: String,
    val participantName: String,
    val offers: List<CatalogEntry>,
)

data class ContractRequest(
    val consumerId: String,
    // TOY SHORTCUT: the consumer simply *claims* its memberships.
    // Real connectors prove this with verifiable credentials (e.g. via the Decentralized Claims Protocol).
    val consumerMemberships: List<String>,
    val offerId: String,
)

data class ContractResponse(
    val state: NegotiationState,
    val agreementId: String?,
    val reason: String,
)

data class TransferRequest(
    val consumerId: String,
    val agreementId: String?,
    val offerId: String,
)

data class TransferResponse(
    val assetName: String,
    val content: String,
)

data class ProtocolError(val error: String)
