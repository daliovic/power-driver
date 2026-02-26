package com.example.powerdriver.presentation.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.powerdriver.domain.model.CarProfile
import com.example.powerdriver.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfilesUiState(
    val profiles: List<CarProfile> = emptyList(),
    val dialogState: ProfileDialogState = ProfileDialogState.Hidden,
)

sealed interface ProfileDialogState {
    data object Hidden : ProfileDialogState
    data class Create(val name: String = "") : ProfileDialogState
    data class Edit(val profile: CarProfile, val name: String = profile.name) : ProfileDialogState
    data class ConfirmDelete(val profile: CarProfile) : ProfileDialogState
}

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilesUiState())
    val uiState: StateFlow<ProfilesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            profileRepository.ensureDefaultProfile()
        }
        viewModelScope.launch {
            profileRepository.profiles.collect { profiles ->
                _uiState.update { it.copy(profiles = profiles) }
            }
        }
    }

    fun onShowCreateDialog() {
        _uiState.update { it.copy(dialogState = ProfileDialogState.Create()) }
    }

    fun onShowEditDialog(profile: CarProfile) {
        _uiState.update { it.copy(dialogState = ProfileDialogState.Edit(profile)) }
    }

    fun onShowDeleteDialog(profile: CarProfile) {
        _uiState.update { it.copy(dialogState = ProfileDialogState.ConfirmDelete(profile)) }
    }

    fun onDismissDialog() {
        _uiState.update { it.copy(dialogState = ProfileDialogState.Hidden) }
    }

    fun onDialogNameChanged(name: String) {
        _uiState.update { state ->
            when (val dialog = state.dialogState) {
                is ProfileDialogState.Create -> state.copy(dialogState = dialog.copy(name = name))
                is ProfileDialogState.Edit -> state.copy(dialogState = dialog.copy(name = name))
                else -> state
            }
        }
    }

    fun onConfirmCreate(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = profileRepository.createProfile(name.trim())
            if (_uiState.value.profiles.isEmpty()) {
                profileRepository.setActiveProfileId(id)
            }
        }
        _uiState.update { it.copy(dialogState = ProfileDialogState.Hidden) }
    }

    fun onConfirmEdit(profile: CarProfile, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            profileRepository.updateProfile(profile.copy(name = newName.trim()))
        }
        _uiState.update { it.copy(dialogState = ProfileDialogState.Hidden) }
    }

    fun onConfirmDelete(id: Long) {
        viewModelScope.launch {
            profileRepository.deleteProfile(id)
        }
        _uiState.update { it.copy(dialogState = ProfileDialogState.Hidden) }
    }

    fun onActivateProfile(id: Long) {
        viewModelScope.launch {
            profileRepository.setActiveProfileId(id)
        }
    }
}
