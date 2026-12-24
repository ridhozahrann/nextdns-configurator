package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

enum class BlockReasonCategory {
    BLOCKLIST,
    SECURITY,
    NATIVE_TRACKER,
    PARENTAL,
    DENYLIST,
    RULE,
}

data class ExplainedBlockReason(
    val reason: LogReason,
    val category: BlockReasonCategory,
    val title: String,
    val explanation: String? = null,
)

data class DomainBlockExplanation(
    val exactDomain: String,
    val rootDomain: String?,
    val reasons: List<ExplainedBlockReason>,
)

private val TWO_PART_PUBLIC_SUFFIXES = setOf(
    "co.id", "or.id", "go.id", "ac.id", "web.id", "sch.id",
    "co.uk", "org.uk", "ac.uk", "gov.uk",
    "com.au", "net.au", "org.au",
    "co.jp", "ne.jp", "or.jp",
    "com.sg", "com.my", "com.br", "com.cn", "co.kr", "com.in", "co.in", "com.tr", "com.mx",
)

fun extractRootDomain(domain: String, apiRoot: String? = null): String? {
    val exact = domain.trim().trimEnd('.').lowercase(Locale.ROOT)
    if (exact.isBlank() || !exact.contains('.')) return null
    if (exact.all { it.isDigit() || it == '.' }) return null

    if (!apiRoot.isNullOrBlank()) {
        val normalizedRoot = apiRoot.trim().trimEnd('.').lowercase(Locale.ROOT)
        return if (normalizedRoot != exact && normalizedRoot.contains('.')) {
            normalizedRoot
        } else {
            null
        }
    }

    val parts = exact.split('.').filter { it.isNotBlank() }
    if (parts.size < 3) return null
    val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
    return if (lastTwo in TWO_PART_PUBLIC_SUFFIXES) {
        if (parts.size >= 4) parts.takeLast(3).joinToString(".") else null
    } else {
        parts.takeLast(2).joinToString(".")
    }
}

internal fun findRelatedAllowlistRule(
    entry: DnsLogEntry,
    rulesByDomain: Map<String, DomainRule>,
): DomainRule? {
    if (rulesByDomain.isEmpty()) return null
    val exact = entry.domain.trim().trimEnd('.').lowercase(Locale.ROOT)
    rulesByDomain[exact]?.let { return it }
    var candidate = exact.substringAfter('.', missingDelimiterValue = "")
    while (candidate.contains('.')) {
        rulesByDomain[candidate]?.let { return it }
        candidate = candidate.substringAfter('.')
    }
    return null
}

fun buildDomainBlockExplanation(
    entry: DnsLogEntry,
    catalog: FeatureCatalog,
    isEnglish: Boolean,
): DomainBlockExplanation {
    val exact = entry.domain.trim().trimEnd('.').lowercase(Locale.ROOT)
    val root = extractRootDomain(exact, entry.root)
    val explainedReasons = entry.effectiveReasonDetails().map { reason ->
        explainSingleReason(reason = reason, catalog = catalog, isEnglish = isEnglish)
    }
    return DomainBlockExplanation(
        exactDomain = exact.ifBlank { entry.domain },
        rootDomain = root,
        reasons = explainedReasons,
    )
}

