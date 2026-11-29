package com.doom34.app.di

import android.content.Context
import com.doom34.app.BuildConfig
import com.doom34.app.data.api.AuthInterceptor
import com.doom34.app.data.api.Rule34Api
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.create
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** Shared by Retrofit (API) and Coil (images), so they share one connection pool. */
    @Provides
    @Singleton
    fun okHttpClient(@ApplicationContext context: Context, auth: AuthInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .cache(Cache(context.cacheDir.resolve("http_cache"), 50L * 1024 * 1024))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "Doom34/${BuildConfig.VERSION_NAME} (Android)")
                        .build()
                )
            }
            .addInterceptor(auth)
            .build()

    @Provides
    @Singleton
    fun rule34Api(client: OkHttpClient): Rule34Api =
        Retrofit.Builder()
            .baseUrl(Rule34Api.BASE_URL)
            .client(client)
            .build()
            .create()
}
