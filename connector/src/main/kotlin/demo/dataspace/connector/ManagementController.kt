package demo.dataspace.connector

import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

data class ParticipantInfo(val participantId: String, val participantName: String, val memberships: List<String>)

data class PublishOfferRequest(val name: String, val description: String, val content: String, val policy: Policy)

data class OfferView(val offerId: String, val assetName: String, val description: String, val content: String, val policy: Policy, val policyLabel: String)

data class StartNegotiationRequest(val providerUrl: String, val providerId: String, val offerId: String, val assetName: String)

data class StartTransferRequest(val providerUrl: String, val offerId: String, val agreementId: String?)

/**
 * MANAGEMENT API: called by this company's OWN UI. In a real product this would be behind a login.
 */
@RestController
@RequestMapping("/management")
class ManagementController(
    private val props: ConnectorProperties,
    private val assets: AssetRepository,
    private val offers: ContractOfferRepository,
    private val negotiations: NegotiationRepository,
    private val messageLog: MessageLogRepository,
    private val protocolClient: ProtocolClient,
) {
    @GetMapping("/me")
    fun me() = ParticipantInfo(props.participantId, props.participantName, props.membershipList)

    // ---------- Provider side ----------

    /** Step 1: publish data (asset) together with a rule (policy) as an offer. */
    @PostMapping("/offers")
    @Transactional
    fun publishOffer(@RequestBody request: PublishOfferRequest): OfferView {
        val asset = assets.save(Asset(name = request.name, description = request.description, content = request.content))
        val offer = offers.save(ContractOffer(assetId = asset.id, policy = request.policy))
        return OfferView(offer.id, asset.name, asset.description, asset.content, offer.policy, offer.policy.label)
    }

    @GetMapping("/offers")
    fun listOffers(): List<OfferView> = offers.findAllByOrderByCreatedAtDesc().map { offer ->
        val asset = assets.findById(offer.assetId).orElseThrow()
        OfferView(offer.id, asset.name, asset.description, asset.content, offer.policy, offer.policy.label)
    }

    @GetMapping("/messages")
    fun messages(): List<MessageLog> = messageLog.findTop50ByOrderByCreatedAtDesc()

    // ---------- Consumer side ----------

    /** Step 2: ask another connector for its catalog. */
    @GetMapping("/catalog")
    fun fetchCatalog(@RequestParam providerUrl: String): Catalog = protocolClient.fetchCatalog(providerUrl)

    /** Step 3: request a contract. We store our own copy of the negotiation, the provider stores its copy. */
    @PostMapping("/negotiations")
    fun startNegotiation(@RequestBody request: StartNegotiationRequest): Negotiation {
        val negotiation = negotiations.save(
            Negotiation(
                role = Role.CONSUMER,
                counterpartyId = request.providerId,
                offerId = request.offerId,
                assetName = request.assetName,
                state = NegotiationState.REQUESTED,
            ),
        )
        val response = runCatching { protocolClient.requestContract(request.providerUrl, request.offerId) }
            .getOrElse { ContractResponse(NegotiationState.TERMINATED, null, "Provider did not accept the request: ${it.message}") }
        negotiation.state = response.state
        negotiation.agreementId = response.agreementId
        negotiation.reason = response.reason
        return negotiations.save(negotiation)
    }

    /** Both roles: list the negotiations this connector took part in. */
    @GetMapping("/negotiations")
    fun listNegotiations(): List<Negotiation> = negotiations.findAllByOrderByCreatedAtDesc()

    /** Step 4: ask the provider for the data. agreementId = null lets you try WITHOUT a contract (it will fail). */
    @PostMapping("/transfers")
    fun transfer(@RequestBody request: StartTransferRequest): TransferResult =
        protocolClient.requestTransfer(request.providerUrl, request.offerId, request.agreementId)

    /** Demo helper: wipe this connector's database. */
    @PostMapping("/reset")
    @Transactional
    fun reset() {
        messageLog.deleteAll()
        negotiations.deleteAll()
        offers.deleteAll()
        assets.deleteAll()
    }
}
