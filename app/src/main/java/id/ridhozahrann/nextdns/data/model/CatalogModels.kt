package id.ridhozahrann.nextdns.data.model

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

enum class RiskLevel(val label: String, val labelEn: String) {
    SAFE("Aman", "Safe"),
    CAUTION("Perlu Perhatian", "Caution"),
    STRICT("Ketat", "Strict");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else label

    companion object {
        fun fromString(raw: String?): RiskLevel = when (raw?.lowercase(Locale.ROOT)) {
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
    val titleEn: String? = null,
    val description: String = "",
    val descriptionEn: String? = null,
    val impact: String = "",
    val impactEn: String? = null,
    val riskLevel: String = "safe",
    val isSimple: Boolean = false,
    val isBeta: Boolean = false,
    val confirmOnEnable: Boolean = false,
    val confirmOnDisable: Boolean = false,
    val confirmMessage: String? = null,
    val confirmMessageEn: String? = null,
    val safePresetValue: Boolean? = null,
)

data class FeatureMetadata(
    val key: String,
    val section: String,
    val title: String,
    val titleEn: String? = null,
    val description: String,
    val descriptionEn: String? = null,
    val impact: String,
    val impactEn: String? = null,
    val riskLevel: RiskLevel,
    val isSimple: Boolean,
    val isBeta: Boolean,
    val confirmOnEnable: Boolean,
    val confirmOnDisable: Boolean,
    val confirmMessage: String?,
    val confirmMessageEn: String? = null,
    val safePresetValue: Boolean?,
) {
    fun needsConfirmation(targetValue: Boolean): Boolean =
        if (targetValue) confirmOnEnable else confirmOnDisable

    fun localizedTitle(isEnglish: Boolean): String =
        if (isEnglish && !titleEn.isNullOrBlank()) titleEn else title

    fun localizedDescription(isEnglish: Boolean): String =
        if (isEnglish && !descriptionEn.isNullOrBlank()) descriptionEn else description

    fun localizedImpact(isEnglish: Boolean): String =
        if (isEnglish && !impactEn.isNullOrBlank()) impactEn else impact

    fun localizedConfirmMessage(isEnglish: Boolean): String? =
        if (isEnglish && !confirmMessageEn.isNullOrBlank()) confirmMessageEn else confirmMessage

    companion object {
        fun fromDto(dto: FeatureMetadataDto) = FeatureMetadata(
            key = dto.key,
            section = dto.section,
            title = dto.title,
            titleEn = dto.titleEn,
            description = dto.description,
            descriptionEn = dto.descriptionEn,
            impact = dto.impact,
            impactEn = dto.impactEn,
            riskLevel = RiskLevel.fromString(dto.riskLevel),
            isSimple = dto.isSimple,
            isBeta = dto.isBeta,
            confirmOnEnable = dto.confirmOnEnable,
            confirmOnDisable = dto.confirmOnDisable,
            confirmMessage = dto.confirmMessage,
            confirmMessageEn = dto.confirmMessageEn,
            safePresetValue = dto.safePresetValue,
        )
    }
}

@Serializable
data class CatalogOption(
    val id: String = "",
    val name: String = "",
    val nameEn: String? = null,
    val description: String = "",
    val descriptionEn: String? = null,
    val impact: String = "",
    val impactEn: String? = null,
    val scope: String? = null,
    val scopeEn: String? = null,
    val sampleDomains: List<String> = emptyList(),
    val sourceUrl: String? = null,
    val isBeta: Boolean = false,
    val confirmOnEnable: Boolean = false,
) {
    fun localizedName(isEnglish: Boolean): String =
        if (isEnglish && !nameEn.isNullOrBlank()) nameEn else name

    fun localizedDescription(isEnglish: Boolean): String =
        if (isEnglish && !descriptionEn.isNullOrBlank()) descriptionEn else description

    fun localizedImpact(isEnglish: Boolean): String =
        if (isEnglish && !impactEn.isNullOrBlank()) impactEn else impact

    fun localizedScope(isEnglish: Boolean): String? =
        if (isEnglish && !scopeEn.isNullOrBlank()) scopeEn else scope
}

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
