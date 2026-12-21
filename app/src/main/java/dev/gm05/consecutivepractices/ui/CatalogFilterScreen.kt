package dev.gm05.consecutivepractices.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.gm05.consecutivepractices.R
import dev.gm05.consecutivepractices.domain.CatalogFilters

private val generations = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX")

@Composable
internal fun CatalogFilterScreen(filters: CatalogFilters, onApply: (CatalogFilters) -> Unit) {
    var query by rememberSaveable { mutableStateOf(filters.query) }
    var type by rememberSaveable { mutableStateOf(filters.type) }
    var generation by rememberSaveable { mutableStateOf(filters.generation) }
    val all = stringResource(R.string.filter_all)
    val types = pokemonTypeLabels.map { (id, label) -> id to stringResource(label) }
        .sortedBy { it.second }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.filter_query)) },
            placeholder = { Text(stringResource(R.string.filter_query_example)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
        FilterDropdown(
            selected = type,
            options = listOf(null to all) + types,
            label = stringResource(R.string.filter_type),
            onSelect = { type = it },
        )
        FilterDropdown(
            selected = generation,
            options = listOf(null to all) + generations.mapIndexed { index, name -> index + 1 to name },
            label = stringResource(R.string.filter_generation),
            onSelect = { generation = it },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(
                enabled = CatalogFilters(query, type, generation).isActive,
                onClick = {
                    query = ""
                    type = null
                    generation = null
                },
            ) {
                Text(stringResource(R.string.filter_reset))
            }
            Button(onClick = { onApply(CatalogFilters(query, type, generation)) }) {
                Text(stringResource(R.string.filter_apply))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> FilterDropdown(
    selected: T,
    options: List<Pair<T, String>>,
    label: String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second.orEmpty(),
            onValueChange = {},
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}
