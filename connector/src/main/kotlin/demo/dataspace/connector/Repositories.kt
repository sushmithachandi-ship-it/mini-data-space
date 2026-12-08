package demo.dataspace.connector

import org.springframework.data.jpa.repository.JpaRepository

// Spring Data JPA writes the SQL for these from the method names.

interface AssetRepository : JpaRepository<Asset, String>

interface ContractOfferRepository : JpaRepository<ContractOffer, String> {
    fun findAllByOrderByCreatedAtDesc(): List<ContractOffer>
}

interface NegotiationRepository : JpaRepository<Negotiation, String> {
    fun findAllByOrderByCreatedAtDesc(): List<Negotiation>

    fun findByAgreementIdAndRole(agreementId: String, role: Role): Negotiation?
}

interface MessageLogRepository : JpaRepository<MessageLog, String> {
    fun findTop50ByOrderByCreatedAtDesc(): List<MessageLog>
}
