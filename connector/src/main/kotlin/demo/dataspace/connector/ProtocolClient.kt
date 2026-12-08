package demo.dataspace.connector

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

/** Result of a transfer attempt, as shown in the consumer's UI. */
data class TransferResult(
    val success: Boolean,
    val status: Int,
    val assetName: String? = null,
    val content: String? = null,
    val error: String? = null,
)

/**
 * The "consumer side": how THIS connector talks to ANOTHER connector's protocol API.
 * The UI never talks to the other company directly. It always goes through its own connector.
 */
@Component
class ProtocolClient(
    private val props: ConnectorProperties,
    private val objectMapper: ObjectMapper,
    restClientBuilder: RestClient.Builder,
) {
    private val http = restClientBuilder.build()

    fun fetchCatalog(providerUrl: String): Catalog =
        http.get()
            .uri("$providerUrl/protocol/catalog")
            .header("X-Participant-Id", props.participantId)
            .retrieve()
            .body(Catalog::class.java)!!

    fun requestContract(providerUrl: String, offerId: String): ContractResponse =
        http.post()
            .uri("$providerUrl/protocol/negotiations")
            .body(ContractRequest(props.participantId, props.membershipList, offerId))
            .retrieve()
            .body(ContractResponse::class.java)!!

    fun requestTransfer(providerUrl: String, offerId: String, agreementId: String?): TransferResult =
        try {
            val response = http.post()
                .uri("$providerUrl/protocol/transfers")
                .body(TransferRequest(props.participantId, agreementId, offerId))
                .retrieve()
                .body(TransferResponse::class.java)!!
            TransferResult(success = true, status = 200, assetName = response.assetName, content = response.content)
        } catch (e: RestClientResponseException) {
            // The provider said no (e.g. 403). That's an expected answer, not a crash.
            val error = runCatching { objectMapper.readValue(e.responseBodyAsString, ProtocolError::class.java).error }
                .getOrDefault(e.statusText)
            TransferResult(success = false, status = e.statusCode.value(), error = error)
        }
}
