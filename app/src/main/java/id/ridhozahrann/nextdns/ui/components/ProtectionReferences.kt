package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo

@Composable
internal fun ProtectionReferences(
    selectedReference: GuideReferenceRepo?,
    onSelectReference: (GuideReferenceRepo?) -> Unit,
) {
    val strings = LocalStrings.current
    val choices = listOf(
        Triple(GuideReferenceRepo.YOKOFFING, GuideReferenceRepo.YOKOFFING.displayName, strings.presetYokoffingGuideDescription),
        Triple(GuideReferenceRepo.KHANH, GuideReferenceRepo.KHANH.displayName, strings.presetKhanhGuideDescription),
        Triple(null, strings.customProtectionTitle, strings.customProtectionDescription),
    )
    TonalGroup {
        Column(modifier = Modifier.selectableGroup()) {
            choices.forEachIndexed { index, (repo, title, description) ->
                if (index > 0) GroupDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selectedReference == repo,
                            onClick = { onSelectReference(repo) },
                            role = Role.RadioButton,
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = selectedReference == repo, onClick = null)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
