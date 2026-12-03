package com.example.calendarapp.data.remote

import com.example.calendarapp.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Створення Retrofit-клієнтів (прості синглтони без DI-фреймворку). */
object NetworkModule {

    private const val HOLIDAYS_BASE_URL = "https://date.nager.at/"

    private fun baseClient(): OkHttpClient.Builder = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)

    /** Клієнт нашого сервера: додає ключ API у заголовок X-API-Key до кожного запиту. */
    val calendarApi: CalendarApi by lazy {
        val client = baseClient()
            .addInterceptor(Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("X-API-Key", BuildConfig.SERVER_API_KEY)
                    .build()
                chain.proceed(request)
            })
            .build()
        Retrofit.Builder()
            .baseUrl(BuildConfig.SERVER_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CalendarApi::class.java)
    }

    /** Клієнт стороннього API свят (без ключа; ключ нашого сервера туди НЕ передається). */
    val holidayApi: HolidayApi by lazy {
        Retrofit.Builder()
            .baseUrl(HOLIDAYS_BASE_URL)
            .client(baseClient().build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(HolidayApi::class.java)
    }
}
