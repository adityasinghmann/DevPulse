package io.github.adityasinghmann.devpulse.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.adityasinghmann.devpulse.BuildConfig
import io.github.adityasinghmann.devpulse.data.local.DevPulseDao
import io.github.adityasinghmann.devpulse.data.local.DevPulseDatabase
import io.github.adityasinghmann.devpulse.data.remote.CodeforcesApi
import io.github.adityasinghmann.devpulse.data.remote.GitHubApi
import io.github.adityasinghmann.devpulse.data.remote.LeetCodeApi
import io.github.adityasinghmann.devpulse.data.repository.DefaultDevPulseRepository
import io.github.adityasinghmann.devpulse.data.repository.DevPulseRepository
import io.github.adityasinghmann.devpulse.data.repository.WidgetRefresher
import io.github.adityasinghmann.devpulse.widget.GlanceWidgetRefresher
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun okHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                else HttpLoggingInterceptor.Level.NONE
            },
        )
        .build()

    @Provides
    @Singleton
    fun gitHubApi(client: OkHttpClient, json: Json): GitHubApi =
        retrofit("https://api.github.com/", client, json).create(GitHubApi::class.java)

    @Provides
    @Singleton
    fun leetCodeApi(client: OkHttpClient, json: Json): LeetCodeApi =
        retrofit("https://leetcode.com/", client, json).create(LeetCodeApi::class.java)

    @Provides
    @Singleton
    fun codeforcesApi(client: OkHttpClient, json: Json): CodeforcesApi =
        retrofit("https://codeforces.com/api/", client, json).create(CodeforcesApi::class.java)

    private fun retrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): DevPulseDatabase =
        Room.databaseBuilder(context, DevPulseDatabase::class.java, "devpulse.db").build()

    @Provides
    fun dao(db: DevPulseDatabase): DevPulseDao = db.dao()

    @Provides
    @Singleton
    fun clock(): Clock = Clock.systemDefaultZone()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    abstract fun repository(impl: DefaultDevPulseRepository): DevPulseRepository

    @Binds
    abstract fun widgetRefresher(impl: GlanceWidgetRefresher): WidgetRefresher
}
