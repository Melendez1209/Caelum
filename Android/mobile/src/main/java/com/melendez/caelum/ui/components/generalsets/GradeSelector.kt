package com.melendez.caelum.ui.components.generalsets

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.melendez.caelum.R
import com.melendez.caelum.ui.components.Haptics.select
import com.melendez.caelum.ui.components.rememberEnabledHaptics
import com.melendez.caelum.util.llm.StudentGrade

/** Dropdown for the school year, shared by onboarding and general settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeSelector(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = rememberEnabledHaptics()
    val label = if (selected == StudentGrade.NONE) {
        stringResource(R.string.grade_none)
    } else {
        stringResource(StudentGrade.label(selected))
    }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = { Text(text = stringResource(R.string.grade)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf(StudentGrade.NONE) + StudentGrade.ALL).forEach { grade ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (grade == StudentGrade.NONE) {
                                stringResource(R.string.grade_none)
                            } else {
                                stringResource(StudentGrade.label(grade))
                            }
                        )
                    },
                    onClick = {
                        haptics?.select()
                        onSelect(grade)
                        expanded = false
                    }
                )
            }
        }
    }
}
