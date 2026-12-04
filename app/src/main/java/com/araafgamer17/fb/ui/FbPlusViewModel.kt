package com.araafgamer17.fb.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.araafgamer17.fb.R
import com.araafgamer17.fb.data.AppFilesStorage
import com.araafgamer17.fb.data.BarPosition
import com.araafgamer17.fb.data.FbPlusSettings
import com.araafgamer17.fb.data.MessengerMode
import com.araafgamer17.fb.data.PreferencesRepository
import com.araafgamer17.fb.data.ThemeMode
import com.araafgamer17.fb.data.UserAgentProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WebUiState(
    val currentUrl: String = "https://m.facebook.com/",
    val pageTitle: String = "FB+",
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isOfflineError: Boolean = false,
    val errorDescription: String? = null,
)

data class LongPressTarget(
    val imageUrl: String? = null,
    val linkUrl: String? = null,
)

sealed interface FbPlusEvent {
    data class ShowMessage(val textResId: Int) : FbPlusEvent
    data class LoadUrl(val url: String) : FbPlusEvent
    data object Reload : FbPlusEvent
    data object GoBack : FbPlusEvent
    data object GoForward : FbPlusEvent
    data object ScrollToTop : FbPlusEvent
    data object ReapplyInjection : FbPlusEvent
    data object ClearCache : FbPlusEvent
    data object ClearCookiesAndSession : FbPlusEvent
}

class FbPlusViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PreferencesRepository(application.applicationContext)

    val settings: StateFlow<FbPlusSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FbPlusSettings(),
    )

    private val _webUiState = MutableStateFlow(WebUiState())
    val webUiState: StateFlow<WebUiState> = _webUiState.asStateFlow()

    private val _longPressTarget = MutableStateFlow<LongPressTarget?>(null)
    val longPressTarget: StateFlow<LongPressTarget?> = _longPressTarget.asStateFlow()

    private val _events = MutableSharedFlow<FbPlusEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    fun onPageStarted(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
        _webUiState.update {
            it.copy(
                currentUrl = url ?: it.currentUrl,
                isLoading = true,
                isOfflineError = false,
                errorDescription = null,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onPageFinished(url: String?, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        _webUiState.update {
            it.copy(
                currentUrl = url ?: it.currentUrl,
                pageTitle = title?.takeIf { t -> t.isNotBlank() } ?: "FB+",
                isLoading = false,
                isRefreshing = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onProgressChanged(progress: Int) {
        _webUiState.update {
            it.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress < 100,
                isRefreshing = if (progress >= 95) false else it.isRefreshing,
            )
        }
    }

    fun onTitleReceived(title: String?) {
        if (!title.isNullOrBlank()) {
            _webUiState.update { it.copy(pageTitle = title) }
        }
    }

    fun onVisitedHistoryUpdated(
        url: String?,
        title: String?,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        _webUiState.update {
            it.copy(
                currentUrl = url ?: it.currentUrl,
                pageTitle = title?.takeIf { t -> t.isNotBlank() } ?: it.pageTitle,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onRefreshTriggered() {
        _webUiState.update { it.copy(isRefreshing = true, isOfflineError = false) }
        _events.tryEmit(FbPlusEvent.Reload)
    }

    fun onMainFrameError(description: String?) {
        _webUiState.update {
            it.copy(
                isLoading = false,
                isRefreshing = false,
                isOfflineError = true,
                errorDescription = description,
            )
        }
    }

    fun showLongPressMenu(target: LongPressTarget) {
        _longPressTarget.value = target
    }

    fun dismissLongPressMenu() {
        _longPressTarget.value = null
    }

    fun emitEvent(event: FbPlusEvent) {
        _events.tryEmit(event)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repository.setThemeMode(mode)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch {
        repository.setDynamicColor(enabled)
    }

    fun setWebViewDarkMode(enabled: Boolean) = viewModelScope.launch {
        repository.setWebViewDarkMode(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setBarPosition(position: BarPosition) = viewModelScope.launch {
        repository.setBarPosition(position)
    }

    fun setHideSponsoredPosts(enabled: Boolean) = viewModelScope.launch {
        repository.setHideSponsoredPosts(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setHideStories(enabled: Boolean) = viewModelScope.launch {
        repository.setHideStories(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setHideReels(enabled: Boolean) = viewModelScope.launch {
        repository.setHideReels(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setHidePeopleYouMayKnow(enabled: Boolean) = viewModelScope.launch {
        repository.setHidePeopleYouMayKnow(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setHideAppInstallBanners(enabled: Boolean) = viewModelScope.launch {
        repository.setHideAppInstallBanners(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setRecentPostsFirst(enabled: Boolean) = viewModelScope.launch {
        repository.setRecentPostsFirst(enabled)
    }

    fun setCenterPostText(enabled: Boolean) = viewModelScope.launch {
        repository.setCenterPostText(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setExtraPostSpacing(enabled: Boolean) = viewModelScope.launch {
        repository.setExtraPostSpacing(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setHideWebHeader(enabled: Boolean) = viewModelScope.launch {
        repository.setHideWebHeader(enabled)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setPullToRefresh(enabled: Boolean) = viewModelScope.launch {
        repository.setPullToRefresh(enabled)
    }

    fun setBasicMode(enabled: Boolean) = viewModelScope.launch {
        repository.setBasicMode(enabled)
    }

    fun setMessengerMode(mode: MessengerMode) = viewModelScope.launch {
        repository.setMessengerMode(mode)
    }

    fun setOpenExternalLinks(enabled: Boolean) = viewModelScope.launch {
        repository.setOpenExternalLinks(enabled)
    }

    fun setSaveDownloadsToAppFolder(enabled: Boolean) = viewModelScope.launch {
        repository.setSaveDownloadsToAppFolder(enabled)
    }

    fun setUserAgentProfile(profile: UserAgentProfile) = viewModelScope.launch {
        repository.setUserAgentProfile(profile)
    }

    fun setCustomUserAgent(ua: String) = viewModelScope.launch {
        repository.setCustomUserAgent(ua)
    }

    fun setCustomCss(css: String) = viewModelScope.launch {
        repository.setCustomCss(css)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun setCustomJs(js: String) = viewModelScope.launch {
        repository.setCustomJs(js)
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
    }

    fun exportScriptsToAppFiles() = viewModelScope.launch(Dispatchers.IO) {
        val current = settings.value
        val exported = AppFilesStorage.exportCustomScripts(
            context = getApplication(),
            customCss = current.customCss,
            customJs = current.customJs,
        )
        if (exported != null) {
            _events.tryEmit(FbPlusEvent.ShowMessage(R.string.msg_scripts_exported))
        }
    }

    fun resetAllSettings(messageResId: Int) = viewModelScope.launch {
        repository.resetAll()
        _events.tryEmit(FbPlusEvent.ReapplyInjection)
        _events.tryEmit(FbPlusEvent.ShowMessage(messageResId))
    }
}
