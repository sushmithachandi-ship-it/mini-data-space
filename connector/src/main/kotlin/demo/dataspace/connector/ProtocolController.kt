package demo.dataspace.connector

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * PROTOCOL API: called by OTHER connectors, never by a UI.
 * This is the "provider side" of the connector.
 */
@RestController
@RequestMapping("/protocol")
class ProtocolController(
    private val assets: AssetRepository,
    private val offers: ContractOfferRepository,
    private val negotiations: NegotiationRepository,
    private val messageLog: MessageLogRepository,
    private val props: ConnectorProperties,
) {
    /** Step 2: a consumer asks "what do you offer?". We show offers and policies, but never the data itself. */
    @GetMapping("/catalog")
    fun catalog(@RequestHeader("X-Participant-Id") consumerId: String): Catalog {
        val entries = offers.findAllByOrderByCreatedAtDesc().map { offer ->
            val asset = assets.findById(offer.assetId).orElseThrow()
            CatalogEntry(offer.id, asset.id, asset.name, asset.description, offer.policy, offer.policy.label)
        }
        log(consumerId, "GET", "/protocol/catalog", 200, "Sent catalog with ${entries.size} offer(s)")
        return Catalog(props.participantId, props.participantName, entries)
    }

    /** Step 3: a consumer asks for a contract. The PROVIDER checks its own policy and decides. */
    @PostMapping("/negotiations")
    @Transactional
    fun negotiate(@RequestBody request: ContractRequest): ResponseEntity<Any> {
        val offer = offers.findById(request.offerId).orElse(null)
        if (offer == null) {
            log(request.consumerId, "POST", "/protocol/negotiations", 404, "Unknown offer")
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ProtocolError("Unknown offer ${request.offerId}"))
        }
        val asset = assets.findById(offer.assetId).orElseThrow()
        val decision = PolicyEngine.evaluate(offer.policy, request.consumerMemberships)

        val negotiation = negotiations.save(
            Negotiation(
                role = Role.PROVIDER,
                counterpartyId = request.consumerId,
                offerId = offer.id,
                assetName = asset.name,
                state = if (decision.allowed) NegotiationState.FINALIZED else NegotiationState.TERMINATED,
                agreementId = if (decision.allowed) UUID.randomUUID().toString() else null,
                reason = decision.reason,
            ),
        )
        log(
            request.consumerId, "POST", "/protocol/negotiations", 200,
            "Contract for '${asset.name}' ${negotiation.state}: ${decision.reason}",
        )
        return ResponseEntity.ok(ContractResponse(negotiation.state, negotiation.agreementId, decision.reason))
    }

    /** Step 4: a consumer asks for the data. Only allowed with a valid agreement. Checked HERE, at access time. */
    @PostMapping("/transfers")
    fun transfer(@RequestBody request: TransferRequest): ResponseEntity<Any> {
        val agreement = request.agreementId?.let { negotiations.findByAgreementIdAndRole(it, Role.PROVIDER) }
        val denial = when {
            agreement == null -> "No valid contract agreement"
            agreement.counterpartyId != request.consumerId -> "Agreement belongs to another participant"
            agreement.offerId != request.offerId -> "Agreement does not cover this offer"
            else -> null
        }
        if (agreement == null || denial != null) {
            log(request.consumerId, "POST", "/protocol/transfers", 403, "Transfer DENIED: ${denial ?: "no agreement"}")
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ProtocolError(denial ?: "No valid contract agreement"))
        }

        val offer = offers.findById(agreement.offerId).orElseThrow()
        val asset = assets.findById(offer.assetId).orElseThrow()
        log(request.consumerId, "POST", "/protocol/transfers", 200, "Sent data of '${asset.name}'")
        return ResponseEntity.ok(TransferResponse(asset.name, asset.content))
    }

    private fun log(from: String, method: String, path: String, status: Int, summary: String) {
        messageLog.save(MessageLog(fromParticipant = from, method = method, path = path, status = status, summary = summary))
    }
}
