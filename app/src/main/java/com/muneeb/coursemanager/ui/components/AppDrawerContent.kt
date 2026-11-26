package com.muneeb.coursemanager.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.muneeb.coursemanager.data.formatStageLabel
import com.muneeb.coursemanager.navigation.Routes
import com.muneeb.coursemanager.ui.theme.ThemePalette

private const val SUPPORT_EMAIL = "muneeburrehmanfarooqi@gmail.com"

private fun openSupportEmail(context: Context) {
    val subject = Uri.encode("Notes Manager v2.0 — Feedback")
    val body = Uri.encode("\n\n---\nDevice: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$SUPPORT_EMAIL?subject=$subject&body=$body")
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Support Email", SUPPORT_EMAIL))
        Toast.makeText(context, "Email copied: $SUPPORT_EMAIL", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun AppDrawerContent(
    navController: NavController,
    isDarkMode: Boolean,
    educationLevel: String?,
    partGrade: String?,
    universityMajor: String?,
    currentSemesterId: Long?,
    userName: String?,
    selectedPalette: ThemePalette,
    onPaletteSelected: (ThemePalette) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onItemClick: () -> Unit,
    onPromoteClick: () -> Unit,
    onTransferClick: () -> Unit
) {
    val context = LocalContext.current

    ModalDrawerSheet(
        modifier = Modifier.fillMaxWidth(0.75f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Course Manager",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onItemClick) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close menu"
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            val semesterLabel = when (educationLevel) {
                "UNIVERSITY" -> "Semesters"
                "MATRIC" -> "Subjects (Matric)"
                "INTER" -> "Subjects (Inter)"
                else -> "Semesters"
            }
            val semesterRoute = when {
                educationLevel != null && educationLevel != "UNIVERSITY" && currentSemesterId != null ->
                    Routes.courseList(currentSemesterId)
                educationLevel != null && educationLevel != "UNIVERSITY" ->
                    Routes.EDUCATION_LEVEL
                else ->
                    Routes.SEMESTER_LIST
            }
            val items = listOf(
                semesterLabel to semesterRoute,
                "Notes" to Routes.NOTES_LIST,
                "Timetable" to Routes.TIMETABLE_LIST,
                "To-Do List" to Routes.STUDY_TASK_LIST
            )
            items.forEach { (label, route) ->
                NavigationDrawerItem(
                    label = { Text(label) },
                    selected = false,
                    onClick = {
                        navController.navigate(route) {
                            popUpTo(Routes.SEMESTER_LIST) { inclusive = false }
                        }
                        onItemClick()
                    },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dark Mode",
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = isDarkMode,
                    onCheckedChange = { onToggleDarkMode(it) }
                )
            }

            Text(
                text = "Theme",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { onPaletteSelected(ThemePalette.MONOCHROME) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Mono",
                        fontWeight = if (selectedPalette == ThemePalette.MONOCHROME) FontWeight.Bold else FontWeight.Normal
                    )
                }
                TextButton(
                    onClick = { onPaletteSelected(ThemePalette.PINK) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Pink",
                        fontWeight = if (selectedPalette == ThemePalette.PINK) FontWeight.Bold else FontWeight.Normal
                    )
                }
                TextButton(
                    onClick = { onPaletteSelected(ThemePalette.SLATE) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Slate",
                        fontWeight = if (selectedPalette == ThemePalette.SLATE) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            when {
                educationLevel != null && educationLevel != "UNIVERSITY" -> {
                    Button(
                        onClick = onPromoteClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text("Promote to Next Level")
                    }
                }
                educationLevel == "UNIVERSITY" -> {
                    Button(
                        onClick = onTransferClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text("Change Major")
                    }
                }
            }

            val educationLabel = if (educationLevel == "UNIVERSITY") {
                universityMajor
            } else if (educationLevel != null) {
                formatStageLabel(educationLevel, partGrade)
            } else null

            educationLabel?.let {
                Text(
                    it,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            userName?.let {
                Text(
                    "Hey $it",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        onItemClick()
                        openSupportEmail(context)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = "Contact Us",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Contact Us",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Text(
                    text = "v2.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
    }
}