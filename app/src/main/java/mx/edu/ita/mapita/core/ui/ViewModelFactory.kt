package mx.edu.ita.mapita.core.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import mx.edu.ita.mapita.MapitaApp
import mx.edu.ita.mapita.di.AppContainer

/**
 * Obtiene un ViewModel construido con las dependencias del [AppContainer].
 *
 * ```
 * val vm = mapitaViewModel { c, _ -> LoginViewModel(c.authRepository, c.sessionRepository) }
 * ```
 */
@Composable
inline fun <reified VM : ViewModel> mapitaViewModel(
    key: String? = null,
    crossinline create: (AppContainer, SavedStateHandle) -> VM,
): VM = viewModel(
    key = key,
    factory = viewModelFactory {
        initializer {
            val app = this[APPLICATION_KEY] as MapitaApp
            create(app.container, createSavedStateHandle())
        }
    },
)
