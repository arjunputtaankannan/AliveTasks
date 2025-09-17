package com.example.alivetasks.di

// import com.example.alivetasks.BuildConfig // No longer needed if OkHttpClient is removed
// import com.example.alivetasks.data.notion.service.NotionApiService // Removed
import dagger.Module
// import dagger.Provides // No longer needed if all @Provides are removed
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
// import okhttp3.OkHttpClient // Removed
// import okhttp3.logging.HttpLoggingInterceptor // Removed
// import retrofit2.Retrofit // Removed
// import retrofit2.converter.gson.GsonConverterFactory // Removed
// import javax.inject.Singleton // No longer needed if all @Singleton @Provides are removed

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // All Notion-related providers have been removed.
    // This module can be deleted if it no longer provides any dependencies.

}
