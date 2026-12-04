package com.betona.jebudo.di

import android.content.Context
import androidx.room.Room
import com.betona.jebudo.data.local.AlarmDao
import com.betona.jebudo.data.local.TideDatabase
import com.betona.jebudo.data.remote.WeatherApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TideDatabase =
        Room.databaseBuilder(context, TideDatabase::class.java, "tide_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideAlarmDao(db: TideDatabase): AlarmDao = db.alarmDao()

    @Provides
    @Singleton
    fun provideWeatherApi(moshi: Moshi): WeatherApi =
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .build()
            )
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApi::class.java)
}
