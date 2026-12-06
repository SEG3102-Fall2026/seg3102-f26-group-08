package seg3102.hikingapp.infrastructure.ncc

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.core.io.ResourceLoader
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.TrailCatalog.TrailFactory
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import java.nio.charset.StandardCharsets
import java.time.Duration

/**
 * Replicates the NCC "Paths and Trails" open data into the local trail catalogue at startup.
 *
 * Source: NCC_URL (a GeoJSON download/query URL) when set, with a timeout; otherwise, or when that fails,
 * the copy bundled in src/main/resources/ncc/ncc-trails.geojson. New trails are created with TrailFactory;
 * a trail whose name already exists is updated in place (same id, so existing hikes keep working).
 * Running it again changes nothing when the data is the same. It never stops the application from starting.
 */
@Component
@ConditionalOnProperty(name = ["app.ncc.import-enabled"], havingValue = "true", matchIfMissing = true)
class NccTrailImporter(
    private val trails: TrailRepository,
    private val factory: TrailFactory,
    private val resources: ResourceLoader,
    json: ObjectMapper,
    @Value("\${app.external.ncc-url:}") private val nccUrl: String,
    @Value("\${app.ncc.bundled-file:classpath:ncc/ncc-trails.geojson}") private val bundledFile: String,
    @Value("\${app.external.timeout-ms:3000}") private val timeoutMs: Long
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)
    private val parser = NccTrailParser(json)

    override fun run(args: ApplicationArguments) {
        try {
            val parsed = load()
            if (parsed == null) {
                log.warn("NCC trail import skipped: no NCC data could be read; the existing trail catalogue is kept")
                return
            }
            val (source, nccTrails) = parsed
            val existing = trails.findAll().associateBy { it.name.lowercase() }
            var created = 0
            var updated = 0
            for (ncc in nccTrails) {
                try {
                    val current = existing[ncc.name.lowercase()]
                    if (current == null) {
                        trails.save(factory.create(ncc.name, true, ncc.difficulty, ncc.openSeason, ncc.route))
                        created++
                    } else if (!sameData(current, ncc)) {
                        trails.save(Trail(current.id, current.name, true, ncc.difficulty, ncc.openSeason, ncc.route))
                        updated++
                    }
                } catch (e: Exception) {
                    log.warn("NCC trail \"{}\" was not imported: {}", ncc.name, e.message)
                }
            }
            log.info("NCC trail import from {}: {} hiking trails read, {} created, {} updated, {} unchanged",
                source, nccTrails.size, created, updated, nccTrails.size - created - updated)
        } catch (e: Exception) {
            log.warn("NCC trail import failed; the existing trail catalogue is kept", e)
        }
    }

    /** The NCC URL first (when set), then the bundled copy. Null when neither gives any trail. */
    private fun load(): Pair<String, List<NccTrail>>? {
        if (nccUrl.isNotBlank()) {
            try {
                val body = download(nccUrl)
                val result = parse(body, nccUrl)
                if (result.isNotEmpty()) return nccUrl to result
                log.warn("NCC_URL {} returned no hiking trails; using the bundled copy", nccUrl)
            } catch (e: Exception) {
                log.warn("NCC_URL {} is unavailable ({}); using the bundled copy", nccUrl, e.message)
            }
        }
        val resource = resources.getResource(bundledFile)
        if (!resource.exists()) {
            log.warn("Bundled NCC file {} not found", bundledFile)
            return null
        }
        val body = resource.inputStream.use { String(it.readAllBytes(), StandardCharsets.UTF_8) }
        return parse(body, bundledFile).takeIf { it.isNotEmpty() }?.let { "bundled copy $bundledFile" to it }
    }

    private fun parse(body: String, source: String): List<NccTrail> {
        log.info("NCC fields found in {}: {}", source, parser.fieldNames(body))
        return parser.parse(body)
    }

    private fun download(url: String): String {
        val client = RestClient.builder()
            .requestFactory(SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(Duration.ofMillis(timeoutMs))
                setReadTimeout(Duration.ofMillis(timeoutMs * 5))
            })
            .build()
        return client.get().uri(url).retrieve().body(String::class.java)
            ?: throw IllegalStateException("empty response")
    }

    private fun sameData(trail: Trail, ncc: NccTrail) =
        trail.hikingPermitted && trail.difficulty == ncc.difficulty && trail.openSeason == ncc.openSeason && trail.route == ncc.route
}
