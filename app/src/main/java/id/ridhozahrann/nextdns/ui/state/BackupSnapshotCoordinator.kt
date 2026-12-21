package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotRecord
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Coordinates JSON backup export/import, live diff previews, local rollback snapshots, and full restores.
 */
internal class BackupSnapshotCoordinator(
    private val host: MainViewModelHost,
) {
    private var compareJob: Job? = null

    fun cancelJobs() {
        compareJob?.cancel()
        compareJob = null
    }

    fun clearProfileComparison() {
        cancelJobs()
        host.uiStateFlow.update {
            it.copy(
                compareLeftProfileId = null,
                compareRightProfileId = null,
                compareLeftConfig = null,
                compareRightConfig = null,
                isLoadingProfileComparison = false,
                profileComparisonError = null,
            )
        }
    }

    fun compareProfiles(leftProfileId: String, rightProfileId: String) {
        val apiKey = host.currentApiKey() ?: return
        val sessionId = host.currentProfileSessionId()
        val activeProfileId = host.uiStateFlow.value.activeProfile?.id
        compareJob?.cancel()
        host.uiStateFlow.update {
            it.copy(
                compareLeftProfileId = leftProfileId,
                compareRightProfileId = rightProfileId,
                compareLeftConfig = null,
                compareRightConfig = null,
                isLoadingProfileComparison = true,
                profileComparisonError = null,
            )
        }
        compareJob = host.scope.launch {
            val result = runCatchingCancellable {
                coroutineScope {
                    val leftDeferred = async { fetchFullProfileConfig(apiKey, leftProfileId) }
                    val rightDeferred = async { fetchFullProfileConfig(apiKey, rightProfileId) }
                    leftDeferred.await() to rightDeferred.await()
                }
            }
            if (activeProfileId != null && !host.isCurrentSession(activeProfileId, sessionId)) {
                return@launch
            }
            result.onSuccess { (leftCfg, rightCfg) ->
                host.uiStateFlow.update {
                    it.copy(
                        compareLeftConfig = leftCfg,
                        compareRightConfig = rightCfg,
                        isLoadingProfileComparison = false,
                        profileComparisonError = null,
                    )
                }
            }.onFailure { err ->
                val msg = (err as? NextDnsException)?.localizedMessage(host.isEn())
                    ?: if (host.isEn()) "Failed to load profile comparison" else "Gagal memuat perbandingan profil"
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingProfileComparison = false,
                        profileComparisonError = msg,
                    )
                }
            }
        }
    }

    private suspend fun fetchFullProfileConfig(apiKey: String, profileId: String): ProfileFullConfig {
        val state = host.uiStateFlow.value
        if (state.activeProfile?.id == profileId && state.hasLoadedProfileData) {
            return ProfileFullConfig(
                security = state.security,
                privacy = state.privacy,
                parentalControl = state.parentalControl,
                settings = state.settings,
                denylist = state.denylist,
                allowlist = state.allowlist,
                rewrites = state.rewrites,
            )
        }
        val locale = host.apiLocale()
        host.repository.getProfileFull(apiKey, profileId, locale = locale)?.let { return it }
        return coroutineScope {
            val secDeferred = async { host.repository.getSecurity(apiKey, profileId) }
            val privDeferred = async { host.repository.getPrivacy(apiKey, profileId) }
            val parDeferred = async { host.repository.getParentalControl(apiKey, profileId) }
            val setDeferred = async { host.repository.getSettings(apiKey, profileId) }
            val denyDeferred = async { host.repository.getDomainList(apiKey, profileId, DomainListType.DENYLIST) }
            val allowDeferred = async { host.repository.getDomainList(apiKey, profileId, DomainListType.ALLOWLIST) }
            val rwDeferred = async { host.repository.getRewrites(apiKey, profileId) }
            ProfileFullConfig(
                security = secDeferred.await(),
                privacy = privDeferred.await(),
                parentalControl = parDeferred.await(),
                settings = setDeferred.await(),
                denylist = denyDeferred.await(),
                allowlist = allowDeferred.await(),
                rewrites = rwDeferred.await(),
            )
        }
    }
    fun exportActiveProfileBackupJson(): String? {
        val state = host.uiStateFlow.value
        val profile = state.activeProfile ?: return null
        if (!state.hasLoadedProfileData) return null
        return ProfileBackupManager.exportToJson(
            profileName = profile.name,
            profileId = profile.id,
            config = ProfileFullConfig(
                security = state.security,
                privacy = state.privacy,
                parentalControl = state.parentalControl,
                settings = state.settings,
                denylist = state.denylist,
                allowlist = state.allowlist,
                rewrites = state.rewrites,
            ),
        )
    }

    fun notifyBackupExportResult(success: Boolean) {
        host.eventsFlow.tryEmit(
            UiEvent.ShowSnackbar(
                if (success) host.s().backupExportedSuccess else host.s().backupExportFailed,
            ),
        )
    }

    fun notifyBackupImportError(message: String) {
        host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(message))
    }

    fun importProfileBackup(
        rawJson: String,
        selectedSections: Set<String>? = null,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (host.requireEditableProfile() == null) {
            onError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val parsed = ProfileBackupManager.parseBackupJson(rawJson).getOrElse {
            val msg = host.s().importInvalidJsonError
            onError(msg)
            host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            return
        }
        val effectiveSections = if (selectedSections != null) {
            parsed.includedSections intersect selectedSections
        } else {
            parsed.includedSections
        }
        if (effectiveSections.isEmpty()) {
            val msg = host.s().importSelectAtLeastOneSection
            onError(msg)
            host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            return
        }
        val srcLabel = parsed.sourceProfileName?.takeIf { it.isNotBlank() }
            ?: parsed.sourceProfileId?.takeIf { it.isNotBlank() }
        val successMsg = if (srcLabel != null) {
            if (host.isEn()) "Restored backup from \"$srcLabel\"" else "Backup dari \"$srcLabel\" dipulihkan"
        } else {
            if (host.isEn()) "Backup restored to active profile" else "Backup dipulihkan ke profil aktif"
        }
        applyFullTargetConfig(
            target = parsed.config,
            includedSections = effectiveSections,
            snapshotLabelId = if (srcLabel != null) "Sebelum impor \"$srcLabel\"" else "Sebelum impor JSON",
            snapshotLabelEn = if (srcLabel != null) "Before import \"$srcLabel\"" else "Before JSON import",
            successMessage = successMsg,
            savedStatusLabel = if (host.isEn()) "Backup restored" else "Backup dipulihkan",
            onError = onError,
            onSuccess = onSuccess,
        )
    }

    fun syncProfileFromComparison(
        sourceProfileId: String,
        sourceProfileName: String,
        sourceConfig: ProfileFullConfig,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        val activeProfile = host.requireEditableProfile()
        if (activeProfile == null) {
            onError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val state = host.uiStateFlow.value
        val prevLeft = state.compareLeftProfileId
        val prevRight = state.compareRightProfileId
        val allSections = setOf(
            "security",
            "privacy",
            "parentalControl",
            "settings",
            "denylist",
            "allowlist",
            "rewrites",
        )
        val successMsg = if (host.isEn()) {
            "Copied settings from \"$sourceProfileName\" to \"${activeProfile.name}\""
        } else {
            "Setelan dari \"$sourceProfileName\" disalin ke \"${activeProfile.name}\""
        }
        applyFullTargetConfig(
            target = sourceConfig,
            includedSections = allSections,
            snapshotLabelId = "Sebelum salin dari \"$sourceProfileName\"",
            snapshotLabelEn = "Before copy from \"$sourceProfileName\"",
            successMessage = successMsg,
            savedStatusLabel = if (host.isEn()) "Profile synced" else "Profil disinkronkan",
            onError = onError,
            onSuccess = {
                val left = prevLeft ?: activeProfile.id
                val right = prevRight ?: sourceProfileId
                compareProfiles(left, right)
                onSuccess()
            },
        )
    }

    fun previewSnapshotDiff(snapshotId: String): ProfileConfigDiffSummary? {
        val state = host.uiStateFlow.value
        val profileId = state.activeProfile?.id ?: return null
        val record = readSnapshotRecordsFor(profileId).firstOrNull { it.id == snapshotId } ?: return null
        val parsed = ProfileBackupManager.parseBackupJson(record.backupJson).getOrNull() ?: return null
        val current = ProfileFullConfig(
            security = state.security,
            privacy = state.privacy,
            parentalControl = state.parentalControl,
            settings = state.settings,
            denylist = state.denylist,
            allowlist = state.allowlist,
            rewrites = state.rewrites,
        )
        return ProfileBackupManager.computeDiffSummary(
            current = current,
            target = parsed.config,
            includedSections = parsed.includedSections,
        )
    }

    fun rollbackToSnapshot(
        snapshotId: String,
        onSuccess: () -> Unit = {},
    ) {
        val profileId = host.requireEditableProfile()?.id ?: return
        val record = readSnapshotRecordsFor(profileId).firstOrNull { it.id == snapshotId } ?: return
        val parsed = ProfileBackupManager.parseBackupJson(record.backupJson).getOrElse {
            host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().undoFailedMessage))
            return
        }
        val label = if (host.isEn()) record.labelEn else record.labelId
        applyFullTargetConfig(
            target = parsed.config,
            includedSections = parsed.includedSections,
            snapshotLabelId = null,
            snapshotLabelEn = null,
            successMessage = if (host.isEn()) {
                "Restored snapshot: $label"
            } else {
                "Dipulihkan ke snapshot: $label"
            },
            savedStatusLabel = if (host.isEn()) "Snapshot restored" else "Snapshot dipulihkan",
            onSuccess = onSuccess,
        )
    }

    fun deleteSnapshot(snapshotId: String) {
        val profileId = host.requireEditableProfile()?.id ?: return
        val remaining = readSnapshotRecordsFor(profileId).filterNot { it.id == snapshotId }
        val serialized = if (remaining.isEmpty()) null else ProfileBackupManager.serializeHistory(remaining)
        host.prefsStore.writeProfileSnapshotsJson(profileId, serialized)
        host.uiStateFlow.update { it.copy(profileSnapshots = remaining.map(ProfileSnapshotRecord::toSummary)) }
    }

    fun readSnapshotRecordsFor(profileId: String): List<ProfileSnapshotRecord> =
        ProfileBackupManager.parseHistory(host.prefsStore.readProfileSnapshotsJson(profileId))

    fun loadSnapshotSummariesFor(profileId: String): List<ProfileSnapshotSummary> =
        readSnapshotRecordsFor(profileId).map(ProfileSnapshotRecord::toSummary)

    fun recordPreApplySnapshot(
        profileId: String,
        labelId: String,
        labelEn: String,
        config: ProfileFullConfig,
    ): List<ProfileSnapshotSummary> {
        val profile = host.uiStateFlow.value.profiles.firstOrNull { it.id == profileId }
            ?: host.uiStateFlow.value.activeProfile
        val json = ProfileBackupManager.exportToJson(
            profileName = profile?.name,
            profileId = profileId,
            config = config,
        )
        val existing = readSnapshotRecordsFor(profileId)
        val now = System.currentTimeMillis()
        val entry = ProfileSnapshotRecord(
            id = "${now}_${System.nanoTime()}",
            timestampMillis = now,
            labelId = labelId,
            labelEn = labelEn,
            backupJson = json,
        )
        val updated = (listOf(entry) + existing).take(ProfileBackupManager.MAX_SNAPSHOTS_PER_PROFILE)
        host.prefsStore.writeProfileSnapshotsJson(profileId, ProfileBackupManager.serializeHistory(updated))
        return updated.map(ProfileSnapshotRecord::toSummary)
    }

    private fun applyFullTargetConfig(
        target: ProfileFullConfig,
        includedSections: Set<String>,
        snapshotLabelId: String?,
        snapshotLabelEn: String?,
        successMessage: String,
        savedStatusLabel: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (host.uiStateFlow.value.isApplyingGuidePreset) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        host.debouncer.cancelAll()
        host.pendingBaselines.clear()

        val state = host.uiStateFlow.value
        val prevSec = state.security
        val prevPriv = state.privacy
        val prevPar = state.parentalControl
        val prevSet = state.settings
        val prevDeny = state.denylist
        val prevAllow = state.allowlist
        val prevRewrites = state.rewrites

        val hasSec = "security" in includedSections
        val hasPriv = "privacy" in includedSections
        val hasPar = "parentalControl" in includedSections
        val hasSet = "settings" in includedSections
        val hasDeny = "denylist" in includedSections
        val hasAllow = "allowlist" in includedSections
        val hasRewrites = "rewrites" in includedSections

        val secToggleUpdates = if (hasSec) {
            ProfileBackupManager.computeToggleDiff(
                current = prevSec.boolToggles,
                target = target.security.boolToggles,
                excludedKeys = SecurityConfig.DEPRECATED_NOOP_KEYS,
            )
        } else {
            emptyMap()
        }
        val prevTlds = prevSec.normalizedTldSet()
        val targetTlds = target.security.normalizedTldSet()
        val tldsToAdd = if (hasSec) (targetTlds - prevTlds).sorted() else emptyList()
        val tldsToRemove = if (hasSec) (prevTlds - targetTlds).sorted() else emptyList()

        val privToggleUpdates = if (hasPriv) {
            ProfileBackupManager.computeToggleDiff(prevPriv.boolToggles, target.privacy.boolToggles)
        } else {
            emptyMap()
        }
        val blToAdd = if (hasPriv) (target.privacy.activeBlocklistIds - prevPriv.activeBlocklistIds).sorted() else emptyList()
        val blToRemove = if (hasPriv) (prevPriv.activeBlocklistIds - target.privacy.activeBlocklistIds).sorted() else emptyList()
        val nativeToAdd = if (hasPriv) (target.privacy.activeNativeIds - prevPriv.activeNativeIds).sorted() else emptyList()
        val nativeToRemove = if (hasPriv) (prevPriv.activeNativeIds - target.privacy.activeNativeIds).sorted() else emptyList()

        val parToggleUpdates = if (hasPar) {
            ProfileBackupManager.computeToggleDiff(prevPar.boolToggles, target.parentalControl.boolToggles)
        } else {
            emptyMap()
        }
        val prevActiveCats = prevPar.categories.filterValues { it }.keys
        val targetActiveCats = target.parentalControl.categories.filterValues { it }.keys
        val catsToEnableOrUpdate = if (hasPar) {
            targetActiveCats.filter { id ->
                id !in prevActiveCats ||
                    (target.parentalControl.categoryRecreation[id] == true) != (prevPar.categoryRecreation[id] == true)
            }.sorted()
        } else {
            emptyList()
        }
        val catsToDisable = if (hasPar) (prevActiveCats - targetActiveCats).sorted() else emptyList()

        val prevActiveSvcs = prevPar.services.filterValues { it }.keys
        val targetActiveSvcs = target.parentalControl.services.filterValues { it }.keys
        val svcsToEnableOrUpdate = if (hasPar) {
            targetActiveSvcs.filter { id ->
                id !in prevActiveSvcs ||
                    (target.parentalControl.serviceRecreation[id] == true) != (prevPar.serviceRecreation[id] == true)
            }.sorted()
        } else {
            emptyList()
        }
        val svcsToDisable = if (hasPar) (prevActiveSvcs - targetActiveSvcs).sorted() else emptyList()
        val shouldPatchRecreation = hasPar && target.parentalControl.recreation != prevPar.recreation

        val setToggleUpdates = if (hasSet) {
            ProfileBackupManager.computeToggleDiff(prevSet.boolToggles, target.settings.boolToggles)
        } else {
            emptyMap()
        }
        val newLogLocation = if (hasSet) {
            target.settings.logLocation?.takeIf { !it.equals(prevSet.logLocation, ignoreCase = true) }
        } else {
            null
        }
        val newLogRetention = if (hasSet) {
            target.settings.logRetention?.takeIf { it != prevSet.logRetention }
        } else {
            null
        }

        val prevDenyByLower = prevDeny.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetDenyByLower = target.denylist.associateBy { it.id.lowercase(Locale.ROOT) }
        val denyToAdd = if (hasDeny) target.denylist.filter { it.id.lowercase(Locale.ROOT) !in prevDenyByLower } else emptyList()
        val denyToDelete = if (hasDeny) prevDeny.filter { it.id.lowercase(Locale.ROOT) !in targetDenyByLower } else emptyList()
        val denyToPatch = if (hasDeny) {
            target.denylist.mapNotNull { t ->
                val p = prevDenyByLower[t.id.lowercase(Locale.ROOT)]
                if (p != null && p.active != t.active) p.id to t.active else null
            }
        } else {
            emptyList()
        }

        val prevAllowByLower = prevAllow.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetAllowByLower = target.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
        val allowToAdd = if (hasAllow) target.allowlist.filter { it.id.lowercase(Locale.ROOT) !in prevAllowByLower } else emptyList()
        val allowToDelete = if (hasAllow) prevAllow.filter { it.id.lowercase(Locale.ROOT) !in targetAllowByLower } else emptyList()
        val allowToPatch = if (hasAllow) {
            target.allowlist.mapNotNull { t ->
                val p = prevAllowByLower[t.id.lowercase(Locale.ROOT)]
                if (p != null && p.active != t.active) p.id to t.active else null
            }
        } else {
            emptyList()
        }

        val prevRewriteKeys = prevRewrites.map {
            it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)
        }.toSet()
        val targetRewriteKeys = target.rewrites.map {
            it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)
        }.toSet()
        val rewritesToAdd = if (hasRewrites) {
            target.rewrites.filter {
                (it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)) !in prevRewriteKeys
            }
        } else {
            emptyList()
        }
        val rewritesToDelete = if (hasRewrites) {
            prevRewrites.filter {
                (it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)) !in targetRewriteKeys
            }
        } else {
            emptyList()
        }

        val totalOps = secToggleUpdates.size + tldsToAdd.size + tldsToRemove.size +
            privToggleUpdates.size + blToAdd.size + blToRemove.size + nativeToAdd.size + nativeToRemove.size +
            parToggleUpdates.size + catsToEnableOrUpdate.size + catsToDisable.size +
            svcsToEnableOrUpdate.size + svcsToDisable.size + (if (shouldPatchRecreation) 1 else 0) +
            setToggleUpdates.size + (if (newLogLocation != null) 1 else 0) + (if (newLogRetention != null) 1 else 0) +
            denyToAdd.size + denyToDelete.size + denyToPatch.size +
            allowToAdd.size + allowToDelete.size + allowToPatch.size +
            rewritesToAdd.size + rewritesToDelete.size

        if (totalOps == 0) {
            onSuccess()
            host.eventsFlow.tryEmit(
                UiEvent.ShowSnackbar(
                    if (host.isEn()) "Active profile already matches this configuration" else "Profil aktif sudah sama dengan konfigurasi ini",
                ),
            )
            return
        }

        val updatedSnapshots = if (snapshotLabelId != null && snapshotLabelEn != null) {
            recordPreApplySnapshot(
                profileId = profileId,
                labelId = snapshotLabelId,
                labelEn = snapshotLabelEn,
                config = ProfileFullConfig(
                    security = prevSec,
                    privacy = prevPriv,
                    parentalControl = prevPar,
                    settings = prevSet,
                    denylist = prevDeny,
                    allowlist = prevAllow,
                    rewrites = prevRewrites,
                ),
            )
        } else {
            state.profileSnapshots
        }

        val nextSec = if (hasSec) {
            SecurityConfig(
                boolToggles = prevSec.boolToggles + secToggleUpdates,
                tlds = targetTlds.sorted(),
            )
        } else {
            prevSec
        }
        val nextPriv = if (hasPriv) {
            PrivacyConfig(
                boolToggles = prevPriv.boolToggles + privToggleUpdates,
                activeBlocklistIds = target.privacy.activeBlocklistIds,
                activeNativeIds = target.privacy.activeNativeIds,
            )
        } else {
            prevPriv
        }
        val nextPar = if (hasPar) {
            target.parentalControl.copy(
                boolToggles = prevPar.boolToggles + parToggleUpdates,
            )
        } else {
            prevPar
        }
        val nextSet = if (hasSet) {
            SettingsConfig(
                boolToggles = prevSet.boolToggles + setToggleUpdates,
                logRetention = newLogRetention ?: prevSet.logRetention,
                logLocation = newLogLocation ?: prevSet.logLocation,
            )
        } else {
            prevSet
        }
        val nextDeny = if (hasDeny) target.denylist else prevDeny
        val nextAllow = if (hasAllow) target.allowlist else prevAllow
        val nextRewrites = if (hasRewrites) target.rewrites else prevRewrites

        host.uiStateFlow.update {
            it.copy(
                security = nextSec,
                privacy = nextPriv,
                parentalControl = nextPar,
                settings = nextSet,
                denylist = nextDeny,
                allowlist = nextAllow,
                rewrites = nextRewrites,
                isApplyingGuidePreset = true,
                applyProgressLabel = if (host.isEn()) "Preparing changes..." else "Menyiapkan perubahan...",
                profileSnapshots = updatedSnapshots,
            )
        }
        host.markSaving()

        host.launchProfileMutation {
            var completedOps = 0
            var failedOps = 0
            var lastErrorMsg: String? = null
            var rateLimitStopped = false

            suspend fun runStep(op: suspend () -> Unit): Boolean {
                return try {
                    host.executeResilientMutation(op)
                    completedOps++
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: NextDnsException) {
                    failedOps++
                    lastErrorMsg = e.localizedMessage(host.isEn())
                    if (e.isRateLimited || e.isUnauthorized) {
                        rateLimitStopped = true
                    }
                    false
                } catch (_: Exception) {
                    failedOps++
                    lastErrorMsg = if (host.isEn()) "Failed to apply one or more items" else "Gagal menerapkan sebagian item"
                    false
                }
            }

            fun setStep(labelId: String, labelEn: String) {
                if (host.isCurrentSession(profileId, sessionId)) {
                    host.uiStateFlow.update { it.copy(applyProgressLabel = if (host.isEn()) labelEn else labelId) }
                }
            }

            try {
                if (secToggleUpdates.isNotEmpty() || tldsToAdd.isNotEmpty() || tldsToRemove.isNotEmpty()) {
                    setStep("Keamanan (1/5)", "Security (1/5)")
                    if (secToggleUpdates.isNotEmpty() && !rateLimitStopped) {
                        runStep { host.repository.patchSecurity(apiKey, profileId, secToggleUpdates) }
                    }
                    for (tld in tldsToAdd) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setTldBlocked(apiKey, profileId, tld, true) }
                    }
                    for (tld in tldsToRemove) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setTldBlocked(apiKey, profileId, tld, false) }
                    }
                }

                if (!rateLimitStopped && (privToggleUpdates.isNotEmpty() || blToAdd.isNotEmpty() || blToRemove.isNotEmpty() || nativeToAdd.isNotEmpty() || nativeToRemove.isNotEmpty())) {
                    setStep("Privasi & Blocklist (2/5)", "Privacy & Blocklists (2/5)")
                    if (privToggleUpdates.isNotEmpty()) {
                        runStep { host.repository.patchPrivacy(apiKey, profileId, privToggleUpdates) }
                    }
                    for (id in blToAdd) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setBlocklistEnabled(apiKey, profileId, id, true) }
                    }
                    for (id in blToRemove) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setBlocklistEnabled(apiKey, profileId, id, false) }
                    }
                    for (id in nativeToAdd) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setNativeTrackerEnabled(apiKey, profileId, id, true) }
                    }
                    for (id in nativeToRemove) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setNativeTrackerEnabled(apiKey, profileId, id, false) }
                    }
                }

                if (!rateLimitStopped && (parToggleUpdates.isNotEmpty() || catsToEnableOrUpdate.isNotEmpty() || catsToDisable.isNotEmpty() || svcsToEnableOrUpdate.isNotEmpty() || svcsToDisable.isNotEmpty() || shouldPatchRecreation)) {
                    setStep("Kontrol Orang Tua (3/5)", "Parental Control (3/5)")
                    if (parToggleUpdates.isNotEmpty()) {
                        runStep { host.repository.patchParentalControl(apiKey, profileId, parToggleUpdates) }
                    }
                    for (cat in catsToEnableOrUpdate) {
                        if (rateLimitStopped) break
                        runStep {
                            host.repository.setParentalCategory(
                                apiKey = apiKey,
                                profileId = profileId,
                                categoryId = cat,
                                active = true,
                                recreation = target.parentalControl.categoryRecreation[cat] == true,
                            )
                        }
                    }
                    for (cat in catsToDisable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setParentalCategory(apiKey, profileId, cat, false) }
                    }
                    for (svc in svcsToEnableOrUpdate) {
                        if (rateLimitStopped) break
                        runStep {
                            host.repository.setParentalService(
                                apiKey = apiKey,
                                profileId = profileId,
                                serviceId = svc,
                                active = true,
                                recreation = target.parentalControl.serviceRecreation[svc] == true,
                            )
                        }
                    }
                    for (svc in svcsToDisable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setParentalService(apiKey, profileId, svc, false) }
                    }
                    if (!rateLimitStopped && shouldPatchRecreation) {
                        runStep { host.repository.patchRecreation(apiKey, profileId, target.parentalControl.recreation) }
                    }
                }

                if (!rateLimitStopped && (setToggleUpdates.isNotEmpty() || newLogLocation != null || newLogRetention != null)) {
                    setStep("Setelan & Log (4/5)", "Settings & Logs (4/5)")
                    for ((k, v) in setToggleUpdates) {
                        if (rateLimitStopped) break
                        val updated = runStep { host.repository.patchSettingsKey(apiKey, profileId, k, v) }
                        if (updated && k.startsWith("logs.") && host.isCurrentSession(profileId, sessionId)) {
                            host.invalidateLogData()
                        }
                    }
                    if (!rateLimitStopped && (newLogLocation != null || newLogRetention != null)) {
                        val updated = runStep {
                            host.repository.patchLogMetadata(
                                apiKey = apiKey,
                                profileId = profileId,
                                retention = newLogRetention,
                                location = newLogLocation,
                            )
                        }
                        if (updated && host.isCurrentSession(profileId, sessionId)) host.invalidateLogData()
                    }
                }

                if (!rateLimitStopped && (denyToDelete.isNotEmpty() || denyToAdd.isNotEmpty() || denyToPatch.isNotEmpty() || allowToDelete.isNotEmpty() || allowToAdd.isNotEmpty() || allowToPatch.isNotEmpty() || rewritesToDelete.isNotEmpty() || rewritesToAdd.isNotEmpty())) {
                    setStep("Denylist & Allowlist (5/5)", "Denylist & Allowlist (5/5)")
                    for (rule in denyToDelete) {
                        if (rateLimitStopped) break
                        runStep { host.repository.deleteDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id) }
                    }
                    for (rule in denyToAdd) {
                        if (rateLimitStopped) break
                        runStep {
                            host.repository.addDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id)
                            if (!rule.active) {
                                host.repository.patchDomainActive(apiKey, profileId, DomainListType.DENYLIST, rule.id, false)
                            }
                        }
                    }
                    for ((id, active) in denyToPatch) {
                        if (rateLimitStopped) break
                        runStep { host.repository.patchDomainActive(apiKey, profileId, DomainListType.DENYLIST, id, active) }
                    }

                    for (rule in allowToDelete) {
                        if (rateLimitStopped) break
                        runStep { host.repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id) }
                    }
                    for (rule in allowToAdd) {
                        if (rateLimitStopped) break
                        runStep {
                            host.repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id)
                            if (!rule.active) {
                                host.repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, rule.id, false)
                            }
                        }
                    }
                    for ((id, active) in allowToPatch) {
                        if (rateLimitStopped) break
                        runStep { host.repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, id, active) }
                    }
                    for (rw in rewritesToDelete) {
                        if (rateLimitStopped) break
                        if (rw.id.isNotBlank()) {
                            runStep { host.repository.deleteRewrite(apiKey, profileId, rw.id) }
                        }
                    }
                    val createdRewrites = mutableListOf<DnsRewrite>()
                    for (rw in rewritesToAdd) {
                        if (rateLimitStopped) break
                        runStep {
                            val created = host.repository.addRewrite(apiKey, profileId, rw.name, rw.content)
                            createdRewrites += created
                        }
                    }
                    if (createdRewrites.isNotEmpty() && host.isCurrentSession(profileId, sessionId)) {
                        val retained = prevRewrites.filterNot { rw -> rw in rewritesToDelete }
                        host.uiStateFlow.update { s ->
                            s.copy(rewrites = createdRewrites + retained)
                        }
                    }
                }

                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation

                host.clearLastChange()
                if (failedOps == 0) {
                    host.uiStateFlow.update { it.copy(isApplyingGuidePreset = false, applyProgressLabel = null) }
                    host.markSaved(savedStatusLabel)
                    onSuccess()
                    host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(successMessage))
                } else {
                    host.uiStateFlow.update {
                        if (completedOps == 0) {
                            it.copy(
                                security = prevSec,
                                privacy = prevPriv,
                                parentalControl = prevPar,
                                settings = prevSet,
                                denylist = prevDeny,
                                allowlist = prevAllow,
                                rewrites = prevRewrites,
                                isApplyingGuidePreset = false,
                                applyProgressLabel = null,
                            )
                        } else {
                            it.copy(isApplyingGuidePreset = false, applyProgressLabel = null)
                        }
                    }
                    host.markError()
                    val summaryMsg = if (completedOps > 0) {
                        if (host.isEn()) {
                            "Partially applied ($completedOps succeeded, $failedOps failed). ${lastErrorMsg.orEmpty()}".trim()
                        } else {
                            "Sebagian diterapkan ($completedOps berhasil, $failedOps gagal). ${lastErrorMsg.orEmpty()}".trim()
                        }
                    } else {
                        lastErrorMsg ?: if (host.isEn()) "Failed to restore configuration" else "Gagal memulihkan konfigurasi"
                    }
                    onError(summaryMsg)
                    host.loadAllForActiveProfile()
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = summaryMsg,
                            actionLabel = host.s().retryAction,
                            onAction = host.profileAction(profileId, sessionId) {
                                applyFullTargetConfig(
                                    target = target,
                                    includedSections = includedSections,
                                    snapshotLabelId = null,
                                    snapshotLabelEn = null,
                                    successMessage = successMessage,
                                    savedStatusLabel = savedStatusLabel,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        denylist = prevDeny,
                        allowlist = prevAllow,
                        rewrites = prevRewrites,
                        isApplyingGuidePreset = false,
                        applyProgressLabel = null,
                    )
                }
                host.markError()
                val msg = (e as? NextDnsException)?.localizedMessage(host.isEn())
                    ?: if (host.isEn()) "Failed to restore configuration" else "Gagal memulihkan konfigurasi"
                onError(msg)
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
                host.loadAllForActiveProfile()
            }
        }
    }
}
