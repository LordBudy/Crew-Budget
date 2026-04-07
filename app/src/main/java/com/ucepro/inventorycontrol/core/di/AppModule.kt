package com.ucepro.inventorycontrol.core.di


import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.work.WorkerParameters
import com.ucepro.inventorycontrol.core.backup.BackupManager
import com.ucepro.inventorycontrol.core.backup.YandexDiskClient
import com.ucepro.inventorycontrol.core.backup.cloud.CloudBackupScheduler
import com.ucepro.inventorycontrol.core.backup.cloud.CloudBackupWorker
import com.ucepro.inventorycontrol.core.backup.cloud.CloudRestoreManager
import com.ucepro.inventorycontrol.core.backup.cloud.CloudUpdateChecker
import com.ucepro.inventorycontrol.core.backup.cloud.CloudUpdateNotifier
import com.ucepro.inventorycontrol.core.data.db.AppDatabase
import com.ucepro.inventorycontrol.core.data.db.migrations.MIGRATION_1_2
import com.ucepro.inventorycontrol.core.data.db.migrations.MIGRATION_2_3
import com.ucepro.inventorycontrol.core.data.db.migrations.MIGRATION_3_4
import com.ucepro.inventorycontrol.core.data.db.migrations.MIGRATION_4_5
import com.ucepro.inventorycontrol.core.data.db.migrations.MIGRATION_5_6
import com.ucepro.inventorycontrol.core.data.preferences.AnalyticsPrefs
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import com.ucepro.inventorycontrol.core.data.preferences.SettingsPrefs
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.domain.manager.AccessManager
import com.ucepro.inventorycontrol.core.domain.usecases.*
import com.ucepro.inventorycontrol.core.pdf.FinanceOnlyPdf
import com.ucepro.inventorycontrol.core.pdf.FullReportPdf
import com.ucepro.inventorycontrol.core.presentation.screens.settings.SettingsViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.title.TitleViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.analytics.AnalyticsViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.detail.DetailViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.main.MainViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.report.ReportViewModel
import com.ucepro.inventorycontrol.core.presentation.screens.salary.SalaryViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.worker

val appModule = module {

    // DB
    single {
        Room.databaseBuilder(get(), AppDatabase::class.java, "inventory.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .build()
    }
    single { get<AppDatabase>().productDao() }
    single { get<AppDatabase>().salesDao() }
    single { get<AppDatabase>().financeDao() }
    single { get<AppDatabase>().purchaseDao() }

    // DataStore
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.create(
            produceFile = { get<Context>().preferencesDataStoreFile("app_prefs") }
        )
    }

    single { AnalyticsPrefs(get()) }
    single { CloudBackupPrefs(get()) }

    // Repo
    single {
        InventoryRepository(
            productDao = get(),
            salesDao = get(),
            financeDao = get(),
            purchaseDao = get(),
            cloudPrefs = get(),
            salaryDao   = get()
        )
    }

    // Pdf
    single { FullReportPdf() }
    single { FinanceOnlyPdf() }

    // Backup
    single { BackupManager(get(), get()) }
    single { YandexDiskClient() }
    single { CloudBackupScheduler(get()) }
    single { CloudRestoreManager(androidContext(), get(), get(), get()) }

    //  Worker
    worker { (params: WorkerParameters) ->
        CloudBackupWorker(
            context = androidContext(),
            params = params,
            backupManager = get(),
            diskClient = get(),
            cloudPrefs = get()
        )
    }

    single { CloudUpdateChecker(get(), get()) }
    single { CloudUpdateNotifier(get()) }


    // Usecases
    single { ComputeReportStateUseCase(get()) }
    single { GenerateStockPdfUseCase(get(), get()) }
    single { GenerateArchivePdfUseCase(get(), get()) }
    single { GenerateSalesPdfUseCase(get(), get()) }
    single { GetMonthlyAnalyticsUseCase(get()) }
    single { GetYearAnalyticsUseCase(get()) }
    single { GetDailyAnalyticsUseCase(get()) }
    single { GetHistoricalMetricsUseCase(get()) }

    single { SettingsPrefs(androidContext()) }
    single { AccessManager(get()) }

    single { get<AppDatabase>().salaryDao() }

    // ViewModels

    viewModel { MainViewModel(get()) }
    viewModel { TitleViewModel(get(), get(),get()) }
    viewModel { (id: Long) -> DetailViewModel(get(), id) }
    viewModel { (year: Int?, month: Int?) ->
        AnalyticsViewModel(
            year = year,
            month = month,
            getMonthlyAnalytics = get(),
            getYearAnalytics = get(),
            getDailyAnalytics = get(),
            getHistoricalMetrics = get(),
            salesDao = get(),
            prefs = get()
        )
    }
    viewModel {
        ReportViewModel(
            repo = get(),
            computeReportState = get(),
            genStockPdf = get(),
            genArchivePdf = get(),
            genSalesPdf = get()
        )
    }

    viewModel {
        SettingsViewModel(
            analyticsPrefs = get(),
            cloudPrefs = get(),
            scheduler = get(),
            restoreManager = get(),
            accessManager = get()
        )
    }
    viewModel {
        SalaryViewModel(
            get(),
            accessManager = get()
        )
    }

}
