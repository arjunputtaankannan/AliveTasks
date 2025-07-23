package com.example.alivetasks.di

import com.example.alivetasks.BuildConfig // Ensure this import is present
import com.example.alivetasks.data.notion.service.NotionApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val NOTION_BASE_URL = "https://api.notion.com/"

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) { // This line requires BuildConfig
                HttpLoggingInterceptor.Level.BODY // Log request and response bodies in debug builds
            } else {
                HttpLoggingInterceptor.Level.NONE // Don't log in release builds
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            // Add other interceptors here if needed (e.g., for adding common headers, auth)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(NOTION_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideNotionApiService(retrofit: Retrofit): NotionApiService {
        return retrofit.create(NotionApiService::class.java)
    }
}
