package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.core.util.validateRewriteTarget
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup

internal fun LazyListScope.rewritesControlsSection(
    rewrites: List<DnsRewrite>,
    canEdit: Boolean,
    isEnglish: Boolean,
    strings: AppStrings,
    matchesQuery: (Array<out String?>) -> Boolean,
    onAddRewrite: (
        domain: String,
        content: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit,
    ) -> Unit,
    onDeleteRewrite: (DnsRewrite) -> Unit,
    onCopyText: (String) -> Unit,
) {
    item {
        var domainInput by remember { mutableStateOf("") }
        var targetInput by remember { mutableStateOf("") }
        var rewriteError by remember { mutableStateOf<String?>(null) }

        SectionHeader(
            title = strings.controlRewrites,
            subtitle = strings.rewritesSubtitle,
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (canEdit) {
            TonalGroup {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.addRewriteTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = {
                            domainInput = it
                            rewriteError = null
                        },
                        label = { Text(strings.rewriteDomainLabel) },
                        placeholder = { Text(strings.rewriteDomainPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = {
                            targetInput = it
                            rewriteError = null
                        },
                        label = { Text(strings.rewriteTargetLabel) },
                        placeholder = { Text(strings.rewriteTargetPlaceholder) },
                        singleLine = true,
                        isError = rewriteError != null,
                        supportingText = rewriteError?.let { msg -> { Text(msg) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            val domErr = validateDomain(domainInput, isEnglish = isEnglish, allowBareTld = false)
                            val tgtErr = validateRewriteTarget(targetInput, isEnglish = isEnglish)
                            if (domErr != null) {
                                rewriteError = domErr
                            } else if (tgtErr != null) {
                                rewriteError = tgtErr
                            } else {
                                onAddRewrite(
                                    domainInput,
                                    targetInput,
                                    { err -> rewriteError = err },
                                    {
                                        domainInput = ""
                                        targetInput = ""
                                        rewriteError = null
                                    },
                                )
                            }
                        },
                        enabled = domainInput.isNotBlank() && targetInput.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.addAction)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (rewrites.isEmpty()) {
            TonalGroup {
                Text(
                    text = strings.emptyRewritesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            val filteredRewrites = rewrites.filter { rw ->
                matchesQuery(arrayOf(rw.name, rw.content))
            }
            if (filteredRewrites.isEmpty()) {
                TonalGroup {
                    Text(
                        text = strings.listNoMatchingRulesHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                TonalGroup {
                    filteredRewrites.forEachIndexed { idx, rw ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyText(rw.name) }
                                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = rw.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "→ ${rw.content}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (canEdit) {
                                IconButton(onClick = { onDeleteRewrite(rw) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteRewriteDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (idx < filteredRewrites.lastIndex) {
                            GroupDivider()
                        }
                    }
                }
            }
        }
    }
}
