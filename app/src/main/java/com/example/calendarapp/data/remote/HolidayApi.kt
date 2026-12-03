package com.example.calendarapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

/** Публічний API державних свят Nager.Date (https://date.nager.at), без ключів. */
interface HolidayApi {

    @GET("api/v3/PublicHolidays/{year}/{country}")
    suspend fun getPublicHolidays(
        @Path("year") year: Int,
        @Path("country") countryCode: String
    ): List<HolidayDto>
}
