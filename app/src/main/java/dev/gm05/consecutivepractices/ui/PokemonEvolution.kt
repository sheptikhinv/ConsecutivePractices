package dev.gm05.consecutivepractices.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.gm05.consecutivepractices.R
import dev.gm05.consecutivepractices.domain.EvolutionStage

@Composable
internal fun PokemonEvolution(
    root: EvolutionStage?,
    currentSpecies: String?,
    currentSprite: Any?,
    onEvolutionClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.evolution), style = MaterialTheme.typography.titleMedium)
        if (root == null || root.evolvesTo.isEmpty()) {
            Text(
                stringResource(R.string.evolution_none),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            EvolutionBranch(root, currentSpecies, currentSprite, onEvolutionClick)
        }
    }
}

@Composable
private fun EvolutionBranch(
    stage: EvolutionStage,
    currentSpecies: String?,
    currentSprite: Any?,
    onEvolutionClick: (String) -> Unit,
) {
    val current = stage.species == currentSpecies
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = { onEvolutionClick(stage.species) },
            enabled = !current,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = if (current) colors.primaryContainer else colors.surfaceContainer,
            contentColor = if (current) colors.onPrimaryContainer else colors.onSurface,
        ) {
            Row(
                modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PokemonSprite(if (current) currentSprite else stage.spriteUrl, Modifier.size(44.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stage.name, style = MaterialTheme.typography.titleSmall)
                    if (current) {
                        Text(
                            stringResource(R.string.evolution_current),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                if (!current) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }

        if (stage.evolvesTo.isNotEmpty()) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                VerticalDivider(
                    modifier = Modifier.padding(start = 22.dp, end = 12.dp).fillMaxHeight(),
                    color = colors.outlineVariant,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    stage.evolvesTo.forEach { child ->
                        EvolutionBranch(child, currentSpecies, currentSprite, onEvolutionClick)
                    }
                }
            }
        }
    }
}
