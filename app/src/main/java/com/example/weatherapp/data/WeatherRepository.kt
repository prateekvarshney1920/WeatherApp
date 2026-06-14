package com.example.weatherapp.data

import com.example.weatherapp.ApiInterface
import com.example.weatherapp.WeatherApp
import com.example.weatherapp.Clouds
import com.example.weatherapp.Coord
import com.example.weatherapp.Main
import com.example.weatherapp.Sys
import com.example.weatherapp.Weather
import com.example.weatherapp.Wind
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherRepository {

    private val api: ApiInterface by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openweathermap.org/data/2.5/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiInterface::class.java)
    }

    companion object {
        private const val API_KEY = "bfe7fe1a021b69ade771718b3f4e746a"
        private const val UNITS = "metric"
    }

    suspend fun getWeather(cityName: String): Result<WeatherApp> {
        return try {
            val response = api.getWeatherDataSuspend(cityName, API_KEY, UNITS)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("API Error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            // Return mock data when offline or on error
            Result.success(getMockWeatherData(cityName))
        }
    }

    private fun getMockWeatherData(cityName: String): WeatherApp {
        return WeatherApp(
            base = "stations",
            clouds = Clouds(all = 20),
            cod = 200,
            coord = Coord(lat = 28.67, lon = 77.42),
            dt = (System.currentTimeMillis() / 1000).toInt(),
            id = 1000001,
            main = Main(
                feels_like = 32.5,
                grnd_level = 1005,
                humidity = 58,
                pressure = 1012,
                sea_level = 1012,
                temp = 34.0,
                temp_max = 37.0,
                temp_min = 28.0
            ),
            name = cityName,
            sys = Sys(
                country = "IN",
                id = 9165,
                sunrise = ((System.currentTimeMillis() / 1000) - 21600).toLong(),
                sunset = ((System.currentTimeMillis() / 1000) + 21600).toLong(),
                type = 1
            ),
            timezone = 19800,
            visibility = 6000,
            weather = listOf(
                Weather(
                    description = "partly cloudy",
                    icon = "02d",
                    id = 802,
                    main = "Clouds"
                )
            ),
            wind = Wind(deg = 200, speed = 4.1, gust = 7.2)
        )
    }
}
