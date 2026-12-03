package com.example.calendarapp.data.repository

import com.example.calendarapp.data.remote.HolidayApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Державні свята з публічного API Nager.Date. Кеш в оперативній пам'яті по роках;
 * без мережі свята просто не відображаються (повторна спроба — при наступному виклику).
 */
class HolidayRepository(
    private val api: HolidayApi,
    private val countryCode: String = "UA"
) {
    private val _holidays = MutableStateFlow<Map<LocalDate, String>>(emptyMap())

    /** Дата → локальна назва свята. */
    val holidays: StateFlow<Map<LocalDate, String>> = _holidays.asStateFlow()

    private val loadedYears = mutableSetOf<Int>()
    private val mutex = Mutex()

    suspend fun load(year: Int) {
        mutex.withLock {
            if (year in loadedYears) return
            try {
                val loaded = api.getPublicHolidays(year, countryCode)
                    .associate { LocalDate.parse(it.date) to it.localName }
                _holidays.update { it + loaded }
                loadedYears += year
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Офлайн або помилка сервісу — ігноруємо, спробуємо ще раз пізніше
            }
        }
    }
}
