package id.ridhozahrann.nextdns.data.model

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class RiskLevel(val label: String) {
    SAFE("Aman"),
    CAUTION("Perlu Perhatian"),
    STRICT("Ketat / Eksperimental");

    companion object {
        fun fromString(raw: String?): RiskLevel = when (raw?.lowercase()) {
            "caution" -> CAUTION
            "strict" -> STRICT
            else -> SAFE
        }
    }
}

@Serializable
data class FeatureMetadataDto(
    val key: String = "",
    val section: String = "",
    val title: String = "",
    val description: String = "",
    val impact: String = "",
    val riskLevel: String = "safe",
    val isSimple: Boolean = false,
    val isBeta: Boolean = false,
    val confirmOnEnable: Boolean = false,
    val confirmOnDisable: Boolean = false,
    val confirmMessage: String? = null,
    val safePresetValue: Boolean? = null,
)

data class FeatureMetadata(
    val key: String,
    val section: String,
    val title: String,
    val description: String,
    val impact: String,
    val riskLevel: RiskLevel,
    val isSimple: Boolean,
    val isBeta: Boolean,
    val confirmOnEnable: Boolean,
    val confirmOnDisable: Boolean,
    val confirmMessage: String?,
    val safePresetValue: Boolean?,
) {
    fun needsConfirmation(targetValue: Boolean): Boolean =
        if (targetValue) confirmOnEnable else confirmOnDisable

    companion object {
        fun fromDto(dto: FeatureMetadataDto) = FeatureMetadata(
            key = dto.key,
            section = dto.section,
            title = dto.title,
            description = dto.description,
            impact = dto.impact,
            riskLevel = RiskLevel.fromString(dto.riskLevel),
            isSimple = dto.isSimple,
            isBeta = dto.isBeta,
            confirmOnEnable = dto.confirmOnEnable,
            confirmOnDisable = dto.confirmOnDisable,
            confirmMessage = dto.confirmMessage,
            safePresetValue = dto.safePresetValue,
        )
    }
}

@Serializable
data class CatalogOption(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val impact: String = "",
    val isBeta: Boolean = false,
    val confirmOnEnable: Boolean = false,
)

@Serializable
internal data class FeatureCatalogDto(
    val version: String = "1.0.0",
    val features: List<FeatureMetadataDto> = emptyList(),
    val blocklists: List<CatalogOption> = emptyList(),
    val natives: List<CatalogOption> = emptyList(),
    val parentalCategories: List<CatalogOption> = emptyList(),
    val parentalServices: List<CatalogOption> = emptyList(),
)

data class FeatureCatalog(
    val version: String,
    val features: List<FeatureMetadata>,
    val blocklists: List<CatalogOption>,
    val natives: List<CatalogOption>,
    val parentalCategories: List<CatalogOption>,
    val parentalServices: List<CatalogOption>,
) {
    fun featuresForSection(section: String): List<FeatureMetadata> =
        features.filter { it.section == section }

    fun knownKeysForSection(section: String): Set<String> =
        featuresForSection(section).map { it.key }.toSet()

    fun findFeature(section: String, key: String): FeatureMetadata? =
        features.firstOrNull { it.section == section && it.key == key }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        val EMPTY = FeatureCatalog(
            version = "1.0.0",
            features = emptyList(),
            blocklists = emptyList(),
            natives = emptyList(),
            parentalCategories = emptyList(),
            parentalServices = emptyList(),
        )

        fun fromJsonString(rawJson: String): FeatureCatalog {
            val dto = json.decodeFromString<FeatureCatalogDto>(rawJson)
            return FeatureCatalog(
                version = dto.version,
                features = dto.features.map(FeatureMetadata::fromDto),
                blocklists = dto.blocklists,
                natives = dto.natives,
                parentalCategories = dto.parentalCategories,
                parentalServices = dto.parentalServices,
            )
        }

        fun loadFromAssets(context: Context): FeatureCatalog = runCatching {
            context.assets.open("features_catalog.json").bufferedReader().use {
                fromJsonString(it.readText())
            }
        }.getOrDefault(EMPTY)
    }
}
