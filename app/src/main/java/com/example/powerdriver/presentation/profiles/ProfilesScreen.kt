package com.example.powerdriver.presentation.profiles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.powerdriver.domain.model.CarProfile
import com.example.powerdriver.ui.theme.AccentBlue
import com.example.powerdriver.ui.theme.CardBorder
import com.example.powerdriver.ui.theme.DarkBackground
import com.example.powerdriver.ui.theme.DarkSurface
import com.example.powerdriver.ui.theme.GaugeYellow
import com.example.powerdriver.ui.theme.PowerDriverDimens
import com.example.powerdriver.ui.theme.PowerDriverTheme
import com.example.powerdriver.ui.theme.TextSecondary

@Composable
fun ProfilesScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProfilesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProfilesContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onActivateProfile = viewModel::onActivateProfile,
        onShowCreateDialog = viewModel::onShowCreateDialog,
        onShowEditDialog = viewModel::onShowEditDialog,
        onShowDeleteDialog = viewModel::onShowDeleteDialog,
        onDismissDialog = viewModel::onDismissDialog,
        onDialogNameChanged = viewModel::onDialogNameChanged,
        onConfirmCreate = viewModel::onConfirmCreate,
        onConfirmEdit = viewModel::onConfirmEdit,
        onConfirmDelete = viewModel::onConfirmDelete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfilesContent(
    uiState: ProfilesUiState,
    onNavigateBack: () -> Unit,
    onActivateProfile: (Long) -> Unit,
    onShowCreateDialog: () -> Unit,
    onShowEditDialog: (CarProfile) -> Unit,
    onShowDeleteDialog: (CarProfile) -> Unit,
    onDismissDialog: () -> Unit,
    onDialogNameChanged: (String) -> Unit,
    onConfirmCreate: (String) -> Unit,
    onConfirmEdit: (CarProfile, String) -> Unit,
    onConfirmDelete: (Long) -> Unit,
) {
    Scaffold(
        containerColor = DarkBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onShowCreateDialog,
                containerColor = AccentBlue,
                contentColor = DarkBackground,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create profile")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            TopAppBar(
                title = { Text("Car Profiles") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )

            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.profiles, key = { it.id }) { profile ->
                    ProfileCard(
                        profile = profile,
                        onActivate = { onActivateProfile(profile.id) },
                        onEdit = { onShowEditDialog(profile) },
                        onDelete = { onShowDeleteDialog(profile) },
                    )
                }

                if (uiState.profiles.isEmpty()) {
                    item {
                        Text(
                            text = "No car profiles yet. Tap + to create one.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    when (val dialog = uiState.dialogState) {
        is ProfileDialogState.Create -> {
            ProfileNameDialog(
                title = "New Profile",
                name = dialog.name,
                onNameChanged = onDialogNameChanged,
                onConfirm = { onConfirmCreate(dialog.name) },
                onDismiss = onDismissDialog,
            )
        }
        is ProfileDialogState.Edit -> {
            ProfileNameDialog(
                title = "Rename Profile",
                name = dialog.name,
                onNameChanged = onDialogNameChanged,
                onConfirm = { onConfirmEdit(dialog.profile, dialog.name) },
                onDismiss = onDismissDialog,
            )
        }
        is ProfileDialogState.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = onDismissDialog,
                containerColor = DarkSurface,
                title = { Text("Delete Profile") },
                text = {
                    Text(
                        "Delete \"${dialog.profile.name}\"? This cannot be undone.",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                confirmButton = {
                    TextButton(onClick = { onConfirmDelete(dialog.profile.id) }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDialog) {
                        Text("Cancel", color = TextSecondary)
                    }
                },
            )
        }
        ProfileDialogState.Hidden -> {}
    }
}

@Composable
private fun ProfileCard(
    profile: CarProfile,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val shape = RoundedCornerShape(PowerDriverDimens.widgetCornerRadius)
    val borderColor = if (profile.isActive) AccentBlue else CardBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DarkSurface)
            .border(PowerDriverDimens.cardBorderWidth, borderColor, shape)
            .clickable(onClick = onActivate)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(CardBorder),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.DirectionsCar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (profile.isActive) {
                Text(
                    text = "ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentBlue,
                    letterSpacing = 1.sp,
                )
            }
            Text(
                text = "Upshift ${profile.upshiftRpm} · Downshift ${profile.downshiftRpm} · Redline ${profile.redlineRpm}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Edit",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Delete",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        RadioButton(
            selected = profile.isActive,
            onClick = onActivate,
            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue),
        )
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    name: String,
    onNameChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChanged,
                label = { Text("Profile name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentBlue,
                    cursorColor = AccentBlue,
                    focusedLabelColor = AccentBlue,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = name.isNotBlank()) {
                Text("Save", color = if (name.isNotBlank()) AccentBlue else TextSecondary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
private fun ProfilesPreview() {
    PowerDriverTheme {
        ProfilesContent(
            uiState = ProfilesUiState(
                profiles = listOf(
                    CarProfile(id = 1, name = "Citroën C1 1.0L", isActive = true),
                    CarProfile(id = 2, name = "Honda Civic 1.5T", upshiftRpm = 4000, downshiftRpm = 2000, redlineRpm = 7000),
                ),
            ),
            onNavigateBack = {},
            onActivateProfile = {},
            onShowCreateDialog = {},
            onShowEditDialog = {},
            onShowDeleteDialog = {},
            onDismissDialog = {},
            onDialogNameChanged = {},
            onConfirmCreate = {},
            onConfirmEdit = { _, _ -> },
            onConfirmDelete = {},
        )
    }
}
