package com.nanami.koishi.feature.tools.currency_converter

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyApi
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConstants
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterCalculator
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterData
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyConverterRepository
import com.nanami.koishi.feature.tools.currency_converter.engine.CurrencyInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UserMessage(
    @StringRes val resId: Int,
    val args: List<String> = emptyList()
)

private data class SearchAndFilterState(
    val query: String,
    val filter: CurrencyCategoryFilter,
    val refreshing: Boolean,
    val showAddSheet: Boolean,
    val message: UserMessage?
)

private data class ActiveInputState(
    val code: String = "CNY",
    val amountInput: String = "100"
)

class CurrencyConverterViewModel(
    application: Application,
    private val repository: CurrencyConverterRepository
) : AndroidViewModel(application) {

    private val isChineseLocale: Boolean
        get() = getApplication<Application>().resources.configuration.locales[0].language.startsWith("zh")

    var activeCurrencyCode by mutableStateOf("CNY")
        private set

    var activeAmountInput by mutableStateOf("100")
        private set

    private val _inputState = MutableStateFlow(ActiveInputState("CNY", "100"))
    private val _isRefreshing = MutableStateFlow(false)
    private val _showAddCurrencySheet = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _categoryFilter = MutableStateFlow(CurrencyCategoryFilter.ALL)
    private val _allCurrencies = MutableStateFlow<List<CurrencyInfo>>(CurrencyApi.getFallbackCurrencies())
    private val _userMessage = MutableStateFlow<UserMessage?>(null)

    private var latestStoredData: CurrencyConverterData? = null
    private var hasInitializedInput = false
    private var hasUserEditedInput = false
    private var persistInputJob: Job? = null
    private var hasPendingPersist = false

    private val _searchAndFilterFlow = combine(
        _searchQuery,
        _categoryFilter,
        _isRefreshing,
        _showAddCurrencySheet,
        _userMessage
    ) { query, filter, refreshing, showAdd, msg ->
        SearchAndFilterState(query, filter, refreshing, showAdd, msg)
    }

    val uiState: StateFlow<CurrencyConverterUiState> = combine(
        repository.dataFlow,
        _allCurrencies,
        _searchAndFilterFlow,
        _inputState
    ) { storedData: CurrencyConverterData, currencies: List<CurrencyInfo>, sfState: SearchAndFilterState, inputState: ActiveInputState ->
        latestStoredData = storedData
        val isZh = isChineseLocale
        val selectedSet = storedData.selectedCurrencies.toSet()
        val activeCode = inputState.code
        val activeInput = inputState.amountInput
        val rates = storedData.rates

        val currencyMap = currencies.associateBy { it.code }

        val rows = storedData.selectedCurrencies.map { code ->
            val info = currencyMap[code] ?: CurrencyInfo(
                code = code,
                name = code,
                symbol = CurrencyConstants.resolveSymbol(code, null),
                isPreciousMetal = CurrencyConstants.isMetal(code)
            )
            val displayName = CurrencyConstants.getDisplayName(code, info.name, isZh)
            val symbol = info.symbol ?: CurrencyConstants.resolveSymbol(code, null)
            val isCurrentActive = code.equals(activeCode, ignoreCase = true)

            val formattedAmount = if (isCurrentActive) {
                activeInput
            } else {
                CurrencyConverterCalculator.convertAndFormatRow(
                    activeInput = activeInput,
                    activeCode = activeCode,
                    targetCode = code,
                    rates = rates,
                    isTargetMetal = info.isPreciousMetal
                )
            }

            val unitRateText = CurrencyConverterCalculator.buildUnitRateText(
                activeCode = activeCode,
                targetCode = code,
                rates = rates,
                isTargetMetal = info.isPreciousMetal,
                isZh = isZh
            )

            CurrencyConversionRow(
                code = code,
                displayName = displayName,
                originalName = info.name,
                symbol = symbol,
                flag = info.flag,
                isPreciousMetal = info.isPreciousMetal,
                formattedAmount = formattedAmount,
                unitRateText = unitRateText,
                isActive = isCurrentActive
            )
        }

        val filteredCurrencies = currencies.filter { currency ->
            val matchesFilter = when (sfState.filter) {
                CurrencyCategoryFilter.ALL -> true
                CurrencyCategoryFilter.FIAT -> !currency.isPreciousMetal
                CurrencyCategoryFilter.METALS -> currency.isPreciousMetal
            }
            val matchesQuery = sfState.query.isBlank() ||
                    currency.code.contains(sfState.query, ignoreCase = true) ||
                    currency.name.contains(sfState.query, ignoreCase = true) ||
                    CurrencyConstants.getDisplayName(currency.code, currency.name, true).contains(sfState.query, ignoreCase = true) ||
                    (currency.symbol != null && currency.symbol.contains(sfState.query, ignoreCase = true))

            matchesFilter && matchesQuery
        }

        CurrencyConverterUiState(
            rows = rows,
            activeCurrencyCode = activeCode,
            activeAmountInput = activeInput,
            ratesDate = storedData.ratesDate,
            lastUpdatedText = formatTimestamp(storedData.lastUpdatedTimestamp),
            isRefreshing = sfState.refreshing,
            showAddCurrencySheet = sfState.showAddSheet,
            searchQuery = sfState.query,
            categoryFilter = sfState.filter,
            availableCurrencies = filteredCurrencies,
            selectedCurrencyCodes = selectedSet,
            userMessageRes = sfState.message?.resId,
            userMessageArgs = sfState.message?.args.orEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CurrencyConverterUiState()
    )

    init {
        viewModelScope.launch {
            val initial = repository.dataFlow.first()
            latestStoredData = initial
            if (!hasInitializedInput && !hasUserEditedInput) {
                hasInitializedInput = true
                val sanitized = CurrencyConverterCalculator.sanitizeNumberInput(initial.activeAmountText)
                setInMemoryActiveInput(initial.activeCurrencyCode, sanitized)
            }
        }
        loadCurrenciesCatalog()
        checkAndRefreshRatesOnStartup()
    }

    private fun setInMemoryActiveInput(code: String, amountInput: String) {
        activeCurrencyCode = code
        activeAmountInput = amountInput
        _inputState.value = ActiveInputState(code, amountInput)
    }

    private fun schedulePersistInput(code: String, amountText: String) {
        persistInputJob?.cancel()
        hasPendingPersist = true
        persistInputJob = viewModelScope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            repository.updateActiveInput(code, amountText)
            hasPendingPersist = false
        }
    }

    override fun onCleared() {
        persistInputJob?.cancel()
        if (hasPendingPersist) {
            hasPendingPersist = false
            val code = activeCurrencyCode
            val amount = activeAmountInput
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { repository.updateActiveInput(code, amount) }
            }
        }
        super.onCleared()
    }

    private fun loadCurrenciesCatalog() {
        viewModelScope.launch {
            try {
                val fetched = CurrencyApi.fetchCurrencies()
                if (fetched.isNotEmpty()) {
                    _allCurrencies.value = fetched
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun checkAndRefreshRatesOnStartup() {
        viewModelScope.launch {
            val current = repository.currentData()
            val hourInMillis = 3600_000L
            if (current.lastUpdatedTimestamp == 0L || System.currentTimeMillis() - current.lastUpdatedTimestamp > hourInMillis * 2) {
                refreshRatesInternal(silent = true)
            }
        }
    }

    fun onEvent(event: CurrencyConverterUiEvent) {
        when (event) {
            is CurrencyConverterUiEvent.OnActiveCurrencyChange -> {
                hasUserEditedInput = true
                val targetCode = event.code
                if (targetCode.equals(activeCurrencyCode, ignoreCase = true)) return
                persistInputJob?.cancel()
                hasPendingPersist = false

                val cached = latestStoredData
                if (cached != null) {
                    val newInput = CurrencyConverterCalculator.convertInputForSwitch(
                        currentInput = activeAmountInput,
                        fromCode = activeCurrencyCode,
                        toCode = targetCode,
                        rates = cached.rates
                    )
                    setInMemoryActiveInput(targetCode, newInput)
                    persistInputJob = viewModelScope.launch {
                        repository.updateActiveInput(targetCode, newInput)
                    }
                } else {
                    viewModelScope.launch {
                        val current = repository.currentData()
                        latestStoredData = current
                        val newInput = CurrencyConverterCalculator.convertInputForSwitch(
                            currentInput = activeAmountInput,
                            fromCode = activeCurrencyCode,
                            toCode = targetCode,
                            rates = current.rates
                        )
                        setInMemoryActiveInput(targetCode, newInput)
                        repository.updateActiveInput(targetCode, newInput)
                    }
                }
            }

            is CurrencyConverterUiEvent.OnAmountInputChange -> {
                hasUserEditedInput = true
                val sanitized = CurrencyConverterCalculator.sanitizeNumberInput(event.amountText)
                if (sanitized != activeAmountInput) {
                    val code = activeCurrencyCode
                    setInMemoryActiveInput(code, sanitized)
                    schedulePersistInput(code, sanitized)
                }
            }

            is CurrencyConverterUiEvent.OnAddCurrency -> {
                viewModelScope.launch {
                    latestStoredData = repository.addCurrency(event.code)
                    _userMessage.value = UserMessage(R.string.currency_converter_added_success, listOf(event.code))
                }
            }

            is CurrencyConverterUiEvent.OnRemoveCurrency -> {
                hasUserEditedInput = true
                val cached = latestStoredData
                if (cached != null && cached.selectedCurrencies.size <= 2) {
                    _userMessage.value = UserMessage(R.string.currency_converter_min_limit_hint)
                    return
                }

                val previousActiveCode = activeCurrencyCode
                val previousAmountInput = activeAmountInput
                val removingActive = event.code.equals(previousActiveCode, ignoreCase = true)

                if (cached != null) {
                    val remaining = cached.selectedCurrencies.filterNot { it.equals(event.code, ignoreCase = true) }
                    if (remaining.size == cached.selectedCurrencies.size) return

                    persistInputJob?.cancel()
                    hasPendingPersist = false

                    if (removingActive) {
                        val newActive = remaining.firstOrNull() ?: "USD"
                        val newInput = CurrencyConverterCalculator.convertInputForSwitch(
                            currentInput = previousAmountInput,
                            fromCode = previousActiveCode,
                            toCode = newActive,
                            rates = cached.rates
                        )
                        setInMemoryActiveInput(newActive, newInput)
                    }

                    viewModelScope.launch {
                        val updated = repository.removeCurrency(
                            code = event.code,
                            currentActiveCode = previousActiveCode,
                            currentActiveAmountText = previousAmountInput
                        )
                        latestStoredData = updated
                        _userMessage.value = UserMessage(R.string.currency_converter_removed_success, listOf(event.code))
                    }
                } else {
                    viewModelScope.launch {
                        val current = repository.currentData()
                        latestStoredData = current
                        if (current.selectedCurrencies.size <= 2) {
                            _userMessage.value = UserMessage(R.string.currency_converter_min_limit_hint)
                        } else {
                            persistInputJob?.cancel()
                            hasPendingPersist = false
                            val updated = repository.removeCurrency(
                                code = event.code,
                                currentActiveCode = previousActiveCode,
                                currentActiveAmountText = previousAmountInput
                            )
                            latestStoredData = updated
                            if (removingActive) {
                                setInMemoryActiveInput(updated.activeCurrencyCode, updated.activeAmountText)
                            }
                            _userMessage.value = UserMessage(R.string.currency_converter_removed_success, listOf(event.code))
                        }
                    }
                }
            }

            is CurrencyConverterUiEvent.OnRefreshRates -> {
                viewModelScope.launch {
                    refreshRatesInternal(silent = false)
                }
            }

            is CurrencyConverterUiEvent.OnOpenAddCurrencySheet -> {
                _searchQuery.value = ""
                _categoryFilter.value = CurrencyCategoryFilter.ALL
                _showAddCurrencySheet.value = true
            }

            is CurrencyConverterUiEvent.OnDismissAddCurrencySheet -> {
                _showAddCurrencySheet.value = false
            }

            is CurrencyConverterUiEvent.OnSearchQueryChange -> {
                _searchQuery.value = event.query
            }

            is CurrencyConverterUiEvent.OnCategoryFilterChange -> {
                _categoryFilter.value = event.filter
            }

            is CurrencyConverterUiEvent.OnDismissMessage -> {
                _userMessage.value = null
            }

            is CurrencyConverterUiEvent.OnCopyAmount -> {
                _userMessage.value = UserMessage(R.string.currency_converter_amount_copied)
            }

            is CurrencyConverterUiEvent.OnClearInput -> {
                hasUserEditedInput = true
                persistInputJob?.cancel()
                hasPendingPersist = false
                val code = activeCurrencyCode
                setInMemoryActiveInput(code, "")
                persistInputJob = viewModelScope.launch {
                    repository.updateActiveInput(code, "")
                }
            }
        }
    }

    private suspend fun refreshRatesInternal(silent: Boolean) {
        _isRefreshing.value = true
        try {
            val (date, rates) = CurrencyApi.fetchRates("USD")
            latestStoredData = repository.updateRates(date, rates)
            if (!silent) {
                _userMessage.value = UserMessage(R.string.currency_converter_refresh_success)
            }
        } catch (_: Exception) {
            if (!silent) {
                _userMessage.value = UserMessage(R.string.currency_converter_refresh_failed)
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    private fun formatTimestamp(timestamp: Long): String {
        if (timestamp == 0L) return ""
        val diff = System.currentTimeMillis() - timestamp
        val minutes = diff / 60000
        return when {
            minutes < 1 -> if (isChineseLocale) "刚刚" else "Just now"
            minutes < 60 -> if (isChineseLocale) "${minutes}分钟前" else "${minutes}m ago"
            else -> {
                val hours = minutes / 60
                if (hours < 24) {
                    if (isChineseLocale) "${hours}小时前" else "${hours}h ago"
                } else {
                    val days = hours / 24
                    if (isChineseLocale) "${days}天前" else "${days}d ago"
                }
            }
        }
    }

    private companion object {
        const val PERSIST_DEBOUNCE_MS = 300L
    }
}
