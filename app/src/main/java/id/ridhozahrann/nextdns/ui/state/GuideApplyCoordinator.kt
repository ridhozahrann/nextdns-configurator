package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.GuideSyncResult
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Coordinates community guide syncing, TLD/domain/blocklist pack toggles, and resilient preset application.
 */
internal class GuideApplyCoordinator(
    private val host: MainViewModelHost,
) {
    private var guideSyncJob: Job? = null

    fun cancelJobs() {
        guideSyncJob?.cancel()
    }

    fun setGuideReferenceRepo(repo: GuideReferenceRepo) {
        if (repo == host.uiStateFlow.value.selectedGuideRepo) return
        guideSyncJob?.cancel()
        host.prefsStore.selectedGuideRepoId = repo.id
        val initialGuide = host.guideRepository.loadInitialGuide(repo)
        host.uiStateFlow.update {
            it.copy(
                selectedGuideRepo = repo,
                yokoffingGuide = initialGuide,
                isSyncingGuide = false,
                guideSyncWarning = null,
            )
        }
        syncYokoffingGuideIfStale()
    }

    fun setYokoffingTier(tier: YokoffingTier) {
        host.prefsStore.selectedYokoffingTierId = tier.id
        host.uiStateFlow.update { it.copy(selectedYokoffingTier = tier) }
    }

    fun syncYokoffingGuideIfStale() {
        val targetRepo = host.uiStateFlow.value.selectedGuideRepo
        if (!host.guideRepository.isCacheStale(targetRepo)) return
        syncYokoffingGuide(force = false)
    }

    fun syncYokoffingGuide(force: Boolean = true) {
        if (host.uiStateFlow.value.isSyncingGuide) return
        val targetRepo = host.uiStateFlow.value.selectedGuideRepo
        val repoLabel = targetRepo.displayName
        guideSyncJob?.cancel()
        guideSyncJob = host.scope.launch {
            host.uiStateFlow.update { it.copy(isSyncingGuide = true) }
            try {
                when (val result = host.guideRepository.syncFromGitHub(targetRepo, force = force)) {
                    is GuideSyncResult.Updated -> {
                        if (host.uiStateFlow.value.selectedGuideRepo != targetRepo) return@launch
                        host.uiStateFlow.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.guide,
                                guideSyncWarning = null,
                            )
                        }
                        if (force) {
                            host.eventsFlow.tryEmit(
                                UiEvent.ShowSnackbar(
                                    if (host.isEn()) {
                                        "$repoLabel guide updated from GitHub"
                                    } else {
                                        "Panduan $repoLabel berhasil diperbarui dari GitHub"
                                    },
                                ),
                            )
                        }
                    }
                    is GuideSyncResult.UpToDate -> {
                        if (host.uiStateFlow.value.selectedGuideRepo != targetRepo) return@launch
                        host.uiStateFlow.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.guide,
                                guideSyncWarning = null,
                            )
                        }
                        if (force) {
                            host.eventsFlow.tryEmit(
                                UiEvent.ShowSnackbar(
                                    if (host.isEn()) {
                                        "$repoLabel guide is already up to date"
                                    } else {
                                        "Panduan $repoLabel sudah versi terbaru"
                                    },
                                ),
                            )
                        }
                    }
                    is GuideSyncResult.Failed -> {
                        if (host.uiStateFlow.value.selectedGuideRepo != targetRepo) return@launch
                        val warningMsg = result.localizedMessage(host.isEn())
                        host.uiStateFlow.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.fallbackGuide,
                                guideSyncWarning = warningMsg,
                            )
                        }
                        if (force) {
                            host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(warningMsg))
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (host.uiStateFlow.value.selectedGuideRepo != targetRepo) return@launch
                val warningMsg = if (host.isEn()) {
                    "Failed to check GitHub for updates."
                } else {
                    "Gagal memeriksa pembaruan dari GitHub."
                }
                host.uiStateFlow.update { it.copy(isSyncingGuide = false, guideSyncWarning = warningMsg) }
                if (force) {
                    host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(warningMsg))
                }
            }
        }
    }

    fun toggleTld(
        tld: String,
        blocked: Boolean,
        fromUndo: Boolean = false,
    ) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val normalized = tld.trim().lowercase(Locale.ROOT).removePrefix(".")
        if (normalized.isEmpty()) return

        val debounceKey = "$profileId:tld:$normalized"
        val baseline = host.pendingBaselines.getOrPut(debounceKey) {
            normalized in host.uiStateFlow.value.security.normalizedTldSet()
        }

        host.uiStateFlow.update { it.copy(security = it.security.copyWithTld(normalized, blocked)) }
        host.markSaving()

        host.debouncer.run(debounceKey) {
            host.pendingBaselines.remove(debounceKey)
            if (blocked == baseline) {
                host.clearSavingIfIdle()
                return@run
            }
            try {
                host.repository.setTldBlocked(apiKey, profileId, normalized, blocked)
                if (!host.isCurrentSession(profileId, sessionId)) return@run
                host.markSaved()
                if (!fromUndo) {
                    host.recordLastChange("tld", normalized, blocked, ".$normalized")
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (host.isEn()) {
                                "TLD .$normalized ${if (blocked) "blocked" else "unblocked"}"
                            } else {
                                "TLD .$normalized ${if (blocked) "diblokir" else "dibuka"}"
                            },
                            actionLabel = host.s().undo,
                            onAction = host.profileAction(profileId, sessionId) { toggleTld(normalized, baseline, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@run
                host.uiStateFlow.update { it.copy(security = it.security.copyWithTld(normalized, baseline)) }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Failed to update block for TLD .$normalized"
                        } else {
                            "Gagal mengubah blokir TLD .$normalized"
                        },
                    ),
                )
            }
        }
    }

    fun applyTldPack(
        tlds: List<String>,
        blockAll: Boolean,
        fromUndo: Boolean = false,
    ) {
        if (host.uiStateFlow.value.isApplyingGuidePreset) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val repoName = host.uiStateFlow.value.selectedGuideRepo.displayName
        val normalizedTargets = tlds.mapNotNull {
            it.trim().lowercase(Locale.ROOT).removePrefix(".").takeIf(String::isNotBlank)
        }.distinct()
        if (normalizedTargets.isEmpty()) return

        val prevSec = host.uiStateFlow.value.security
        val currentSet = prevSec.normalizedTldSet()
        val toChange = if (blockAll) {
            normalizedTargets.filterNot { it in currentSet }
        } else {
            normalizedTargets.filter { it in currentSet }
        }
        if (toChange.isEmpty()) {
            host.eventsFlow.tryEmit(
                UiEvent.ShowSnackbar(
                    if (host.isEn()) {
                        if (blockAll) "All recommended TLDs are already blocked" else "All recommended TLDs are already unblocked"
                    } else {
                        if (blockAll) "Semua TLD rekomendasi sudah aktif" else "Semua TLD rekomendasi sudah nonaktif"
                    },
                ),
            )
            return
        }

        var nextSec = prevSec
        for (tld in toChange) {
            nextSec = nextSec.copyWithTld(tld, blockAll)
        }
        host.uiStateFlow.update { it.copy(security = nextSec, isApplyingGuidePreset = true) }
        host.markSaving()

        host.launchProfileMutation {
            try {
                for (tld in toChange) {
                    host.repository.setTldBlocked(apiKey, profileId, tld, blockAll)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { it.copy(isApplyingGuidePreset = false) }
                host.markSaved(
                    if (host.isEn()) {
                        if (blockAll) "${toChange.size} TLDs blocked" else "${toChange.size} TLDs unblocked"
                    } else {
                        if (blockAll) "${toChange.size} TLD diblokir" else "${toChange.size} TLD dibuka"
                    },
                )
                if (!fromUndo) {
                    host.clearLastChange()
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (host.isEn()) {
                                if (blockAll) {
                                    "${toChange.size} $repoName recommended TLDs blocked"
                                } else {
                                    "${toChange.size} $repoName recommended TLDs unblocked"
                                }
                            } else {
                                if (blockAll) {
                                    "${toChange.size} TLD rekomendasi $repoName diblokir"
                                } else {
                                    "${toChange.size} TLD rekomendasi $repoName dibuka"
                                }
                            },
                            actionLabel = host.s().undo,
                            onAction = host.profileAction(profileId, sessionId) { applyTldPack(toChange, !blockAll, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { it.copy(security = prevSec, isApplyingGuidePreset = false) }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to update TLD pack" else "Gagal memperbarui paket TLD",
                    ),
                )
                host.loadAllForActiveProfile()
            }
        }
    }

    fun applyDomainPack(
        pack: YokoffingDomainPack,
        enable: Boolean,
        fromUndo: Boolean = false,
    ) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val prevList = host.domainListFor(pack.listType)
        val existingByLower = prevList.associateBy { it.id.lowercase(Locale.ROOT) }

        val toAdd = mutableListOf<String>()
        val toPatch = mutableListOf<Pair<String, Boolean>>()

        for (rawDomain in pack.domains) {
            val domain = normalizeDomainInput(rawDomain)
            val existing = existingByLower[domain.lowercase(Locale.ROOT)]
            if (enable) {
                when {
                    existing == null -> toAdd += domain
                    !existing.active -> toPatch += existing.id to true
                }
            } else {
                if (existing != null && existing.active) {
                    toPatch += existing.id to false
                }
            }
        }

        if (toAdd.isEmpty() && toPatch.isEmpty()) return

        val patchMap = toPatch.toMap()
        val updatedExisting = prevList.map { rule ->
            val nextActive = patchMap[rule.id]
            if (nextActive != null) rule.copy(active = nextActive) else rule
        }
        val addedRules = toAdd.map { DomainRule(id = it, active = true) }
        host.setDomainListFor(pack.listType, addedRules + updatedExisting)
        host.markSaving()

        host.launchProfileMutation {
            try {
                for (domain in toAdd) {
                    host.repository.addDomain(apiKey, profileId, pack.listType, domain)
                }
                for ((domain, active) in toPatch) {
                    host.repository.patchDomainActive(apiKey, profileId, pack.listType, domain, active)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved()
                if (!fromUndo) {
                    host.clearLastChange()
                    val packTitle = pack.localizedTitle(host.isEn())
                    val listLabel = pack.listType.localizedLabel(host.isEn())
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (host.isEn()) {
                                "$packTitle ${if (enable) "enabled" else "disabled"} in $listLabel"
                            } else {
                                "Paket $packTitle ${if (enable) "diaktifkan" else "dinonaktifkan"} di $listLabel"
                            },
                            actionLabel = host.s().undo,
                            onAction = host.profileAction(profileId, sessionId) {
                                undoDomainPackChanges(
                                    listType = pack.listType,
                                    addedDomains = toAdd,
                                    patchedDomains = toPatch,
                                    prevList = prevList,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.setDomainListFor(pack.listType, prevList)
                host.markError()
                val packTitle = pack.localizedTitle(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Failed to update $packTitle: ${e.localizedMessage(true)}"
                        } else {
                            "Gagal memperbarui paket $packTitle: ${e.userMessage}"
                        },
                    ),
                )
                host.loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.setDomainListFor(pack.listType, prevList)
                host.markError()
                val packTitle = pack.localizedTitle(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to update $packTitle" else "Gagal memperbarui paket $packTitle",
                    ),
                )
                host.loadAllForActiveProfile()
            }
        }
    }

    private fun undoDomainPackChanges(
        listType: DomainListType,
        addedDomains: List<String>,
        patchedDomains: List<Pair<String, Boolean>>,
        prevList: List<DomainRule>,
    ) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        if (addedDomains.isEmpty() && patchedDomains.isEmpty()) return

        host.setDomainListFor(listType, prevList)
        host.markSaving()

        host.launchProfileMutation {
            try {
                for (domain in addedDomains) {
                    host.repository.deleteDomain(apiKey, profileId, listType, domain)
                }
                for ((domain, newActive) in patchedDomains) {
                    host.repository.patchDomainActive(apiKey, profileId, listType, domain, !newActive)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved(if (host.isEn()) "Changes undone" else "Perubahan dibatalkan")
                host.clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markError()
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().undoFailedMessage))
                host.loadAllForActiveProfile()
            }
        }
    }

    fun applyYokoffingBlocklistTier(tier: YokoffingTier) {
        if (host.uiStateFlow.value.isApplyingGuidePreset) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val guide = host.uiStateFlow.value.yokoffingGuide
        val plan = guide.blocklistPlanFor(tier)
        val prevPriv = host.uiStateFlow.value.privacy

        val desired = plan.recommendedBlocklistIds.toSet()
        val toEnable = desired.filterNot { it in prevPriv.activeBlocklistIds }
        val toDisable = prevPriv.activeBlocklistIds.filter { id ->
            id !in desired && (
                (plan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                    id in plan.omittedBlocklistIds ||
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }

        if (toEnable.isEmpty() && toDisable.isEmpty()) {
            val tierLabel = tier.localizedLabel(host.isEn(), host.uiStateFlow.value.selectedGuideRepo)
            host.eventsFlow.tryEmit(
                UiEvent.ShowSnackbar(
                    if (host.isEn()) {
                        "Blocklists already match $tierLabel tier"
                    } else {
                        "Blocklist sudah sesuai tier $tierLabel"
                    },
                ),
            )
            return
        }

        val nextIds = (prevPriv.activeBlocklistIds - toDisable.toSet()) + toEnable.toSet()
        host.uiStateFlow.update {
            it.copy(
                privacy = it.privacy.copy(activeBlocklistIds = nextIds),
                isApplyingGuidePreset = true,
            )
        }
        host.markSaving()

        val selectedRepo = host.uiStateFlow.value.selectedGuideRepo
        val repoName = selectedRepo.displayName

        host.launchProfileMutation {
            try {
                for (id in toEnable) {
                    host.repository.setBlocklistEnabled(apiKey, profileId, id, true)
                }
                for (id in toDisable) {
                    host.repository.setBlocklistEnabled(apiKey, profileId, id, false)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { it.copy(isApplyingGuidePreset = false) }
                val tierShort = tier.localizedShortLabel(host.isEn(), selectedRepo)
                val tierLabel = tier.localizedLabel(host.isEn(), selectedRepo)
                host.markSaved(if (host.isEn()) "$tierShort blocklists applied" else "Blocklist $tierShort diterapkan")
                host.clearLastChange()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (host.isEn()) {
                            "Blocklists updated to $tierLabel tier"
                        } else {
                            "Blocklist disesuaikan ke tier $tierLabel"
                        },
                        actionLabel = host.s().undo,
                        onAction = host.profileAction(profileId, sessionId) { restoreBlocklists(prevPriv.activeBlocklistIds) },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { it.copy(privacy = prevPriv, isApplyingGuidePreset = false) }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to update $repoName blocklists" else "Gagal menyesuaikan blocklist $repoName",
                    ),
                )
                host.loadAllForActiveProfile()
            }
        }
    }

    private fun restoreBlocklists(targetIds: Set<String>) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val current = host.uiStateFlow.value.privacy.activeBlocklistIds
        val toEnable = targetIds - current
        val toDisable = current - targetIds
        if (toEnable.isEmpty() && toDisable.isEmpty()) return

        host.uiStateFlow.update { it.copy(privacy = it.privacy.copy(activeBlocklistIds = targetIds)) }
        host.markSaving()

        host.launchProfileMutation {
            try {
                for (id in toEnable) host.repository.setBlocklistEnabled(apiKey, profileId, id, true)
                for (id in toDisable) host.repository.setBlocklistEnabled(apiKey, profileId, id, false)
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved(if (host.isEn()) "Blocklists restored" else "Blocklist dikembalikan")
                host.clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markError()
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().undoFailedMessage))
                host.loadAllForActiveProfile()
            }
        }
    }

    fun applyFullYokoffingGuide(
        tier: YokoffingTier,
        includeTlds: Boolean,
        includeEssentialAllowlist: Boolean,
        cleanExtraDomainLists: Boolean = false,
        cleanGuideExtras: Boolean = false,
    ) {
        if (host.uiStateFlow.value.isApplyingGuidePreset) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        host.debouncer.cancelAll()
        host.pendingBaselines.clear()
        val state = host.uiStateFlow.value
        val guide = state.yokoffingGuide

        val prevSec = state.security
        val prevPriv = state.privacy
        val prevPar = state.parentalControl
        val prevSet = state.settings
        val prevDeny = state.denylist
        val prevAllow = state.allowlist

        val securityUpdates = linkedMapOf<String, Boolean>()
        val privacyUpdates = linkedMapOf<String, Boolean>()
        val parentalUpdates = linkedMapOf<String, Boolean>()
        val settingsUpdates = linkedMapOf<String, Boolean>()

        val claimedKeysBySection = guide.toggles
            .filter { !it.apiKey.isNullOrBlank() }
            .groupBy { it.section }
            .mapValues { (_, items) -> items.mapNotNull { it.apiKey }.toSet() }

        for (item in guide.toggles) {
            val liveKeys = when (item.section) {
                "security" -> prevSec.boolToggles.keys
                "privacy" -> prevPriv.boolToggles.keys
                "parentalControl" -> prevPar.boolToggles.keys
                "settings" -> prevSet.boolToggles.keys
                else -> emptySet()
            }
            val claimedInSection = claimedKeysBySection[item.section].orEmpty()
            val excluded = if (item.apiKey.isNullOrBlank()) claimedInSection else emptySet()
            val resolvedKey = item.resolveApiKey(liveKeys, excluded) ?: continue
            val target = item.targetValueFor(tier)
            val current = host.currentSectionBoolValue(item.section, resolvedKey)
            if (current != target) {
                when (item.section) {
                    "security" -> securityUpdates[resolvedKey] = target
                    "privacy" -> privacyUpdates[resolvedKey] = target
                    "parentalControl" -> parentalUpdates[resolvedKey] = target
                    "settings" -> settingsUpdates[resolvedKey] = target
                }
            }
        }

        val blocklistPlan = guide.blocklistPlanFor(tier)
        val desiredBlocklists = blocklistPlan.recommendedBlocklistIds.toSet()
        val blocklistsToEnable = desiredBlocklists.filterNot { it in prevPriv.activeBlocklistIds }
        val blocklistsToDisable = prevPriv.activeBlocklistIds.filter { id ->
            id !in desiredBlocklists && (
                (blocklistPlan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                    id in blocklistPlan.omittedBlocklistIds ||
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }

        val nativesToDisable = if (cleanGuideExtras && guide.clearNativeTrackingWhenApplying) {
            prevPriv.activeNativeIds.toList()
        } else {
            emptyList()
        }

        val targetLogLocation = guide.recommendedLogLocation
            ?.takeIf { !it.equals(prevSet.logLocation, ignoreCase = true) }
        val targetLogRetention = guide.recommendedLogRetention
            ?.takeIf { it != prevSet.logRetention }

        val recommendedCategories = guide.parentalCategoriesFor(tier)
        val managedCategories = guide.managedParentalCategories()
        val categoriesToEnable = recommendedCategories.filter { prevPar.categories[it] != true }
        val categoriesToDisable = managedCategories.filter { id ->
            id !in recommendedCategories && prevPar.categories[id] == true
        }
        val servicesToDisable = if (cleanGuideExtras && guide.clearParentalServicesWhenApplying) {
            prevPar.services.filter { it.value }.keys.toList()
        } else {
            emptyList()
        }

        val currentTldSet = prevSec.normalizedTldSet()
        val tldsToAdd = if (includeTlds) {
            guide.recommendedTlds.filterNot { it in currentTldSet }
        } else {
            emptyList()
        }

        val guideEssentialAllowDomains = guide.allowlistPacks
            .filter { it.isEssential }
            .flatMap { it.domains }
            .distinct()
        val guideEssentialAllowLower = guideEssentialAllowDomains.map { it.lowercase(Locale.ROOT) }.toSet()
        val essentialAllowDomains = if (includeEssentialAllowlist) guideEssentialAllowDomains else emptyList()
        val existingAllowByLower = prevAllow.associateBy { it.id.lowercase(Locale.ROOT) }
        val allowToAdd = mutableListOf<String>()
        val allowToActivate = mutableListOf<String>()
        for (d in essentialAllowDomains) {
            val existing = existingAllowByLower[d.lowercase(Locale.ROOT)]
            when {
                existing == null -> allowToAdd += d
                !existing.active -> allowToActivate += existing.id
            }
        }

        val denyToDelete = if (cleanExtraDomainLists) prevDeny else emptyList()
        val allowToDelete = if (cleanExtraDomainLists) {
            prevAllow.filter { it.id.lowercase(Locale.ROOT) !in guideEssentialAllowLower }
        } else {
            emptyList()
        }

        val secChanges = securityUpdates.size + tldsToAdd.size
        val privChanges = privacyUpdates.size + blocklistsToEnable.size + blocklistsToDisable.size + nativesToDisable.size
        val parChanges = parentalUpdates.size + categoriesToEnable.size + categoriesToDisable.size + servicesToDisable.size
        val setChanges = settingsUpdates.size + (if (targetLogLocation != null) 1 else 0) + (if (targetLogRetention != null) 1 else 0)
        val listChanges = allowToAdd.size + allowToActivate.size + denyToDelete.size + allowToDelete.size

        val totalChanges = secChanges + privChanges + parChanges + setChanges + listChanges

        val selectedRepo = state.selectedGuideRepo
        val repoName = selectedRepo.displayName
        val tierLabel = tier.localizedLabel(host.isEn(), selectedRepo)

        if (totalChanges == 0) {
            host.eventsFlow.tryEmit(
                UiEvent.ShowSnackbar(
                    if (host.isEn()) {
                        "Your profile already matches the $repoName ($tierLabel) guide"
                    } else {
                        "Profil Anda sudah sesuai panduan $repoName ($tierLabel)"
                    },
                ),
            )
            return
        }

        val sectionParts = buildList {
            if (secChanges > 0) add("${if (host.isEn()) "Security" else "Keamanan"} $secChanges")
            if (privChanges > 0) add("${if (host.isEn()) "Privacy" else "Privasi"} $privChanges")
            if (parChanges > 0) add("Parental $parChanges")
            if (setChanges > 0) add("${if (host.isEn()) "Settings" else "Setelan"} $setChanges")
            if (listChanges > 0) add("${if (host.isEn()) "Lists" else "Daftar"} $listChanges")
        }.joinToString(" · ")

        var nextSec = prevSec.copy(boolToggles = prevSec.boolToggles + securityUpdates)
        for (tld in tldsToAdd) {
            nextSec = nextSec.copyWithTld(tld, true)
        }
        val nextBlocklistIds = (prevPriv.activeBlocklistIds - blocklistsToDisable.toSet()) + blocklistsToEnable.toSet()
        val nextNativeIds = prevPriv.activeNativeIds - nativesToDisable.toSet()
        val nextPriv = prevPriv.copy(
            boolToggles = prevPriv.boolToggles + privacyUpdates,
            activeBlocklistIds = nextBlocklistIds,
            activeNativeIds = nextNativeIds,
        )
        val nextCategories = prevPar.categories.toMutableMap().apply {
            categoriesToEnable.forEach { put(it, true) }
            categoriesToDisable.forEach { remove(it) }
        }
        val nextServices = prevPar.services.toMutableMap().apply {
            servicesToDisable.forEach { remove(it) }
        }
        val nextPar = prevPar.copy(
            boolToggles = prevPar.boolToggles + parentalUpdates,
            categories = nextCategories,
            services = nextServices,
        )
        val nextSet = prevSet.copy(
            boolToggles = prevSet.boolToggles + settingsUpdates,
            logLocation = targetLogLocation ?: prevSet.logLocation,
            logRetention = targetLogRetention ?: prevSet.logRetention,
        )
        val activateSet = allowToActivate.toSet()
        val deletedAllowIds = allowToDelete.map { it.id.lowercase(Locale.ROOT) }.toSet()
        val nextDeny = if (cleanExtraDomainLists) emptyList() else prevDeny
        val nextAllow = allowToAdd.map { DomainRule(id = it, active = true) } +
            prevAllow
                .filterNot { it.id.lowercase(Locale.ROOT) in deletedAllowIds }
                .map { if (it.id in activateSet) it.copy(active = true) else it }

        val tierLabelEn = tier.localizedLabel(true, selectedRepo)
        val tierLabelId = tier.localizedLabel(false, selectedRepo)
        val updatedSnapshots = host.recordPreApplySnapshot(
            profileId = profileId,
            labelId = "Sebelum $repoName ($tierLabelId)",
            labelEn = "Before $repoName ($tierLabelEn)",
            config = ProfileFullConfig(
                security = prevSec,
                privacy = prevPriv,
                parentalControl = prevPar,
                settings = prevSet,
                denylist = prevDeny,
                allowlist = prevAllow,
                rewrites = host.uiStateFlow.value.rewrites,
            ),
        )

        host.uiStateFlow.update {
            it.copy(
                security = nextSec,
                privacy = nextPriv,
                parentalControl = nextPar,
                settings = nextSet,
                denylist = nextDeny,
                allowlist = nextAllow,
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
                if (securityUpdates.isNotEmpty() || tldsToAdd.isNotEmpty()) {
                    setStep("Keamanan (1/5)", "Security (1/5)")
                    if (securityUpdates.isNotEmpty() && !rateLimitStopped) {
                        runStep { host.repository.patchSecurity(apiKey, profileId, securityUpdates) }
                    }
                    for (tld in tldsToAdd) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setTldBlocked(apiKey, profileId, tld, true) }
                    }
                }

                if (!rateLimitStopped && (privacyUpdates.isNotEmpty() || blocklistsToEnable.isNotEmpty() || blocklistsToDisable.isNotEmpty() || nativesToDisable.isNotEmpty())) {
                    setStep("Privasi & Blocklist (2/5)", "Privacy & Blocklists (2/5)")
                    if (privacyUpdates.isNotEmpty()) {
                        runStep { host.repository.patchPrivacy(apiKey, profileId, privacyUpdates) }
                    }
                    for (id in blocklistsToEnable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setBlocklistEnabled(apiKey, profileId, id, true) }
                    }
                    for (id in blocklistsToDisable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setBlocklistEnabled(apiKey, profileId, id, false) }
                    }
                    for (nativeId in nativesToDisable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setNativeTrackerEnabled(apiKey, profileId, nativeId, false) }
                    }
                }

                if (!rateLimitStopped && (parentalUpdates.isNotEmpty() || categoriesToEnable.isNotEmpty() || categoriesToDisable.isNotEmpty() || servicesToDisable.isNotEmpty())) {
                    setStep("Kontrol Orang Tua (3/5)", "Parental Control (3/5)")
                    if (parentalUpdates.isNotEmpty()) {
                        runStep { host.repository.patchParentalControl(apiKey, profileId, parentalUpdates) }
                    }
                    for (cat in categoriesToEnable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setParentalCategory(apiKey, profileId, cat, true) }
                    }
                    for (cat in categoriesToDisable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setParentalCategory(apiKey, profileId, cat, false) }
                    }
                    for (svc in servicesToDisable) {
                        if (rateLimitStopped) break
                        runStep { host.repository.setParentalService(apiKey, profileId, svc, false) }
                    }
                }

                if (!rateLimitStopped && (settingsUpdates.isNotEmpty() || targetLogLocation != null || targetLogRetention != null)) {
                    setStep("Setelan & Log (4/5)", "Settings & Logs (4/5)")
                    for ((key, value) in settingsUpdates) {
                        if (rateLimitStopped) break
                        val updated = runStep { host.repository.patchSettingsKey(apiKey, profileId, key, value) }
                        if (updated && key.startsWith("logs.") && host.isCurrentSession(profileId, sessionId)) {
                            host.invalidateLogData()
                        }
                    }
                    if (!rateLimitStopped && (targetLogLocation != null || targetLogRetention != null)) {
                        val updated = runStep {
                            host.repository.patchLogMetadata(
                                apiKey = apiKey,
                                profileId = profileId,
                                retention = targetLogRetention,
                                location = targetLogLocation,
                            )
                        }
                        if (updated && host.isCurrentSession(profileId, sessionId)) host.invalidateLogData()
                    }
                }

                if (!rateLimitStopped && (allowToAdd.isNotEmpty() || allowToActivate.isNotEmpty() || denyToDelete.isNotEmpty() || allowToDelete.isNotEmpty())) {
                    setStep("Denylist & Allowlist (5/5)", "Denylist & Allowlist (5/5)")
                    for (domain in allowToAdd) {
                        if (rateLimitStopped) break
                        runStep { host.repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, domain) }
                    }
                    for (domain in allowToActivate) {
                        if (rateLimitStopped) break
                        runStep { host.repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, domain, true) }
                    }
                    for (rule in denyToDelete) {
                        if (rateLimitStopped) break
                        runStep { host.repository.deleteDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id) }
                    }
                    for (rule in allowToDelete) {
                        if (rateLimitStopped) break
                        runStep { host.repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id) }
                    }
                }

                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.clearLastChange()

                if (failedOps == 0) {
                    host.uiStateFlow.update { it.copy(isApplyingGuidePreset = false, applyProgressLabel = null) }
                    host.markSaved(if (host.isEn()) "$repoName guide applied" else "Panduan $repoName diterapkan")
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "$repoName ($tierLabel): $sectionParts",
                            actionLabel = host.s().undo,
                            onAction = host.profileAction(profileId, sessionId) {
                                restoreYokoffingSnapshot(
                                    prevSec = prevSec,
                                    prevPriv = prevPriv,
                                    prevPar = prevPar,
                                    prevSet = prevSet,
                                    prevDeny = prevDeny,
                                    prevAllow = prevAllow,
                                    changedSecKeys = securityUpdates.keys,
                                    changedPrivKeys = privacyUpdates.keys,
                                    changedParKeys = parentalUpdates.keys,
                                    changedSetKeys = settingsUpdates.keys,
                                    enabledCategories = categoriesToEnable,
                                    disabledCategories = categoriesToDisable,
                                    disabledNativeIds = nativesToDisable,
                                    disabledServices = servicesToDisable,
                                    addedTlds = tldsToAdd,
                                    addedAllowDomains = allowToAdd,
                                    activatedAllowDomains = allowToActivate,
                                    deletedDenyRules = denyToDelete,
                                    deletedAllowRules = allowToDelete,
                                    prevLogLocation = if (targetLogLocation != null) prevSet.logLocation else null,
                                    prevLogRetention = if (targetLogRetention != null) prevSet.logRetention else null,
                                )
                            },
                        ),
                    )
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
                        lastErrorMsg ?: if (host.isEn()) "Failed to apply $repoName guide" else "Gagal menerapkan panduan $repoName"
                    }
                    host.loadAllForActiveProfile()
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = summaryMsg,
                            actionLabel = host.s().retryAction,
                            onAction = host.profileAction(profileId, sessionId) {
                                applyFullYokoffingGuide(
                                    tier = tier,
                                    includeTlds = includeTlds,
                                    includeEssentialAllowlist = includeEssentialAllowlist,
                                    cleanExtraDomainLists = cleanExtraDomainLists,
                                    cleanGuideExtras = cleanGuideExtras,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        denylist = prevDeny,
                        allowlist = prevAllow,
                        isApplyingGuidePreset = false,
                        applyProgressLabel = null,
                    )
                }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Failed to apply $repoName guide (${e.localizedMessage(true)})"
                        } else {
                            "Gagal menerapkan panduan $repoName (${e.userMessage})"
                        },
                    ),
                )
                host.loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        denylist = prevDeny,
                        allowlist = prevAllow,
                        isApplyingGuidePreset = false,
                        applyProgressLabel = null,
                    )
                }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to apply $repoName guide" else "Gagal menerapkan panduan $repoName",
                    ),
                )
                host.loadAllForActiveProfile()
            }
        }
    }

    private fun restoreYokoffingSnapshot(
        prevSec: SecurityConfig,
        prevPriv: PrivacyConfig,
        prevPar: ParentalControlConfig,
        prevSet: SettingsConfig,
        prevDeny: List<DomainRule>,
        prevAllow: List<DomainRule>,
        changedSecKeys: Set<String>,
        changedPrivKeys: Set<String>,
        changedParKeys: Set<String>,
        changedSetKeys: Set<String>,
        enabledCategories: List<String>,
        disabledCategories: List<String>,
        disabledNativeIds: List<String> = emptyList(),
        disabledServices: List<String> = emptyList(),
        addedTlds: List<String>,
        addedAllowDomains: List<String>,
        activatedAllowDomains: List<String>,
        deletedDenyRules: List<DomainRule>,
        deletedAllowRules: List<DomainRule>,
        prevLogLocation: String?,
        prevLogRetention: Int?,
    ) {
        if (host.uiStateFlow.value.isApplyingGuidePreset) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        host.debouncer.cancelAll()
        host.pendingBaselines.clear()
        val currentPrivIds = host.uiStateFlow.value.privacy.activeBlocklistIds

        val secRestore = changedSecKeys.associateWith { prevSec.valueFor(it) }
        val privRestore = changedPrivKeys.associateWith { prevPriv.valueFor(it) }
        val parRestore = changedParKeys.associateWith { prevPar.valueFor(it) }
        val setRestore = changedSetKeys.associateWith { prevSet.valueFor(it) }
        val blToEnable = prevPriv.activeBlocklistIds - currentPrivIds
        val blToDisable = currentPrivIds - prevPriv.activeBlocklistIds

        host.uiStateFlow.update {
            it.copy(
                security = prevSec,
                privacy = prevPriv,
                parentalControl = prevPar,
                settings = prevSet,
                denylist = prevDeny,
                allowlist = prevAllow,
                isApplyingGuidePreset = true,
            )
        }
        host.markSaving()

        host.launchProfileMutation {
            try {
                if (secRestore.isNotEmpty()) host.repository.patchSecurity(apiKey, profileId, secRestore)
                if (privRestore.isNotEmpty()) host.repository.patchPrivacy(apiKey, profileId, privRestore)
                if (parRestore.isNotEmpty()) host.repository.patchParentalControl(apiKey, profileId, parRestore)
                for (cat in enabledCategories) {
                    host.repository.setParentalCategory(apiKey, profileId, cat, false)
                }
                for (cat in disabledCategories) {
                    host.repository.setParentalCategory(
                        apiKey = apiKey,
                        profileId = profileId,
                        categoryId = cat,
                        active = true,
                        recreation = prevPar.categoryRecreation[cat] == true,
                    )
                }
                for (svc in disabledServices) {
                    host.repository.setParentalService(
                        apiKey = apiKey,
                        profileId = profileId,
                        serviceId = svc,
                        active = true,
                        recreation = prevPar.serviceRecreation[svc] == true,
                    )
                }
                for ((k, v) in setRestore) {
                    host.repository.patchSettingsKey(apiKey, profileId, k, v)
                    if (k.startsWith("logs.") && host.isCurrentSession(profileId, sessionId)) host.invalidateLogData()
                }
                if (!prevLogLocation.isNullOrBlank() || prevLogRetention != null) {
                    host.repository.patchLogMetadata(
                        apiKey = apiKey,
                        profileId = profileId,
                        retention = prevLogRetention,
                        location = prevLogLocation,
                    )
                    if (host.isCurrentSession(profileId, sessionId)) host.invalidateLogData()
                }
                for (id in blToEnable) host.repository.setBlocklistEnabled(apiKey, profileId, id, true)
                for (id in blToDisable) host.repository.setBlocklistEnabled(apiKey, profileId, id, false)
                for (nativeId in disabledNativeIds) {
                    host.repository.setNativeTrackerEnabled(apiKey, profileId, nativeId, true)
                }
                for (tld in addedTlds) host.repository.setTldBlocked(apiKey, profileId, tld, false)
                for (domain in addedAllowDomains) {
                    host.repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, domain)
                }
                for (domain in activatedAllowDomains) {
                    host.repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, domain, false)
                }
                for (rule in deletedDenyRules) {
                    host.repository.addDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id)
                    if (!rule.active) {
                        host.repository.patchDomainActive(apiKey, profileId, DomainListType.DENYLIST, rule.id, false)
                    }
                }
                for (rule in deletedAllowRules) {
                    host.repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id)
                    if (!rule.active) {
                        host.repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, rule.id, false)
                    }
                }

                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { it.copy(isApplyingGuidePreset = false) }
                host.markSaved(if (host.isEn()) "Changes undone" else "Perubahan dibatalkan")
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Configuration restored to previous state"
                        } else {
                            "Konfigurasi dikembalikan ke posisi sebelumnya"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { it.copy(isApplyingGuidePreset = false) }
                host.markError()
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().undoFailedMessage))
                host.loadAllForActiveProfile()
            }
        }
    }
}