private fun explainSingleReason(
    reason: LogReason,
    catalog: FeatureCatalog,
    isEnglish: Boolean,
): ExplainedBlockReason {
    val rawId = reason.id.trim()
    val rawName = reason.name.trim()
    val prefix = rawId.substringBefore(':', missingDelimiterValue = "").lowercase(Locale.ROOT)
    val strippedId = rawId.substringAfter(':', rawId).trim()

    if (rawId.equals("denylist", ignoreCase = true) || rawName.equals("denylist", ignoreCase = true)) {
        return ExplainedBlockReason(
            reason = reason,
            category = BlockReasonCategory.DENYLIST,
            title = rawName.ifBlank { "Denylist" },
            explanation = if (isEnglish) {
                "Blocked because this domain or a parent wildcard matches an active rule in your custom Denylist."
            } else {
                "Diblokir karena domain ini atau induknya cocok dengan aturan aktif di Denylist Anda."
            },
        )
    }

    if (rawId.equals("allowlist", ignoreCase = true) || rawName.equals("allowlist", ignoreCase = true)) {
        return ExplainedBlockReason(
            reason = reason,
            category = BlockReasonCategory.RULE,
            title = rawName.ifBlank { "Allowlist" },
            explanation = if (isEnglish) {
                "Allowed explicitly by an active rule in your Allowlist."
            } else {
                "Diizinkan secara eksplisit oleh aturan aktif di Allowlist Anda."
            },
        )
    }

    val blocklistOption = catalog.blocklists.firstOrNull {
        it.id.equals(strippedId, ignoreCase = true) ||
            it.id.equals(rawId, ignoreCase = true) ||
            it.name.equals(rawName, ignoreCase = true) ||
            it.nameEn?.equals(rawName, ignoreCase = true) == true
    }
    if (blocklistOption != null || prefix == "blocklist") {
        val desc = blocklistOption?.let {
            listOfNotNull(
                it.localizedDescription(isEnglish).takeIf { s -> s.isNotBlank() },
                it.localizedImpact(isEnglish).takeIf { s -> s.isNotBlank() },
            ).joinToString(" · ").takeIf { s -> s.isNotBlank() }
        } ?: if (isEnglish) {
            "Matched a rule in the subscribed DNS blocklist ($rawName)."
        } else {
            "Cocok dengan entri pada blocklist DNS ($rawName)."
        }
        return ExplainedBlockReason(
            reason = reason,
            category = BlockReasonCategory.BLOCKLIST,
            title = blocklistOption?.localizedName(isEnglish) ?: rawName.ifBlank { strippedId },
            explanation = desc,
        )
    }

    val nativeOption = catalog.natives.firstOrNull {
        it.id.equals(strippedId, ignoreCase = true) ||
            it.id.equals(rawId, ignoreCase = true) ||
            it.name.equals(rawName, ignoreCase = true) ||
            it.nameEn?.equals(rawName, ignoreCase = true) == true
    }
    if (nativeOption != null || prefix == "native") {
        val desc = nativeOption?.let {
            listOfNotNull(
                it.localizedDescription(isEnglish).takeIf { s -> s.isNotBlank() },
                it.localizedImpact(isEnglish).takeIf { s -> s.isNotBlank() },
            ).joinToString(" · ").takeIf { s -> s.isNotBlank() }
        } ?: if (isEnglish) {
            "Blocked by NextDNS Native Tracking Protection for OS/device telemetry."
        } else {
            "Diblokir oleh Native Tracking Protection untuk telemetri sistem atau vendor."
        }
        return ExplainedBlockReason(
            reason = reason,
            category = BlockReasonCategory.NATIVE_TRACKER,
            title = nativeOption?.localizedName(isEnglish) ?: rawName.ifBlank { strippedId },
            explanation = desc,
        )
    }

    val parentalOption = (catalog.parentalCategories + catalog.parentalServices).firstOrNull {
        it.id.equals(strippedId, ignoreCase = true) ||
            it.id.equals(rawId, ignoreCase = true) ||
            it.name.equals(rawName, ignoreCase = true) ||
            it.nameEn?.equals(rawName, ignoreCase = true) == true
    }
    if (parentalOption != null || prefix in setOf("parental", "category", "service")) {
        val desc = parentalOption?.localizedDescription(isEnglish)?.takeIf { it.isNotBlank() }
            ?: if (isEnglish) {
                "Blocked by an active Parental Control category, app service, or Recreation Time schedule."
            } else {
                "Diblokir oleh kategori, layanan, atau jadwal waktu istirahat Parental Control."
            }
        return ExplainedBlockReason(
            reason = reason,
            category = BlockReasonCategory.PARENTAL,
            title = parentalOption?.localizedName(isEnglish) ?: rawName.ifBlank { strippedId },
            explanation = desc,
        )
    }

    if (prefix == "tld") {
        return ExplainedBlockReason(
            reason = reason,
            category = BlockReasonCategory.SECURITY,
            title = rawName.ifBlank { ".${strippedId.lowercase(Locale.ROOT)}" },
            explanation = if (isEnglish) {
                "Blocked because this top-level domain (.$strippedId) is on your Security TLD blocklist."
            } else {
                "Diblokir karena ekstensi domain (.$strippedId) masuk daftar TLD yang diblokir di Keamanan."
            },
        )
    }

    val feature = catalog.features.firstOrNull {
        it.key.equals(strippedId, ignoreCase = true) ||
            it.key.equals(rawId, ignoreCase = true) ||
            it.title.equals(rawName, ignoreCase = true) ||
            it.titleEn?.equals(rawName, ignoreCase = true) == true
    }
    if (feature != null || prefix == "security") {
        val category = when (feature?.section?.lowercase(Locale.ROOT)) {
            "parentalcontrol" -> BlockReasonCategory.PARENTAL
            "privacy" -> BlockReasonCategory.BLOCKLIST
            else -> BlockReasonCategory.SECURITY
        }
        val desc = feature?.let {
            listOfNotNull(
                it.localizedDescription(isEnglish).takeIf { s -> s.isNotBlank() },
                it.localizedImpact(isEnglish).takeIf { s -> s.isNotBlank() },
            ).joinToString(" · ").takeIf { s -> s.isNotBlank() }
        }
        return ExplainedBlockReason(
            reason = reason,
            category = category,
            title = feature?.localizedTitle(isEnglish) ?: rawName.ifBlank { strippedId },
            explanation = desc,
        )
    }

    return ExplainedBlockReason(
        reason = reason,
        category = BlockReasonCategory.RULE,
        title = rawName.ifBlank { rawId },
        explanation = null,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WhyBlockedSheet(
    entry: DnsLogEntry,
    catalog: FeatureCatalog,
    allowlist: List<DomainRule>,
    canEdit: Boolean,
    onAllowDomain: (String) -> Unit,
    onBlockDomain: (String) -> Unit,
    onCopyDomain: (String) -> Unit,
    onFilterByReason: (LogReason) -> Unit,
    onDismiss: () -> Unit,
    onViewAllowlistRule: (String) -> Unit = {},
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showMoreActions by remember(entry) { mutableStateOf(false) }
    var showTechnicalDetails by remember(entry) { mutableStateOf(false) }

    val explanation = remember(entry, catalog, isEnglish) {
        buildDomainBlockExplanation(entry = entry, catalog = catalog, isEnglish = isEnglish)
    }
    val exactLower = explanation.exactDomain.lowercase(Locale.ROOT)
    val rootLower = explanation.rootDomain?.lowercase(Locale.ROOT)
    val rulesByDomain = remember(allowlist) { allowlist.associateBy { it.id.lowercase(Locale.ROOT) } }
    val exactRule = rulesByDomain[exactLower]
    val rootRule = rootLower?.let(rulesByDomain::get)
    val isExactAllowed = exactRule?.active == true
    val isRootAllowed = rootRule?.active == true
    val relatedRule = findRelatedAllowlistRule(entry, rulesByDomain)

    val (dotColor, statusText) = when {
        entry.isBlocked -> MaterialTheme.colorScheme.error to strings.logStatusBlocked
        entry.isAllowed -> semantic.success to strings.logStatusAllowed
        entry.isError -> semantic.warning to strings.logStatusError
        entry.isRewritten -> MaterialTheme.colorScheme.tertiary to strings.logStatusRewritten
        entry.isRelayed -> MaterialTheme.colorScheme.primary to strings.logStatusRelayed
        else -> MaterialTheme.colorScheme.outlineVariant to strings.logStatusNormal
    }

    val techDetails = remember(entry, strings) {
        buildList {
            entry.protocol?.takeIf { it.isNotBlank() }?.let { proto ->
                val enc = when (entry.encrypted) {
                    true -> " (${strings.logDetailEncrypted})"
                    false -> " (${strings.logDetailPlain})"
                    null -> ""
                }
                add("${strings.logDetailProtocol}: $proto$enc")
            }
            entry.queryType?.takeIf { it.isNotBlank() }?.let { add("${strings.logDetailType}: $it") }
            if (entry.dnssec == true) add("DNSSEC")
            entry.matched?.takeIf { it.isNotBlank() && !it.equals(entry.domain, ignoreCase = true) }?.let {
                add("${strings.logDetailMatched}: $it")
            }
            entry.tracker?.takeIf { it.isNotBlank() }?.let { add("${strings.logDetailTracker}: $it") }
            explanation.rootDomain?.let { add("${strings.logDetailRoot}: $it") }
            entry.clientIp?.takeIf { it.isNotBlank() }?.let { add("${strings.logDetailIp}: $it") }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NextDnsThemeTokens.screenHorizontal)
                .padding(bottom = NextDnsThemeTokens.sheetBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = if (entry.isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (entry.isBlocked) strings.whyBlockedMenuTitle else strings.queryDetailsMenuTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }

            TonalGroup {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.domain,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onCopyDomain(explanation.exactDomain) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyLogDomain)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusDot(color = dotColor)
                        val meta = listOfNotNull(
                            statusText,
                            formatLogTimestamp(entry.timestamp, isEnglish),
                            entry.deviceName?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (explanation.reasons.isEmpty() && entry.isBlocked) {
                TonalGroup {
                    Text(
                        text = strings.whyBlockedNoReasonHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            } else if (explanation.reasons.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SectionHeader(
                        title = if (entry.isBlocked) strings.whyBlockedReasonsTitle else strings.logQueryReasonsTitle,
                    )
                    TonalGroup {
                        explanation.reasons.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = strings.whyBlockedFilterByReason) {
                                        onFilterByReason(item.reason)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = item.category.localizedLabel(strings),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = strings.whyBlockedFilterByReason,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (idx < explanation.reasons.lastIndex) {
                                GroupDivider()
                            }
                        }
                    }
                }
            }

            if (relatedRule != null) {
                Text(
                    text = "${relatedRule.id} · ${if (relatedRule.active) strings.whyBlockedAlreadyAllowed else strings.pausedNotDeleted}",
                    style = MaterialTheme.typography.bodySmall,
                )
                ActionButton(
                    text = strings.viewInAllowlistAction,
                    onClick = {
                        onDismiss()
                        onViewAllowlistRule(relatedRule.id)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (canEdit && entry.isBlocked && relatedRule == null) {
                ActionButton(
                    text = String.format(Locale.ROOT, strings.whyBlockedAllowExactFormat, explanation.exactDomain),
                    onClick = {
                        onAllowDomain(explanation.exactDomain)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.CheckCircleOutline,
                )
            }

            val canAddExactException = !isExactAllowed &&
                (!entry.isBlocked || (relatedRule != null && exactRule == null && !relatedRule.active))
            val hasMoreActions = canEdit && (explanation.rootDomain != null || !entry.isBlocked || canAddExactException)
            if (hasMoreActions || techDetails.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasMoreActions) {
                        TextButton(onClick = { showMoreActions = !showMoreActions }) {
                            Text(if (showMoreActions) strings.whyBlockedFewerActions else strings.whyBlockedMoreActions)
                            Icon(
                                imageVector = if (showMoreActions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (techDetails.isNotEmpty()) {
                        TextButton(onClick = { showTechnicalDetails = !showTechnicalDetails }) {
                            Text(strings.logQueryTechnicalDetails)
                            Icon(
                                imageVector = if (showTechnicalDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (hasMoreActions && showMoreActions) {
                if (canAddExactException) {
                    ActionButton(
                        text = String.format(Locale.ROOT, strings.whyBlockedAllowExactFormat, explanation.exactDomain),
                        onClick = {
                            onAllowDomain(explanation.exactDomain)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = ActionButtonStyle.OUTLINED,
                    )
                }
                explanation.rootDomain?.let { root ->
                    Text(
                        text = strings.whyBlockedRootNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ActionButton(
                        text = if (isRootAllowed) {
                            "$root · ${strings.whyBlockedAlreadyAllowed}"
                        } else {
                            String.format(Locale.ROOT, strings.whyBlockedAllowRootFormat, root)
                        },
                        onClick = {
                            onAllowDomain(root)
                            onDismiss()
                        },
                        enabled = !isRootAllowed,
                        modifier = Modifier.fillMaxWidth(),
                        style = ActionButtonStyle.OUTLINED,
                    )
                }
                if (!entry.isBlocked) {
                    ActionButton(
                        text = strings.blockInDenylist,
                        onClick = {
                            onBlockDomain(explanation.exactDomain)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = ActionButtonStyle.OUTLINED,
                    )
                }
            }

            if (techDetails.isNotEmpty() && showTechnicalDetails) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    techDetails.forEach { detail ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun BlockReasonCategory.localizedLabel(strings: AppStrings): String = when (this) {
    BlockReasonCategory.BLOCKLIST -> strings.whyBlockedCategoryBlocklist
    BlockReasonCategory.SECURITY -> strings.whyBlockedCategorySecurity
    BlockReasonCategory.NATIVE_TRACKER -> strings.whyBlockedCategoryNative
    BlockReasonCategory.PARENTAL -> strings.whyBlockedCategoryParental
    BlockReasonCategory.DENYLIST -> strings.whyBlockedCategoryDenylist
    BlockReasonCategory.RULE -> strings.whyBlockedCategoryRule
}
