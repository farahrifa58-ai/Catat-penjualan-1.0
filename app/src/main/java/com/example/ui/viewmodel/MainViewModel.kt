package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.AppDatabase
import com.example.data.local.entity.DepositEntity
import com.example.data.local.entity.DepositItemEntity
import com.example.data.local.entity.ExpenseCategory
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.MenuItemEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.local.entity.StallEntity
import com.example.data.local.entity.StallMenuPriceEntity
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.repository.FirestoreAppRepository
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.BusinessProfile
import com.example.model.DepositWithDetails
import com.example.model.ExpenseTemplate
import com.example.model.ReportSummary
import com.example.model.TranslationHelper
import com.example.util.AppConfig
import com.example.util.FormatUtils
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.example.worker.AutoBackupWorker
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class ScreenDestination {
    SPLASH,
    BERANDA,
    SETORAN,
    PENJUALAN,
    RIWAYAT,
    MENU,
    LAPAK,
    ATUR_HARGA,
    PENGATURAN,
    PENGELUARAN,
    TENTANG,
    TUTORIAL,
    DETAIL_TRANSAKSI,
    POSTER_PROMOSI
}

class MainViewModel(
    private val appContext: Context,
    val userId: String,
    private val repository: FirestoreAppRepository,
    private val preferences: UserPreferences
) : ViewModel() {

    val language: StateFlow<AppLanguage> = preferences.language
    val themeMode: StateFlow<AppThemeMode> = preferences.themeMode
    val lastBackupTime: StateFlow<Long> = preferences.lastBackupTime
    val lastSyncTime: StateFlow<Long> = preferences.lastSyncTime
    val hasPendingSync: StateFlow<Boolean> = preferences.hasPendingSync
    val expenseTemplates: StateFlow<List<ExpenseTemplate>> = preferences.expenseTemplates

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _currentScreen = MutableStateFlow(ScreenDestination.BERANDA)
    val currentScreen: StateFlow<ScreenDestination> = _currentScreen.asStateFlow()

    private val _selectedDate = MutableStateFlow(FormatUtils.getTodayDateIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _selectedDepositIdForDetail = MutableStateFlow<Long?>(null)
    private val _selectedDepositIdForSales = MutableStateFlow<Long?>(null)

    private val _selectedStallForDeposit = MutableStateFlow<Long?>(null)
    val selectedStallForDeposit: StateFlow<Long?> = _selectedStallForDeposit.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    private fun <T> Flow<T>.safeFirestoreStream(path: String, fallback: T): Flow<T> {
        return catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (error is CancellationException && firestoreError == null) throw error
            val ex = (firestoreError ?: error as? Exception) ?: RuntimeException(error)
            handleFirestoreError(ex, OperationType.LIST, path)
            emit(fallback)
        }
    }

    // Cloud-synced business profile per account (kept eagerly active so listeners never drop across tabs)
    val businessProfile: StateFlow<BusinessProfile> = repository.userProfile
        .map { doc -> doc?.toBusinessProfile() ?: preferences.businessProfile.value }
        .safeFirestoreStream("users/$userId", preferences.businessProfile.value)
        .stateIn(viewModelScope, SharingStarted.Eagerly, preferences.businessProfile.value)

    // Stalls (user-scoped in Firestore)
    val allStalls: StateFlow<List<StallEntity>> = repository.allStalls
        .safeFirestoreStream("users/$userId/stalls", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeStalls: StateFlow<List<StallEntity>> = repository.activeStalls
        .safeFirestoreStream("users/$userId/stalls", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Stall prices (user-scoped in Firestore)
    val allStallPrices: StateFlow<List<StallMenuPriceEntity>> = repository.allStallPrices
        .safeFirestoreStream("users/$userId/stall_prices", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Menu catalogs (user-scoped in Firestore)
    val allMenuItems: StateFlow<List<MenuItemEntity>> = repository.allMenuItems
        .safeFirestoreStream("users/$userId/menus", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeMenuItems: StateFlow<List<MenuItemEntity>> = repository.activeMenuItems
        .safeFirestoreStream("users/$userId/menus", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // All deposits with reactive details (user-scoped in Firestore)
    val allDeposits: StateFlow<List<DepositWithDetails>> = repository.allDeposits
        .safeFirestoreStream("users/$userId/deposits", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Live reactive selections derived from allDeposits so detail & sales screens never hold stale snapshots
    val selectedDepositForDetail: StateFlow<DepositWithDetails?> = combine(
        allDeposits,
        _selectedDepositIdForDetail
    ) { deposits, targetId ->
        targetId?.let { id -> deposits.find { it.deposit.id == id } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val selectedDepositForSales: StateFlow<DepositWithDetails?> = combine(
        allDeposits,
        _selectedDepositIdForSales
    ) { deposits, targetId ->
        targetId?.let { id -> deposits.find { it.deposit.id == id } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Operational & raw material expenses (user-scoped in Firestore)
    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .safeFirestoreStream("users/$userId/expenses", emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Reactive filtered deposits for the selected date on Beranda
    val selectedDateDeposits: StateFlow<List<DepositWithDetails>> = combine(allDeposits, selectedDate) { deposits, date ->
        val normalizedDate = date.trim()
        deposits.filter { it.deposit.date.trim() == normalizedDate }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Reactive filtered expenses for the selected date on Beranda
    val selectedDateExpenses: StateFlow<List<ExpenseEntity>> = combine(allExpenses, selectedDate) { expenses, date ->
        val normalizedDate = date.trim()
        expenses.filter { it.date.trim() == normalizedDate }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Unified real-time Dashboard summary observing deposits, menu HPP, expenses, and date changes
    val dashboardSummary: StateFlow<ReportSummary> = combine(
        selectedDateDeposits,
        allMenuItems,
        selectedDateExpenses,
        language
    ) { deposits, menus, expenses, lang ->
        val defaultStall = TranslationHelper.get(lang).lapak
        ReportSummary.calculate(
            deposits = deposits,
            defaultStallName = defaultStall,
            menuItems = menus,
            expenses = expenses
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ReportSummary.calculate(deposits = emptyList())
    )

    // Helper strings getter based on current language
    val strings: AppStrings
        get() = TranslationHelper.get(language.value)

    val isTrial: Boolean get() = AppConfig.IS_TRIAL

    private val _isTrialExpired = MutableStateFlow(false)
    val isTrialExpired: StateFlow<Boolean> = _isTrialExpired.asStateFlow()

    private val _trialMinutesElapsed = MutableStateFlow(0L)
    val trialMinutesElapsed: StateFlow<Long> = _trialMinutesElapsed.asStateFlow()

    fun checkTrialStatus() {
        AppConfig.initTrialTracking(appContext)
        val elapsed = AppConfig.getElapsedMinutes(appContext)
        _trialMinutesElapsed.value = elapsed
        _isTrialExpired.value = AppConfig.isTrialExpired(appContext)
    }

    init {
        checkTrialStatus()
        scheduleHourlyAutoBackup()
        viewModelScope.launch {
            val shouldCheckUpgrade = !preferences.hasAppliedCustomStallTemplateV2(userId)
            repository.ensureInitialSampleDataSeeded(
                shouldCheckLegacySampleUpgrade = shouldCheckUpgrade,
                onTemplateChecked = {
                    preferences.markCustomStallTemplateV2Applied(userId)
                }
            )
            // Automatically restore all cloud collections into local Room on login / startup
            _isSyncing.value = true
            try {
                repository.restoreCloudToRoom()
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun scheduleHourlyAutoBackup() {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val workRequest = PeriodicWorkRequestBuilder<AutoBackupWorker>(
                1L, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                AutoBackupWorker.UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        } catch (_: Exception) {
        }
    }

    fun syncNow(showToast: Boolean = true) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                repository.forceSyncNow()
                    .onSuccess {
                        if (showToast) {
                            _userMessage.emit("Sinkronisasi cloud berhasil")
                        }
                    }
                    .onFailure { err ->
                        if (showToast) {
                            _userMessage.emit(err.message ?: "Sinkronisasi tertunda (mode offline)")
                        }
                    }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun refreshDashboard() {
        if (_isRefreshingHome.value) return
        viewModelScope.launch {
            _isRefreshingHome.value = true
            try {
                repository.forceSyncNow()
                    .onSuccess {
                        val msg = if (language.value == AppLanguage.ENGLISH) {
                            "Dashboard data refreshed"
                        } else {
                            "Data Beranda berhasil disegarkan"
                        }
                        _userMessage.emit(msg)
                    }
                    .onFailure {
                        val msg = if (language.value == AppLanguage.ENGLISH) {
                            "Showing latest local data (offline)"
                        } else {
                            "Menampilkan data lokal terbaru (mode offline)"
                        }
                        _userMessage.emit(msg)
                    }
            } finally {
                _isRefreshingHome.value = false
            }
        }
    }

    fun navigateTo(screen: ScreenDestination) {
        _currentScreen.value = screen
    }

    fun setSelectedDate(dateIso: String) {
        _selectedDate.value = dateIso
    }

    fun shiftSelectedDate(days: Int) {
        _selectedDate.value = FormatUtils.shiftDays(_selectedDate.value, days)
    }

    fun selectDepositForDetail(deposit: DepositWithDetails) {
        _selectedDepositIdForDetail.value = deposit.deposit.id
        _currentScreen.value = ScreenDestination.DETAIL_TRANSAKSI
    }

    fun selectDepositForSales(deposit: DepositWithDetails) {
        _selectedDepositIdForSales.value = deposit.deposit.id
        _currentScreen.value = ScreenDestination.PENJUALAN
    }

    fun clearDepositForSales() {
        _selectedDepositIdForSales.value = null
    }

    fun selectStallForDeposit(stallId: Long) {
        _selectedStallForDeposit.value = stallId
        _currentScreen.value = ScreenDestination.SETORAN
    }

    fun clearStallForDeposit() {
        _selectedStallForDeposit.value = null
    }

    fun setLanguage(lang: AppLanguage) {
        preferences.setLanguage(lang)
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferences.setThemeMode(mode)
    }

    fun toggleThemeMode() {
        preferences.toggleThemeMode()
    }

    fun updateBusinessProfile(
        name: String,
        tagline: String,
        iconKey: String,
        colorKey: String
    ) {
        val updated = BusinessProfile(
            name = name.trim().ifEmpty { BusinessProfile.DEFAULT_NAME },
            tagline = tagline.trim(),
            iconKey = iconKey,
            colorKey = colorKey
        )
        preferences.saveBusinessProfile(updated)
        viewModelScope.launch {
            repository.updateBusinessProfile(updated)
                .onSuccess { _userMessage.emit(strings.profilBerhasilDisimpan) }
                .onFailure { _userMessage.emit(it.message ?: "Gagal menyimpan profil usaha") }
        }
    }

    // === Stall (Lapak) Operations ===
    fun addStall(
        name: String,
        address: String = "",
        phone: String = "",
        notes: String = "",
        photoUri: String? = null,
        commissionPerItem: Double = 0.0,
        initialPrices: Map<Long, Double>? = null,
        customCommissions: Map<Long, Double?> = emptyMap(),
        onCreated: ((Long) -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            if (isTrial && allStalls.value.size >= AppConfig.TRIAL_MAX_STALLS) {
                _userMessage.emit(String.format(strings.msgTrialMaxLapakTemplate, AppConfig.DEVELOPER_EMAIL))
                return@launch
            }
            val safeCommission = commissionPerItem.coerceAtLeast(0.0)
            val stall = StallEntity(
                name = name.trim(),
                address = address.trim(),
                phone = phone.trim(),
                notes = notes.trim(),
                photoUri = photoUri,
                commissionPerItem = safeCommission,
                isActive = true
            )
            repository.insertStall(stall)
                .onSuccess { newId ->
                    val menusMap = allMenuItems.value.associateBy { it.id }
                    if (initialPrices != null) {
                        initialPrices.forEach { (menuId, price) ->
                            val customComm = customCommissions[menuId]
                            val menuConsumerPrice = menusMap[menuId]?.price ?: 0.0
                            val effectiveComm = customComm ?: safeCommission
                            val resolvedPrice = if (menuConsumerPrice > 0.0) {
                                (menuConsumerPrice - effectiveComm).coerceAtLeast(0.0)
                            } else {
                                price.coerceAtLeast(0.0)
                            }
                            repository.setStallPrice(
                                stallId = newId,
                                menuId = menuId,
                                price = resolvedPrice,
                                customCommission = customComm,
                                updateCustomCommission = customComm != null
                            )
                        }
                    } else {
                        activeMenuItems.value.forEach { m ->
                            val resolved = (m.price - safeCommission).coerceAtLeast(0.0)
                            repository.setStallPrice(newId, m.id, resolved)
                        }
                    }
                    _userMessage.emit(String.format(strings.msgLapakDitambahkan, stall.name))
                    onCreated?.invoke(newId)
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menambahkan lapak")
                }
        }
    }

    fun updateStall(stall: StallEntity) {
        viewModelScope.launch {
            val cleanStall = stall.copy(
                name = stall.name.trim(),
                commissionPerItem = stall.commissionPerItem.coerceAtLeast(0.0)
            )
            repository.updateStall(cleanStall)
                .onSuccess {
                    repository.syncStallPricingAcrossDeposits(
                        stall = cleanStall,
                        stallPrices = allStallPrices.value,
                        menus = allMenuItems.value,
                        currentDeposits = allDeposits.value
                    )
                    _userMessage.emit(String.format(strings.msgLapakDiperbarui, cleanStall.name))
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal memperbarui lapak") }
        }
    }

    fun updateStallCommission(stall: StallEntity, commissionPerItem: Double) {
        viewModelScope.launch {
            val safeCommission = commissionPerItem.coerceAtLeast(0.0)
            val updatedStall = stall.copy(
                name = stall.name.trim(),
                commissionPerItem = safeCommission
            )
            repository.updateStall(updatedStall)
                .onSuccess {
                    // Sync stored deposit price snapshot for products following the stall's default commission
                    val menusById = allMenuItems.value.associateBy { it.id }
                    val updatedPrices = allStallPrices.value.toMutableList()
                    allStallPrices.value
                        .filter { it.stallId == stall.id && it.customCommission == null }
                        .forEach { sp ->
                            val menu = menusById[sp.menuId]
                            if (menu != null && menu.price > 0.0) {
                                val resolved = (menu.price - safeCommission).coerceAtLeast(0.0)
                                repository.setStallPrice(stall.id, sp.menuId, resolved)
                                val idx = updatedPrices.indexOfFirst { it.stallId == stall.id && it.menuId == sp.menuId }
                                if (idx >= 0) {
                                    updatedPrices[idx] = sp.copy(price = resolved)
                                }
                            }
                        }
                    repository.syncStallPricingAcrossDeposits(
                        stall = updatedStall,
                        stallPrices = updatedPrices,
                        menus = allMenuItems.value,
                        currentDeposits = allDeposits.value
                    )
                    _userMessage.emit("Komisi lapak ${updatedStall.name} disimpan (${FormatUtils.formatRupiah(safeCommission)}/item)")
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal menyimpan komisi lapak") }
        }
    }

    fun updateStallWithProducts(
        stall: StallEntity,
        selectedMenuPrices: Map<Long, Double>,
        removedMenuIds: Set<Long>,
        customCommissions: Map<Long, Double?> = emptyMap()
    ) {
        viewModelScope.launch {
            val cleanStall = stall.copy(
                name = stall.name.trim(),
                commissionPerItem = stall.commissionPerItem.coerceAtLeast(0.0)
            )
            repository.updateStall(cleanStall)
                .onSuccess {
                    val menusMap = allMenuItems.value.associateBy { it.id }
                    val existingPricesMap = allStallPrices.value
                        .filter { it.stallId == cleanStall.id }
                        .associateBy { it.menuId }
                    val updatedPrices = allStallPrices.value
                        .filterNot { it.stallId == cleanStall.id && it.menuId in removedMenuIds }
                        .toMutableList()

                    selectedMenuPrices.forEach { (menuId, price) ->
                        val hasExplicitOverride = customCommissions.containsKey(menuId)
                        val customComm = if (hasExplicitOverride) customCommissions[menuId] else existingPricesMap[menuId]?.customCommission
                        val menuConsumerPrice = menusMap[menuId]?.price ?: 0.0
                        val effectiveComm = customComm ?: cleanStall.commissionPerItem
                        val resolvedPrice = if (menuConsumerPrice > 0.0) {
                            (menuConsumerPrice - effectiveComm).coerceAtLeast(0.0)
                        } else {
                            price.coerceAtLeast(0.0)
                        }
                        repository.setStallPrice(
                            stallId = cleanStall.id,
                            menuId = menuId,
                            price = resolvedPrice,
                            customCommission = customComm,
                            updateCustomCommission = hasExplicitOverride
                        )
                        val idx = updatedPrices.indexOfFirst { it.stallId == cleanStall.id && it.menuId == menuId }
                        val updatedEntry = (existingPricesMap[menuId] ?: StallMenuPriceEntity(
                            stallId = cleanStall.id,
                            menuId = menuId,
                            price = resolvedPrice,
                            customCommission = customComm
                        )).copy(price = resolvedPrice, customCommission = customComm)
                        if (idx >= 0) updatedPrices[idx] = updatedEntry else updatedPrices.add(updatedEntry)
                    }
                    removedMenuIds.forEach { menuId ->
                        repository.removeStallPrice(cleanStall.id, menuId)
                    }
                    repository.syncStallPricingAcrossDeposits(
                        stall = cleanStall,
                        stallPrices = updatedPrices,
                        menus = allMenuItems.value,
                        currentDeposits = allDeposits.value
                    )
                    _userMessage.emit(String.format(strings.msgLapakDiperbarui, cleanStall.name))
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal memperbarui lapak") }
        }
    }

    fun updateStallNameAndPhoto(id: Long, newName: String, newPhotoUri: String?) {
        viewModelScope.launch {
            val existing = allStalls.value.find { it.id == id } ?: return@launch
            val updated = existing.copy(name = newName.trim(), photoUri = newPhotoUri)
            repository.updateStall(updated)
                .onSuccess { _userMessage.emit(String.format(strings.msgLapakDiperbarui, updated.name)) }
                .onFailure { _userMessage.emit(it.message ?: "Gagal memperbarui lapak") }
        }
    }

    fun toggleStallActive(stall: StallEntity) {
        viewModelScope.launch {
            repository.updateStall(stall.copy(isActive = !stall.isActive))
        }
    }

    fun deleteStall(id: Long) {
        viewModelScope.launch {
            repository.deleteStall(id)
                .onSuccess { _userMessage.emit(strings.msgLapakDihapus) }
                .onFailure { _userMessage.emit(it.message ?: "Gagal menghapus lapak") }
        }
    }

    // === Stall Price & Product Assignment Management ===
    fun setStallPrice(stallId: Long, menuId: Long, price: Double, silent: Boolean = false) {
        viewModelScope.launch {
            val safePrice = price.coerceAtLeast(0.0)
            repository.setStallPrice(stallId, menuId, safePrice)
                .onSuccess {
                    val stall = allStalls.value.find { it.id == stallId }
                    if (stall != null) {
                        val updatedPrices = allStallPrices.value.toMutableList()
                        val idx = updatedPrices.indexOfFirst { it.stallId == stallId && it.menuId == menuId }
                        if (idx >= 0) {
                            updatedPrices[idx] = updatedPrices[idx].copy(price = safePrice)
                        } else {
                            updatedPrices.add(StallMenuPriceEntity(stallId = stallId, menuId = menuId, price = safePrice))
                        }
                        repository.syncStallPricingAcrossDeposits(
                            stall = stall,
                            stallPrices = updatedPrices,
                            menus = allMenuItems.value,
                            currentDeposits = allDeposits.value,
                            onlyMenuId = menuId
                        )
                    }
                    if (!silent) _userMessage.emit(strings.msgHargaDisimpan)
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal menyimpan harga") }
        }
    }

    fun setStallProductCommission(
        stallId: Long,
        menuId: Long,
        customCommission: Double?,
        resolvedDepositPrice: Double
    ) {
        viewModelScope.launch {
            val safePrice = resolvedDepositPrice.coerceAtLeast(0.0)
            val safeCustom = customCommission?.coerceAtLeast(0.0)
            repository.setStallPrice(
                stallId = stallId,
                menuId = menuId,
                price = safePrice,
                customCommission = safeCustom,
                updateCustomCommission = true
            )
                .onSuccess {
                    val stall = allStalls.value.find { it.id == stallId }
                    if (stall != null) {
                        val updatedPrices = allStallPrices.value.toMutableList()
                        val idx = updatedPrices.indexOfFirst { it.stallId == stallId && it.menuId == menuId }
                        if (idx >= 0) {
                            updatedPrices[idx] = updatedPrices[idx].copy(price = safePrice, customCommission = safeCustom)
                        } else {
                            updatedPrices.add(
                                StallMenuPriceEntity(
                                    stallId = stallId,
                                    menuId = menuId,
                                    price = safePrice,
                                    customCommission = safeCustom
                                )
                            )
                        }
                        repository.syncStallPricingAcrossDeposits(
                            stall = stall,
                            stallPrices = updatedPrices,
                            menus = allMenuItems.value,
                            currentDeposits = allDeposits.value,
                            onlyMenuId = menuId
                        )
                    }
                    val msg = if (safeCustom != null) {
                        "Komisi khusus disimpan (${FormatUtils.formatRupiah(safeCustom)}/item)"
                    } else {
                        "Menggunakan komisi default lapak"
                    }
                    _userMessage.emit(msg)
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal menyimpan komisi produk") }
        }
    }

    fun removeStallProduct(stallId: Long, menuId: Long) {
        viewModelScope.launch {
            repository.removeStallPrice(stallId, menuId)
                .onFailure { _userMessage.emit(it.message ?: "Gagal menghapus produk dari lapak") }
        }
    }

    suspend fun getPriceForStallAndMenu(stallId: Long, menuId: Long): Double? {
        return repository.getPriceForStallAndMenu(stallId, menuId)
    }

    // === Setoran Operations ===
    fun createDeposit(
        date: String,
        stallId: Long?,
        stallName: String,
        notes: String,
        items: List<DepositItemEntity>,
        isHoliday: Boolean = false,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (stallName.isBlank()) {
                _userMessage.emit(strings.lapakWajibDipilih)
                return@launch
            }
            if (!isHoliday && (items.isEmpty() || items.all { it.quantitySent <= 0 })) {
                _userMessage.emit(strings.setoranValidasiError)
                return@launch
            }
            if (!isHoliday) {
                val invalidPrice = items.find { it.quantitySent > 0 && it.priceSnapshot <= 0 }
                if (invalidPrice != null) {
                    _userMessage.emit(strings.hargaBelumDitentukan)
                    return@launch
                }
            }

            val validItems = if (isHoliday) emptyList() else items.filter { it.quantitySent > 0 }
            val deposit = DepositEntity(
                date = date,
                stallId = stallId,
                stallName = stallName.trim(),
                notes = notes.trim(),
                isHoliday = isHoliday
            )
            repository.createDeposit(deposit, validItems)
                .onSuccess {
                    if (isHoliday) {
                        _userMessage.emit(strings.statusLiburBerhasilDicatat)
                    } else {
                        _userMessage.emit(strings.setoranBerhasilDisimpan)
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menyimpan setoran")
                }
        }
    }

    fun updateDeposit(
        depositId: Long,
        date: String,
        stallName: String,
        notes: String,
        items: List<DepositItemEntity>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (stallName.isBlank()) {
                _userMessage.emit(strings.lapakWajibDipilih)
                return@launch
            }
            val validItems = items.filter { it.quantitySent > 0 }
            if (validItems.isEmpty()) {
                _userMessage.emit(strings.setoranValidasiError)
                return@launch
            }
            val invalidPrice = validItems.find { it.priceSnapshot <= 0.0 }
            if (invalidPrice != null) {
                _userMessage.emit(strings.hargaBelumDitentukan)
                return@launch
            }
            val existing = allDeposits.value.find { it.deposit.id == depositId }
                ?: repository.getDepositById(depositId)
            if (existing == null) {
                _userMessage.emit("Data setoran tidak ditemukan")
                return@launch
            }

            repository.updateDeposit(
                existingDeposit = existing,
                date = date,
                stallName = stallName,
                notes = notes,
                updatedItems = validItems
            )
                .onSuccess {
                    // Reconcile payments if total bill shrank below already-paid amount
                    val refreshed = repository.getDepositById(depositId)
                    if (refreshed != null && refreshed.totalPaid > refreshed.totalBill) {
                        repository.reconcilePaymentsToBill(refreshed.payments, refreshed.totalBill)
                    }
                    val msg = if (language.value == AppLanguage.ENGLISH) {
                        "Delivery for ${stallName.trim()} updated"
                    } else {
                        "Setoran lapak ${stallName.trim()} berhasil diperbarui"
                    }
                    _userMessage.emit(msg)
                    onSuccess()
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal memperbarui setoran")
                }
        }
    }

    fun deleteDeposit(depositId: Long) {
        viewModelScope.launch {
            repository.deleteDeposit(depositId)
                .onSuccess {
                    if (_selectedDepositIdForDetail.value == depositId) {
                        _selectedDepositIdForDetail.value = null
                        _currentScreen.value = ScreenDestination.RIWAYAT
                    }
                    if (_selectedDepositIdForSales.value == depositId) {
                        _selectedDepositIdForSales.value = null
                    }
                    _userMessage.emit(strings.setoranBerhasilDihapus)
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menghapus setoran")
                }
        }
    }

    fun cancelStallDepositsForDate(
        stallName: String,
        depositIds: List<Long>,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (depositIds.isEmpty()) return@launch
            var deletedCount = 0
            var lastError: Throwable? = null
            depositIds.distinct().forEach { depId ->
                repository.deleteDeposit(depId)
                    .onSuccess {
                        deletedCount++
                        if (_selectedDepositIdForDetail.value == depId) {
                            _selectedDepositIdForDetail.value = null
                        }
                        if (_selectedDepositIdForSales.value == depId) {
                            _selectedDepositIdForSales.value = null
                        }
                    }
                    .onFailure { err ->
                        lastError = err
                    }
            }
            if (deletedCount > 0) {
                val msg = if (language.value == AppLanguage.ENGLISH) {
                    "Delivery for $stallName cancelled"
                } else {
                    "Setoran untuk lapak $stallName berhasil dibatalkan"
                }
                _userMessage.emit(msg)
                onComplete()
            } else {
                _userMessage.emit(lastError?.message ?: "Gagal membatalkan setoran")
            }
        }
    }

    // === Sales Result Operations ===
    fun saveSalesResults(
        items: List<DepositItemEntity>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val invalidItem = items.find { it.quantitySold > it.quantitySent || it.quantitySold < 0 }
            if (invalidItem != null) {
                _userMessage.emit(strings.validasiTerjualMelebihiKirim)
                return@launch
            }

            val markedItems = items.map { it.copy(hasRecordedSale = true) }
            repository.updateSalesResult(markedItems)
                .onSuccess {
                    _selectedDepositIdForSales.value?.let { depId ->
                        _selectedDepositIdForDetail.value = depId
                    }
                    _userMessage.emit(strings.penjualanBerhasilDisimpan)
                    onSuccess()
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menyimpan hasil penjualan")
                }
        }
    }

    fun saveSalesWithPaymentStatus(
        depositId: Long,
        items: List<DepositItemEntity>,
        markAsPaid: Boolean,
        existingPaidAmount: Double,
        paymentDate: String,
        paymentMethod: String = "Tunai",
        onSuccess: (DepositWithDetails?) -> Unit
    ) {
        viewModelScope.launch {
            val invalidItem = items.find { it.quantitySold > it.quantitySent || it.quantitySold < 0 }
            if (invalidItem != null) {
                _userMessage.emit(strings.validasiTerjualMelebihiKirim)
                return@launch
            }

            val existingDeposit = allDeposits.value.find { it.deposit.id == depositId }
                ?: repository.getDepositById(depositId)
            val existingPayments = existingDeposit?.payments ?: emptyList()
            val actualExistingPaid = existingPayments.sumOf { it.amountPaid }

            val markedItems = items.map { it.copy(hasRecordedSale = true) }
            repository.updateSalesResult(markedItems)
                .onSuccess {
                    val newTotalBill = markedItems.sumOf { it.subtotalBill }
                    if (markAsPaid) {
                        if (actualExistingPaid > newTotalBill) {
                            repository.reconcilePaymentsToBill(existingPayments, newTotalBill)
                        } else {
                            val remainingToPay = (newTotalBill - actualExistingPaid).coerceAtLeast(0.0)
                            if (remainingToPay > 0.0) {
                                val payment = PaymentEntity(
                                    depositId = depositId,
                                    amountPaid = remainingToPay,
                                    paymentDate = paymentDate,
                                    paymentMethod = paymentMethod,
                                    notes = "Lunas saat rekap penjualan"
                                )
                                repository.addPayment(payment)
                            }
                        }
                    } else if (actualExistingPaid > 0.0) {
                        // User explicitly switched status back to Belum Bayar -> clear recorded payments for this deposit
                        repository.reconcilePaymentsToBill(existingPayments, 0.0)
                    }

                    val updated = repository.getDepositById(depositId)
                        ?: allDeposits.value.find { it.deposit.id == depositId }
                    _selectedDepositIdForDetail.value = depositId
                    _userMessage.emit(
                        if (markAsPaid && newTotalBill > 0.0) {
                            "Rekap penjualan & pelunasan tersimpan"
                        } else {
                            strings.penjualanBerhasilDisimpan
                        }
                    )
                    onSuccess(updated)
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menyimpan hasil penjualan")
                }
        }
    }

    // === Payment Operations ===
    fun recordPayment(
        depositId: Long,
        amount: Double,
        date: String,
        method: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (amount <= 0) return@launch
            val payment = PaymentEntity(
                depositId = depositId,
                amountPaid = amount,
                paymentDate = date,
                paymentMethod = method,
                notes = notes.trim()
            )
            repository.addPayment(payment)
                .onSuccess {
                    _userMessage.emit(strings.pembayaranBerhasilDisimpan)
                    onSuccess()
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menyimpan pembayaran")
                }
        }
    }

    fun deletePayment(paymentId: Long, depositId: Long) {
        viewModelScope.launch {
            repository.deletePayment(paymentId)
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menghapus pembayaran")
                }
        }
    }

    fun getLatestDepositForStall(stallId: Long?, stallName: String): DepositWithDetails? {
        return allDeposits.value
            .filter { dep ->
                !dep.deposit.isHoliday &&
                    dep.items.isNotEmpty() &&
                    ((stallId != null && dep.deposit.stallId == stallId) ||
                        dep.deposit.stallName.equals(stallName.trim(), ignoreCase = true))
            }
            .sortedWith(compareByDescending<DepositWithDetails> { it.deposit.date }.thenByDescending { it.deposit.createdAt })
            .firstOrNull()
    }

    fun settleStallUnpaidDeposits(
        stallId: Long?,
        stallName: String,
        amount: Double,
        date: String,
        method: String,
        notes: String = "Pelunasan tagihan lapak",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) return@launch
            val unpaidDeposits = allDeposits.value
                .filter { dep ->
                    !dep.deposit.isHoliday &&
                        dep.remainingBill > 0.0 &&
                        ((stallId != null && dep.deposit.stallId == stallId) ||
                            dep.deposit.stallName.equals(stallName.trim(), ignoreCase = true))
                }
                .sortedWith(compareBy<DepositWithDetails> { it.deposit.date }.thenBy { it.deposit.createdAt })

            if (unpaidDeposits.isEmpty()) return@launch

            var remainingToApply = amount
            var recordedCount = 0
            for (dep in unpaidDeposits) {
                if (remainingToApply <= 0.0) break
                val payAmount = minOf(remainingToApply, dep.remainingBill)
                if (payAmount > 0.0) {
                    val payment = PaymentEntity(
                        depositId = dep.deposit.id,
                        amountPaid = payAmount,
                        paymentDate = date,
                        paymentMethod = method,
                        notes = notes.trim()
                    )
                    repository.addPayment(payment).onSuccess {
                        recordedCount++
                    }
                    remainingToApply -= payAmount
                }
            }
            if (recordedCount > 0) {
                _userMessage.emit("Pembayaran $stallName (${FormatUtils.formatRupiah(amount - remainingToApply)}) tersimpan")
                onSuccess()
            } else {
                _userMessage.emit("Gagal menyimpan pelunasan tagihan")
            }
        }
    }

    // === Menu Catalog Operations ===
    fun addMenuItem(name: String, price: Double, unit: String) {
        addMenuItemFull(name, 0.0, unit, price, null, emptyMap())
    }

    fun addMenuItemFull(
        name: String,
        hpp: Double,
        unit: String,
        defaultPrice: Double,
        photoUri: String? = null,
        stallPrices: Map<Long, Double>,
        removedStallIds: Set<Long> = emptySet()
    ) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            if (isTrial && allMenuItems.value.size >= AppConfig.TRIAL_MAX_PRODUCTS) {
                _userMessage.emit(String.format(strings.msgTrialMaxProdukTemplate, AppConfig.DEVELOPER_EMAIL))
                return@launch
            }
            val item = MenuItemEntity(
                name = name.trim(),
                hpp = hpp.coerceAtLeast(0.0),
                price = defaultPrice.coerceAtLeast(0.0),
                unit = if (unit.isBlank()) "pcs" else unit.trim(),
                photoUri = photoUri,
                isActive = true
            )
            repository.insertMenuItem(item)
                .onSuccess { newMenuId ->
                    val stallsById = allStalls.value.associateBy { it.id }
                    stallPrices.forEach { (stallId, fallbackPrice) ->
                        val stallComm = stallsById[stallId]?.commissionPerItem ?: 0.0
                        val resolved = if (item.price > 0.0) {
                            (item.price - stallComm).coerceAtLeast(0.0)
                        } else {
                            fallbackPrice.coerceAtLeast(0.0)
                        }
                        repository.setStallPrice(stallId, newMenuId, resolved)
                    }
                    removedStallIds.forEach { stallId ->
                        repository.removeStallPrice(stallId, newMenuId)
                    }
                    _userMessage.emit(String.format(strings.msgMenuDitambahkan, item.name))
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menambahkan menu")
                }
        }
    }

    fun updateMenuItem(item: MenuItemEntity) {
        viewModelScope.launch {
            val oldMenuName = allMenuItems.value.find { it.id == item.id }?.name
            val cleanItem = item.copy(
                name = item.name.trim(),
                hpp = item.hpp.coerceAtLeast(0.0),
                price = item.price.coerceAtLeast(0.0),
                unit = item.unit.trim().ifEmpty { "pcs" }
            )
            repository.updateMenuItem(cleanItem)
                .onSuccess {
                    val stallsById = allStalls.value.associateBy { it.id }
                    val updatedPrices = allStallPrices.value.toMutableList()
                    allStallPrices.value
                        .filter { it.menuId == cleanItem.id }
                        .forEach { sp ->
                            val stallComm = stallsById[sp.stallId]?.commissionPerItem ?: 0.0
                            val effectiveComm = sp.customCommission ?: stallComm
                            if (cleanItem.price > 0.0) {
                                val resolved = (cleanItem.price - effectiveComm).coerceAtLeast(0.0)
                                repository.setStallPrice(
                                    stallId = sp.stallId,
                                    menuId = cleanItem.id,
                                    price = resolved,
                                    customCommission = sp.customCommission,
                                    updateCustomCommission = false
                                )
                                val idx = updatedPrices.indexOfFirst { it.stallId == sp.stallId && it.menuId == cleanItem.id }
                                if (idx >= 0) updatedPrices[idx] = sp.copy(price = resolved)
                            }
                        }
                    repository.syncMenuChangesAcrossDeposits(
                        oldMenuName = oldMenuName,
                        updatedMenu = cleanItem,
                        allStalls = allStalls.value,
                        allStallPrices = updatedPrices,
                        currentDeposits = allDeposits.value
                    )
                    _userMessage.emit(String.format(strings.msgMenuDiperbarui, cleanItem.name))
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal memperbarui menu") }
        }
    }

    fun updateMenuItemFull(
        item: MenuItemEntity,
        stallPrices: Map<Long, Double>,
        removedStallIds: Set<Long> = emptySet()
    ) {
        viewModelScope.launch {
            val oldMenuName = allMenuItems.value.find { it.id == item.id }?.name
            val cleanItem = item.copy(
                name = item.name.trim(),
                hpp = item.hpp.coerceAtLeast(0.0),
                price = item.price.coerceAtLeast(0.0),
                unit = item.unit.trim().ifEmpty { "pcs" }
            )
            repository.updateMenuItem(cleanItem)
                .onSuccess {
                    val stallsById = allStalls.value.associateBy { it.id }
                    val existingPricesByStall = allStallPrices.value
                        .filter { it.menuId == cleanItem.id }
                        .associateBy { it.stallId }
                    val updatedPrices = allStallPrices.value
                        .filterNot { it.menuId == cleanItem.id && it.stallId in removedStallIds }
                        .toMutableList()

                    stallPrices.forEach { (stallId, fallbackPrice) ->
                        val existing = existingPricesByStall[stallId]
                        val stallComm = stallsById[stallId]?.commissionPerItem ?: 0.0
                        val effectiveComm = existing?.customCommission ?: stallComm
                        val resolved = if (cleanItem.price > 0.0) {
                            (cleanItem.price - effectiveComm).coerceAtLeast(0.0)
                        } else {
                            fallbackPrice.coerceAtLeast(0.0)
                        }
                        repository.setStallPrice(
                            stallId = stallId,
                            menuId = cleanItem.id,
                            price = resolved,
                            customCommission = existing?.customCommission,
                            updateCustomCommission = false
                        )
                        val idx = updatedPrices.indexOfFirst { it.stallId == stallId && it.menuId == cleanItem.id }
                        val entry = (existing ?: StallMenuPriceEntity(
                            stallId = stallId,
                            menuId = cleanItem.id,
                            price = resolved,
                            customCommission = existing?.customCommission
                        )).copy(price = resolved)
                        if (idx >= 0) updatedPrices[idx] = entry else updatedPrices.add(entry)
                    }
                    removedStallIds.forEach { stallId ->
                        repository.removeStallPrice(stallId, cleanItem.id)
                    }
                    repository.syncMenuChangesAcrossDeposits(
                        oldMenuName = oldMenuName,
                        updatedMenu = cleanItem,
                        allStalls = allStalls.value,
                        allStallPrices = updatedPrices,
                        currentDeposits = allDeposits.value
                    )
                    _userMessage.emit(String.format(strings.msgMenuDiperbarui, cleanItem.name))
                }
                .onFailure { _userMessage.emit(it.message ?: "Gagal memperbarui menu") }
        }
    }

    fun toggleMenuItemActive(item: MenuItemEntity) {
        viewModelScope.launch {
            repository.updateMenuItem(item.copy(isActive = !item.isActive))
        }
    }

    fun deleteMenuItem(id: Long) {
        viewModelScope.launch {
            repository.deleteMenuItem(id)
                .onSuccess { _userMessage.emit(strings.msgMenuDihapus) }
                .onFailure { _userMessage.emit(it.message ?: "Gagal menghapus menu") }
        }
    }

    // === Operational & Capital Expense Operations ===
    fun addExpense(
        title: String,
        category: String,
        amount: Double,
        date: String,
        notes: String = "",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (title.isBlank() || amount <= 0) return@launch
            val validCategory = if (category == ExpenseCategory.MODAL) ExpenseCategory.MODAL else ExpenseCategory.OPERASIONAL
            val expense = ExpenseEntity(
                title = title.trim(),
                category = validCategory,
                amount = amount,
                date = date,
                notes = notes.trim()
            )
            repository.insertExpense(expense)
                .onSuccess {
                    _userMessage.emit(String.format(strings.msgPengeluaranDitambahkan, expense.title))
                    onSuccess()
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal menyimpan pengeluaran")
                }
        }
    }

    fun updateExpense(
        expense: ExpenseEntity,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (expense.title.isBlank() || expense.amount <= 0) return@launch
            val validCategory = if (expense.category == ExpenseCategory.MODAL) {
                ExpenseCategory.MODAL
            } else {
                ExpenseCategory.OPERASIONAL
            }
            val clean = expense.copy(
                title = expense.title.trim(),
                category = validCategory,
                notes = expense.notes.trim()
            )
            repository.updateExpense(clean)
                .onSuccess {
                    val msg = if (language.value == AppLanguage.ENGLISH) {
                        "Expense \"${clean.title}\" updated"
                    } else {
                        "Pengeluaran \"${clean.title}\" berhasil diperbarui"
                    }
                    _userMessage.emit(msg)
                    onSuccess()
                }
                .onFailure { err ->
                    _userMessage.emit(err.message ?: "Gagal memperbarui pengeluaran")
                }
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
                .onSuccess { _userMessage.emit(strings.msgPengeluaranDihapus) }
                .onFailure { err -> _userMessage.emit(err.message ?: "Gagal menghapus pengeluaran") }
        }
    }

    // === Routine Expense Template Management ===
    fun addExpenseTemplate(
        title: String,
        category: String,
        defaultAmount: Double,
        defaultNotes: String = ""
    ) {
        if (title.isBlank()) return
        preferences.addExpenseTemplate(title, category, defaultAmount, defaultNotes)
        viewModelScope.launch {
            val msg = if (language.value == AppLanguage.ENGLISH) {
                "Template \"${title.trim()}\" added"
            } else {
                "Template \"${title.trim()}\" berhasil ditambahkan"
            }
            _userMessage.emit(msg)
        }
    }

    fun updateExpenseTemplate(template: ExpenseTemplate) {
        if (template.title.isBlank()) return
        preferences.updateExpenseTemplate(template)
        viewModelScope.launch {
            val msg = if (language.value == AppLanguage.ENGLISH) {
                "Template \"${template.title.trim()}\" updated"
            } else {
                "Template \"${template.title.trim()}\" berhasil diperbarui"
            }
            _userMessage.emit(msg)
        }
    }

    fun deleteExpenseTemplate(id: String) {
        preferences.deleteExpenseTemplate(id)
        viewModelScope.launch {
            val msg = if (language.value == AppLanguage.ENGLISH) {
                "Template deleted"
            } else {
                "Template pengeluaran dihapus"
            }
            _userMessage.emit(msg)
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch {
            _userMessage.emit(message)
        }
    }

    // === Google Drive Backup & Restore Operations ===
    suspend fun exportBackupJson(): String {
        return repository.createBackupJson()
    }

    fun recordBackupSuccess() {
        preferences.setLastBackupTime(System.currentTimeMillis())
        viewModelScope.launch {
            _userMessage.emit(strings.msgBackupDisimpan)
        }
    }

    fun restoreBackup(jsonString: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.restoreFromBackupJson(jsonString)
            if (success) {
                _userMessage.emit(strings.msgRestoreBerhasil)
            } else {
                _userMessage.emit(strings.msgRestoreGagal)
            }
            onComplete(success)
        }
    }

    companion object {
        fun provideFactory(context: Context, userId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                val dao = AppDatabase.getDatabase(appCtx, dbScope).appDao()
                val prefs = UserPreferences.getInstance(appCtx)
                MainViewModel(
                    appContext = appCtx,
                    userId = userId,
                    repository = FirestoreAppRepository(
                        context = appCtx,
                        userId = userId,
                        appDao = dao,
                        preferences = prefs
                    ),
                    preferences = prefs
                )
            }
        }
    }
}
