package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.storage.PreferencesStore
import id.ridhozahrann.nextdns.core.util.KeyedDebouncer
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideRepository
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

internal suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Result.failure(t)
    }
}

/**
 * Shared internal contract connecting [MainViewModel] with its extracted domain controllers.
 */
internal interface MainViewModelHost {
    val scope: CoroutineScope
    val uiStateFlow: MutableStateFlow<AppUiState>
    val eventsFlow: MutableSharedFlow<UiEvent>
    val repository: NextDnsRepository
    val prefsStore: PreferencesStore
    val guideRepository: YokoffingGuideRepository
    val debouncer: KeyedDebouncer
    val pendingBaselines: MutableMap<String, Boolean>
    val clockMillis: () -> Long

    fun currentApiKey(): String?
    fun currentProfileSessionId(): Long
    fun isEn(): Boolean
    fun apiLocale(): String
    fun s(): AppStrings
    fun requireEditableProfile(): NextDnsProfile?
    fun isCurrentSession(profileId: String, sessionId: Long): Boolean

    fun profileAction(profileId: String, sessionId: Long, action: () -> Unit): () -> Unit = {
        if (isCurrentSession(profileId, sessionId)) action()
    }

    fun launchProfileMutation(block: suspend CoroutineScope.() -> Unit): Job
    suspend fun executeResilientMutation(block: suspend () -> Unit)

    fun markSaving()
    fun clearSavingIfIdle()
    fun markSaved(label: String? = null)
    fun markError()

    fun loadAllForActiveProfile()
    fun invalidateLogData()
    fun cancelTroubleshooterJobs()
    fun recordPreApplySnapshot(
        profileId: String,
        labelId: String,
        labelEn: String,
        config: ProfileFullConfig,
    ): List<ProfileSnapshotSummary>

    fun recordLastChange(kind: String, id: String, enabled: Boolean, title: String)
    fun clearLastChange()

    fun domainListFor(type: DomainListType): List<DomainRule>
    fun setDomainListFor(type: DomainListType, rules: List<DomainRule>)
    fun applyDomainActiveInMemory(type: DomainListType, domain: String, active: Boolean)
    fun currentSectionBoolValue(section: String, key: String): Boolean
}
