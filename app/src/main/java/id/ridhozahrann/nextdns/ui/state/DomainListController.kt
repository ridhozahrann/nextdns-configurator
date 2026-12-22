package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.parseBulkDomains
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.core.util.validateRewriteTarget
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import java.util.Locale

/**
 * Coordinates Denylist, Allowlist, DNS Rewrites, batch list cleanup, and troubleshooter queries.
 */
internal class DomainListController(
    private val host: MainViewModelHost,
) {
    private var troubleshooterLoadJob: Job? = null

    fun cancelJobs() {
        troubleshooterLoadJob?.cancel()
    }

    fun removeDomainsBatch(type: DomainListType, domains: List<String>) {
        if (domains.size <= 1) {
            domains.firstOrNull()?.let { deleteDomain(type, it) }
            return
        }
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val targetLower = domains.map { it.lowercase(Locale.ROOT) }.toSet()
        val prevList = host.domainListFor(type)
        val removed = prevList.filter { it.id.lowercase(Locale.ROOT) in targetLower }
        if (removed.isEmpty()) return

        host.setDomainListFor(type, prevList.filterNot { it.id.lowercase(Locale.ROOT) in targetLower })
        host.markSaving()

        host.launchProfileMutation {
            try {
                for (rule in removed) {
                    host.repository.deleteDomain(apiKey, profileId, type, rule.id)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved()
                host.clearLastChange()
                val label = type.localizedLabel(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Removed ${removed.size} domains from $label"
                        } else {
                            "${removed.size} domain dihapus dari $label"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.setDomainListFor(type, prevList)
                host.markError()
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().saveFailedUnchanged))
                host.loadAllForActiveProfile()
            }
        }
    }

    fun pauseDomainsBatch(type: DomainListType, domains: List<String>) {
        if (domains.size <= 1) {
            domains.firstOrNull()?.let { toggleDomainActive(type, it, false) }
            return
        }
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val targetLower = domains.map { it.lowercase(Locale.ROOT) }.toSet()
        val prevList = host.domainListFor(type)
        val toPause = prevList.filter { it.active && it.id.lowercase(Locale.ROOT) in targetLower }
        if (toPause.isEmpty()) return

        host.setDomainListFor(
            type,
            prevList.map { if (it.id.lowercase(Locale.ROOT) in targetLower) it.copy(active = false) else it },
        )
        host.markSaving()

        host.launchProfileMutation {
            try {
                for (rule in toPause) {
                    host.repository.patchDomainActive(apiKey, profileId, type, rule.id, false)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved()
                host.clearLastChange()
                val label = type.localizedLabel(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Paused ${toPause.size} domains in $label"
                        } else {
                            "${toPause.size} domain dijeda di $label"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.setDomainListFor(type, prevList)
                host.markError()
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().saveFailedUnchanged))
                host.loadAllForActiveProfile()
            }
        }
    }

    fun loadRecentBlockedForTroubleshooter() {
        val apiKey = host.currentApiKey() ?: return
        val state = host.uiStateFlow.value
        val profileId = state.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        troubleshooterLoadJob?.cancel()
        if (state.hasLoadedProfileData && !state.settings.valueFor("logs.enabled", fallback = true)) {
            host.uiStateFlow.update {
                it.copy(recentBlockedLogs = emptyList(), isLoadingRecentBlocked = false, recentBlockedLoadError = null)
            }
            return
        }
        troubleshooterLoadJob = host.scope.launch {
            host.uiStateFlow.update { it.copy(isLoadingRecentBlocked = true, recentBlockedLoadError = null) }
            try {
                val page = host.repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = "blocked",
                    limit = 40,
                    locale = host.apiLocale(),
                )
                if (!isActive || !host.isCurrentSession(profileId, sessionId)) return@launch
                val unique = page.entries
                    .filter { it.domain.isNotBlank() && it.domain != "-" }
                    .distinctBy { entry ->
                        Triple(
                            entry.domain.lowercase(Locale.ROOT),
                            entry.deviceId,
                            entry.deviceName?.trim()?.lowercase(Locale.ROOT)?.takeIf { entry.deviceId.isNullOrBlank() },
                        )
                    }
                    .take(20)
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingRecentBlocked = false,
                        recentBlockedLogs = unique,
                        recentBlockedLoadError = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isActive || !host.isCurrentSession(profileId, sessionId)) return@launch
                val message = (e as? NextDnsException)?.localizedMessage(host.isEn()) ?: host.s().troubleshooterRecentLoadError
                host.uiStateFlow.update { it.copy(isLoadingRecentBlocked = false, recentBlockedLoadError = message) }
            }
        }
    }

    fun allowDomainQuick(domain: String) {
        if (host.requireEditableProfile() == null) return
        val normalized = normalizeDomainInput(domain)
        if (validateDomain(normalized, host.isEn()) != null) return
        val existing = host.uiStateFlow.value.allowlist.firstOrNull { it.id.equals(normalized, ignoreCase = true) }
        if (existing != null) {
            if (!existing.active) {
                toggleDomainActive(DomainListType.ALLOWLIST, existing.id, true)
            } else {
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "$normalized is already allowed" else "$normalized sudah ada di Allowlist",
                    ),
                )
            }
            return
        }
        addDomainInternal(
            type = DomainListType.ALLOWLIST,
            domain = normalized,
            active = true,
            showUndo = true,
        )
    }

    fun addDomain(
        type: DomainListType,
        rawDomain: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (host.requireEditableProfile() == null) {
            onValidationError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val error = validateDomain(
            input = rawDomain,
            isEnglish = host.isEn(),
            allowBareTld = (type == DomainListType.DENYLIST),
        )
        if (error != null) {
            onValidationError(error)
            return
        }
        val domain = normalizeDomainInput(rawDomain)
        addDomainInternal(
            type = type,
            domain = domain,
            active = true,
            onDuplicateError = onValidationError,
            onSuccess = onSuccess,
        )
    }

    fun addDomainsBulk(
        type: DomainListType,
        rawInput: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (host.requireEditableProfile() == null) {
            onValidationError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val domains = parseBulkDomains(rawInput)
        if (domains.isEmpty()) {
            val emptyErr = validateDomain(
                input = "",
                isEnglish = host.isEn(),
                allowBareTld = (type == DomainListType.DENYLIST),
            ) ?: if (host.isEn()) "Domain name cannot be empty." else "Nama domain tidak boleh kosong."
            onValidationError(emptyErr)
            return
        }
        if (domains.size == 1) {
            addDomain(type, domains.first(), onValidationError, onSuccess)
            return
        }
        val allowBareTld = type == DomainListType.DENYLIST
        for (domain in domains) {
            val err = validateDomain(
                input = domain,
                isEnglish = host.isEn(),
                allowBareTld = allowBareTld,
            )
            if (err != null) {
                onValidationError("$domain: $err")
                return
            }
        }
        val apiKey = host.currentApiKey()
        if (apiKey == null) {
            onValidationError(if (host.isEn()) "Session expired" else "Sesi berakhir")
            return
        }
        val profileId = host.requireEditableProfile()?.id
        if (profileId == null) {
            onValidationError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val sessionId = host.currentProfileSessionId()
        host.markSaving()

        host.launchProfileMutation {
            var addedCount = 0
            var reactivatedCount = 0
            var skippedCount = 0
            var failedCount = 0
            var lastError: String? = null

            for (domain in domains) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                val existing = host.domainListFor(type).firstOrNull { it.id.equals(domain, ignoreCase = true) }
                if (existing != null) {
                    if (existing.active) {
                        skippedCount++
                        continue
                    }
                    try {
                        host.repository.patchDomainActive(apiKey, profileId, type, existing.id, true)
                        if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                        host.applyDomainActiveInMemory(type, existing.id, true)
                        reactivatedCount++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: NextDnsException) {
                        failedCount++
                        lastError = e.localizedMessage(host.isEn())
                        if (e.isRateLimited || e.isUnauthorized) break
                    } catch (_: Exception) {
                        failedCount++
                    }
                    continue
                }

                try {
                    host.repository.addDomain(apiKey, profileId, type, domain)
                    if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                    val currentList = host.domainListFor(type)
                    if (currentList.none { it.id.equals(domain, ignoreCase = true) }) {
                        host.setDomainListFor(type, listOf(DomainRule(id = domain, active = true)) + currentList)
                    }
                    addedCount++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: NextDnsException) {
                    failedCount++
                    lastError = e.localizedMessage(host.isEn())
                    if (e.isRateLimited || e.isUnauthorized) break
                } catch (_: Exception) {
                    failedCount++
                }
            }

            if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
            val changedCount = addedCount + reactivatedCount
            val label = type.localizedLabel(host.isEn())
            if (failedCount == 0) {
                host.markSaved()
                if (changedCount > 0) host.clearLastChange()
                onSuccess()
                val msg = when {
                    changedCount == 0 && skippedCount > 0 -> if (host.isEn()) {
                        "All $skippedCount domains are already active in $label"
                    } else {
                        "Semua $skippedCount domain sudah aktif di $label"
                    }
                    skippedCount > 0 -> if (host.isEn()) {
                        "Added $changedCount domains to $label ($skippedCount already active)"
                    } else {
                        "$changedCount domain ditambahkan ke $label ($skippedCount sudah aktif)"
                    }
                    else -> if (host.isEn()) {
                        "Added $changedCount domains to $label"
                    } else {
                        "$changedCount domain ditambahkan ke $label"
                    }
                }
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            } else if (changedCount > 0) {
                host.markError()
                host.clearLastChange()
                onSuccess()
                val msg = if (host.isEn()) {
                    "Added $changedCount domains to $label ($failedCount failed)"
                } else {
                    "$changedCount domain ditambahkan ke $label ($failedCount gagal)"
                }
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            } else {
                host.markError()
                val errMsg = lastError ?: if (host.isEn()) "Failed to add domains" else "Gagal menambah domain"
                onValidationError(errMsg)
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(errMsg))
            }
        }
    }

    fun addRewrite(
        rawName: String,
        rawContent: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (host.requireEditableProfile() == null) {
            onValidationError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val nameError = validateDomain(rawName, isEnglish = host.isEn(), allowBareTld = false)
        if (nameError != null) {
            onValidationError(nameError)
            return
        }
        val contentError = validateRewriteTarget(rawContent, isEnglish = host.isEn())
        if (contentError != null) {
            onValidationError(contentError)
            return
        }
        val normalizedName = normalizeDomainInput(rawName)
        val cleanContent = rawContent.trim()
        val duplicate = host.uiStateFlow.value.rewrites.any {
            it.name.equals(normalizedName, ignoreCase = true) &&
                it.content.equals(cleanContent, ignoreCase = true)
        }
        if (duplicate) {
            onValidationError(
                if (host.isEn()) {
                    "Rewrite $normalizedName -> $cleanContent already exists."
                } else {
                    "Rewrite $normalizedName -> $cleanContent sudah ada."
                },
            )
            return
        }
        val apiKey = host.currentApiKey()
        if (apiKey == null) {
            onValidationError(if (host.isEn()) "Session expired" else "Sesi berakhir")
            return
        }
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        host.markSaving()

        host.launchProfileMutation {
            try {
                val created = host.repository.addRewrite(apiKey, profileId, normalizedName, cleanContent)
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { state ->
                    val filtered = state.rewrites.filterNot { it.id == created.id }
                    state.copy(rewrites = listOf(created) + filtered)
                }
                host.markSaved()
                host.clearLastChange()
                onSuccess()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Added rewrite ${created.name} -> ${created.content}"
                        } else {
                            "Rewrite ditambahkan: ${created.name} -> ${created.content}"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markError()
                val msg = e.localizedMessage(host.isEn())
                onValidationError(msg)
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markError()
                val msg = if (host.isEn()) "Failed to add DNS rewrite." else "Gagal menambah DNS rewrite."
                onValidationError(msg)
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun deleteRewrite(rewrite: DnsRewrite) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val existing = host.uiStateFlow.value.rewrites
        val removedIndex = existing.indexOfFirst { it.id == rewrite.id }
        if (removedIndex < 0) return

        host.uiStateFlow.update { state ->
            state.copy(rewrites = state.rewrites.filterNot { it.id == rewrite.id })
        }
        host.markSaving()

        host.launchProfileMutation {
            try {
                host.repository.deleteRewrite(apiKey, profileId, rewrite.id)
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved()
                host.clearLastChange()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (host.isEn()) {
                            "Removed rewrite ${rewrite.name}"
                        } else {
                            "Rewrite ${rewrite.name} dihapus"
                        },
                        actionLabel = host.s().undo,
                        onAction = host.profileAction(profileId, sessionId) {
                            addRewrite(rewrite.name, rewrite.content)
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update { state ->
                    if (state.rewrites.none { it.id == rewrite.id }) {
                        val restored = state.rewrites.toMutableList().apply {
                            add(removedIndex.coerceIn(0, size), rewrite)
                        }
                        state.copy(rewrites = restored)
                    } else {
                        state
                    }
                }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to delete rewrite ${rewrite.name}" else "Gagal menghapus rewrite ${rewrite.name}",
                    ),
                )
            }
        }
    }

    private fun addDomainInternal(
        type: DomainListType,
        domain: String,
        active: Boolean,
        showUndo: Boolean = false,
        fromUndo: Boolean = false,
        onDuplicateError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        val apiKey = host.currentApiKey()
        if (apiKey == null) {
            onDuplicateError(if (host.isEn()) "Session expired" else "Sesi berakhir")
            return
        }
        val profileId = host.requireEditableProfile()?.id
        if (profileId == null) {
            onDuplicateError(host.s().viewerReadOnlyActionBlocked)
            return
        }
        val sessionId = host.currentProfileSessionId()

        val existing = host.domainListFor(type)
        val existingRule = existing.firstOrNull { it.id.equals(domain, ignoreCase = true) }
        if (existingRule != null) {
            if (!existingRule.active && active) {
                toggleDomainActive(type, existingRule.id, true, fromUndo = fromUndo)
                val label = type.localizedLabel(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Reactivated ${existingRule.id} in $label" else "${existingRule.id} diaktifkan kembali di $label",
                    ),
                )
                onSuccess()
                return
            }
            val label = type.localizedLabel(host.isEn())
            onDuplicateError(
                if (host.isEn()) "$domain is already in $label." else "$domain sudah ada di $label.",
            )
            return
        }

        val optimistic = listOf(DomainRule(id = domain, active = active)) + existing
        host.setDomainListFor(type, optimistic)
        host.markSaving()

        host.launchProfileMutation {
            try {
                host.repository.addDomain(apiKey, profileId, type, domain)
                if (!active) {
                    host.repository.patchDomainActive(apiKey, profileId, type, domain, false)
                }
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved()
                if (!fromUndo) {
                    host.recordLastChange("domainAdd", encodeDomainChangeId(type, domain), active, domain)
                } else {
                    host.clearLastChange()
                }
                onSuccess()
                val label = type.localizedLabel(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (host.isEn()) "Added $domain to $label" else "$domain ditambahkan ke $label",
                        actionLabel = if (showUndo) (if (host.isEn()) "Undo" else "Urungkan") else null,
                        onAction = if (showUndo) host.profileAction(profileId, sessionId) { deleteDomain(type, domain, fromUndo = true) } else null,
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.setDomainListFor(type, host.domainListFor(type).filterNot { it.id.equals(domain, ignoreCase = true) })
                host.markError()
                val msg = if (host.isEn()) {
                    "Failed to add domain: ${e.localizedMessage(true)}"
                } else {
                    "Gagal menambah domain: ${e.userMessage}"
                }
                onDuplicateError(msg)
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.setDomainListFor(type, host.domainListFor(type).filterNot { it.id.equals(domain, ignoreCase = true) })
                host.markError()
                val msg = if (host.isEn()) "Failed to add domain" else "Gagal menambah domain"
                onDuplicateError(msg)
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun restoreDomain(type: DomainListType, domain: String, active: Boolean) {
        addDomainInternal(
            type = type,
            domain = domain,
            active = active,
            fromUndo = true,
        )
    }

    fun toggleDomainActive(
        type: DomainListType,
        domain: String,
        active: Boolean,
        fromUndo: Boolean = false,
    ) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val debounceKey = "$profileId:${type.endpointSegment}:$domain"
        val baseline = host.pendingBaselines.getOrPut(debounceKey) {
            host.domainListFor(type).firstOrNull { it.id == domain }?.active ?: true
        }

        host.applyDomainActiveInMemory(type, domain, active)
        host.markSaving()

        host.debouncer.run(debounceKey) {
            host.pendingBaselines.remove(debounceKey)
            if (active == baseline) {
                host.clearSavingIfIdle()
                return@run
            }
            try {
                host.repository.patchDomainActive(apiKey, profileId, type, domain, active)
                if (!host.isCurrentSession(profileId, sessionId)) return@run
                host.markSaved()
                if (!fromUndo) {
                    host.recordLastChange("domainActive", encodeDomainChangeId(type, domain), active, domain)
                } else {
                    host.clearLastChange()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@run
                host.applyDomainActiveInMemory(type, domain, baseline)
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to update status for $domain" else "Gagal mengubah status $domain",
                    ),
                )
            }
        }
    }

    fun deleteDomain(type: DomainListType, domain: String, fromUndo: Boolean = false) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.requireEditableProfile()?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val existing = host.domainListFor(type)
        val removedIndex = existing.indexOfFirst { it.id == domain }
        val removedRule = existing.getOrNull(removedIndex) ?: return

        host.setDomainListFor(type, existing.filterNot { it.id == domain })
        host.markSaving()

        host.launchProfileMutation {
            try {
                host.repository.deleteDomain(apiKey, profileId, type, domain)
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markSaved()
                if (!fromUndo) {
                    host.recordLastChange(
                        "domainDelete",
                        encodeDomainChangeId(type, removedRule.id),
                        removedRule.active,
                        removedRule.id,
                    )
                } else {
                    host.clearLastChange()
                }
                val label = type.localizedLabel(host.isEn())
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (host.isEn()) {
                            "Removed $domain from $label"
                        } else {
                            "$domain dihapus dari $label"
                        },
                        actionLabel = if (fromUndo) null else host.s().undo,
                        onAction = if (fromUndo) {
                            null
                        } else {
                            host.profileAction(profileId, sessionId) {
                                addDomainInternal(
                                    type = type,
                                    domain = removedRule.id,
                                    active = removedRule.active,
                                    fromUndo = true,
                                )
                            }
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                val current = host.domainListFor(type)
                if (current.none { it.id == removedRule.id }) {
                    val restored = current.toMutableList().apply {
                        add(removedIndex.coerceIn(0, size), removedRule)
                    }
                    host.setDomainListFor(type, restored)
                }
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to delete $domain" else "Gagal menghapus $domain",
                    ),
                )
            }
        }
    }
}
