package demo.dataspace.connector

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class ConnectorApplication

fun main(args: Array<String>) {
    runApplication<ConnectorApplication>(*args)
}

/** Who this connector belongs to. Filled from application.yml / environment variables. */
@ConfigurationProperties(prefix = "connector")
data class ConnectorProperties(
    val participantId: String,
    val participantName: String,
    private val memberships: List<String> = emptyList(),
) {
    /** Cleaned list: "catena-x, " -> ["catena-x"] */
    val membershipList: List<String> get() = memberships.map { it.trim() }.filter { it.isNotEmpty() }
}
