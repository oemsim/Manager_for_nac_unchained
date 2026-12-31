package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.BackupVaultManager
import com.example.data.local.PreferencesRepository
import com.example.data.remote.GitHubApi
import com.example.data.remote.GitHubFeedClient
import com.example.data.remote.PackageDownloader
import com.example.data.repository.NacRepository
import com.example.data.ssh.NacSshClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    private val database: AppDatabase = Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        "nac_unchained.db",
    ).fallbackToDestructiveMigration().build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val orig = chain.request()
            val builder = orig.newBuilder()
                .header("User-Agent", "NAC-Unchained-Manager/${BuildConfig.VERSION_NAME}")
            if (orig.url.host == "api.github.com") {
                builder.header("Accept", "application/vnd.github+json")
            }
            chain.proceed(builder.build())
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
        )
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val gitHubApi: GitHubApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApi::class.java)

    val preferencesRepository = PreferencesRepository(application)
    val backupVaultManager = BackupVaultManager(application, moshi)
    val packageDownloader = PackageDownloader(application, okHttpClient)
    val feedClient = GitHubFeedClient(okHttpClient)
    val sshClient = NacSshClient(application)

    val nacRepository = NacRepository(
        moduleDao = database.moduleDao(),
        commitDao = database.commitDao(),
        actionLogDao = database.actionLogDao(),
        prefs = preferencesRepository,
        gitHubApi = gitHubApi,
        feedClient = feedClient,
        downloader = packageDownloader,
    )
}

class NacUnchainedApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
