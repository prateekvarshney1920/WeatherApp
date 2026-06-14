package com.example.weatherapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.weatherapp.WeatherApp
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

// ─── Color Palettes ────────────────────────────────────────────────────────────

private object WeatherColors {
    // Sunny
    val sunnyTop = Color(0xFF1A73E8)
    val sunnyBottom = Color(0xFF64B5F6)
    val sunnyAccent = Color(0xFFFFD54F)

    // Rainy
    val rainyTop = Color(0xFF37474F)
    val rainyBottom = Color(0xFF546E7A)
    val rainyAccent = Color(0xFF80CBC4)

    // Snowy
    val snowyTop = Color(0xFF5C6BC0)
    val snowyBottom = Color(0xFF9FA8DA)
    val snowyAccent = Color(0xFFE8EAF6)

    // Cloudy
    val cloudyTop = Color(0xFF455A64)
    val cloudyBottom = Color(0xFF78909C)
    val cloudyAccent = Color(0xFFB0BEC5)

    // Night
    val nightTop = Color(0xFF0D1B2A)
    val nightBottom = Color(0xFF1B2838)
    val nightAccent = Color(0xFF778DA9)

    // Glass
    val glassWhite = Color(0x33FFFFFF)
    val glassBorder = Color(0x55FFFFFF)
    val textPrimary = Color.White
    val textSecondary = Color(0xCCFFFFFF)
}

data class WeatherTheme(
    val topColor: Color,
    val bottomColor: Color,
    val accentColor: Color
)

private fun getWeatherTheme(condition: String, sunrise: Long, sunset: Long): WeatherTheme {
    val currentTime = System.currentTimeMillis() / 1000
    val isNight = currentTime < sunrise || currentTime > sunset

    if (isNight) {
        return WeatherTheme(WeatherColors.nightTop, WeatherColors.nightBottom, WeatherColors.nightAccent)
    }

    return when (condition.lowercase()) {
        "rain", "drizzle", "thunderstorm" -> WeatherTheme(WeatherColors.rainyTop, WeatherColors.rainyBottom, WeatherColors.rainyAccent)
        "snow" -> WeatherTheme(WeatherColors.snowyTop, WeatherColors.snowyBottom, WeatherColors.snowyAccent)
        "clouds", "mist", "haze", "fog", "smoke" -> WeatherTheme(WeatherColors.cloudyTop, WeatherColors.cloudyBottom, WeatherColors.cloudyAccent)
        else -> WeatherTheme(WeatherColors.sunnyTop, WeatherColors.sunnyBottom, WeatherColors.sunnyAccent)
    }
}

// ─── Main Screen ───────────────────────────────────────────────────────────────

@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic background
        val theme = when (val state = uiState) {
            is WeatherUiState.Success -> {
                val w = state.weather
                getWeatherTheme(
                    w.weather.firstOrNull()?.main ?: "Clear",
                    w.sys.sunrise,
                    w.sys.sunset
                )
            }
            else -> WeatherTheme(WeatherColors.sunnyTop, WeatherColors.sunnyBottom, WeatherColors.sunnyAccent)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(theme.topColor, theme.bottomColor)
                    )
                )
        )

        // Weather animations layer
        when (val state = uiState) {
            is WeatherUiState.Success -> {
                val condition = state.weather.weather.firstOrNull()?.main ?: "Clear"
                WeatherAnimationLayer(condition, theme)
            }
            else -> {}
        }

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Search bar
            SearchBar(
                query = searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
                onSearch = viewModel::searchCity
            )

            when (val state = uiState) {
                is WeatherUiState.Loading -> LoadingContent()
                is WeatherUiState.Success -> WeatherContent(
                    weather = state.weather,
                    isOffline = state.isOffline
                )
                is WeatherUiState.Error -> ErrorContent(
                    message = state.message,
                    onRetry = viewModel::searchCity
                )
            }
        }
    }
}

// ─── Search Bar ────────────────────────────────────────────────────────────────

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                "Search city...",
                color = WeatherColors.textSecondary,
                fontSize = 16.sp
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(24.dp)),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = WeatherColors.glassWhite,
            unfocusedContainerColor = WeatherColors.glassWhite,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearch()
            focusManager.clearFocus()
        }),
        leadingIcon = {
            Text("🔍", fontSize = 18.sp)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = {
                    onSearch()
                    focusManager.clearFocus()
                }) {
                    Text("→", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

// ─── Loading ───────────────────────────────────────────────────────────────────

@Composable
private fun LoadingContent() {
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "☀️",
                fontSize = 64.sp,
                modifier = Modifier.scale(scale)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Fetching weather...",
                color = WeatherColors.textSecondary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ─── Error ─────────────────────────────────────────────────────────────────────

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text("⚠️", fontSize = 64.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                message,
                color = WeatherColors.textSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WeatherColors.glassWhite
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Retry", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ─── Weather Content ───────────────────────────────────────────────────────────

@Composable
private fun WeatherContent(
    weather: WeatherApp,
    isOffline: Boolean
) {
    val scrollState = rememberScrollState()
    val condition = weather.weather.firstOrNull()?.main ?: "Clear"
    val description = weather.weather.firstOrNull()?.description ?: ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Offline banner
        AnimatedVisibility(visible = isOffline) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0x44FF9800)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "📡 Offline Demo Mode",
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxWidth(),
                    color = Color(0xFFFFE0B2),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // City name with location pin
        Text(
            "📍 ${weather.name}",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = WeatherColors.textPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Day & Date
        Text(
            dayName(System.currentTimeMillis()),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = WeatherColors.textSecondary
        )
        Text(
            formatDate(System.currentTimeMillis()),
            fontSize = 14.sp,
            color = WeatherColors.textSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Weather icon + temperature hero section
        val enterAnim = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = enterAnim,
            enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { -80 }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    getWeatherEmoji(condition),
                    fontSize = 80.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    "${weather.main.temp.toInt()}°",
                    fontSize = 96.sp,
                    fontWeight = FontWeight.Thin,
                    color = WeatherColors.textPrimary,
                    letterSpacing = (-4).sp
                )

                Text(
                    description.replaceFirstChar { it.uppercase() },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = WeatherColors.textSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row {
                    Text(
                        "H: ${weather.main.temp_max.toInt()}°",
                        fontSize = 15.sp,
                        color = WeatherColors.textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        "L: ${weather.main.temp_min.toInt()}°",
                        fontSize = 15.sp,
                        color = WeatherColors.textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Feels like + Visibility row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MiniChip(label = "Feels like", value = "${weather.main.feels_like.toInt()}°C")
            MiniChip(label = "Visibility", value = "${weather.visibility / 1000} km")
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Metrics grid
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Weather Details",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeatherColors.textPrimary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Row 1: Humidity, Wind Speed, Pressure
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricItem(icon = "💧", label = "Humidity", value = "${weather.main.humidity}%")
                    MetricItem(icon = "💨", label = "Wind", value = "${weather.wind.speed} m/s")
                    MetricItem(icon = "🌡️", label = "Pressure", value = "${weather.main.pressure} hPa")
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Row 2: Sunrise, Sunset, Sea Level
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricItem(icon = "🌅", label = "Sunrise", value = formatTime(weather.sys.sunrise))
                    MetricItem(icon = "🌇", label = "Sunset", value = formatTime(weather.sys.sunset))
                    MetricItem(icon = "🌊", label = "Sea Level", value = "${weather.main.sea_level} hPa")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Wind details card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🧭", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${weather.wind.deg}°",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeatherColors.textPrimary
                    )
                    Text(
                        "Direction",
                        fontSize = 12.sp,
                        color = WeatherColors.textSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("💨", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${weather.wind.speed} m/s",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeatherColors.textPrimary
                    )
                    Text(
                        "Speed",
                        fontSize = 12.sp,
                        color = WeatherColors.textSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🌬️", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${weather.wind.gust} m/s",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeatherColors.textPrimary
                    )
                    Text(
                        "Gust",
                        fontSize = 12.sp,
                        color = WeatherColors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Ground level card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("☁️", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${weather.clouds.all}%",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeatherColors.textPrimary
                    )
                    Text("Cloudiness", fontSize = 12.sp, color = WeatherColors.textSecondary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⛰️", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${weather.main.grnd_level} hPa",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeatherColors.textPrimary
                    )
                    Text("Ground Level", fontSize = 12.sp, color = WeatherColors.textSecondary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🕐", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "UTC${if (weather.timezone >= 0) "+" else ""}${weather.timezone / 3600}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeatherColors.textPrimary
                    )
                    Text("Timezone", fontSize = 12.sp, color = WeatherColors.textSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Footer
        Text(
            "Designed by Prateek Varshney",
            fontSize = 12.sp,
            color = WeatherColors.textSecondary.copy(alpha = 0.6f),
            fontWeight = FontWeight.Light
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ─── Components ────────────────────────────────────────────────────────────────

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = WeatherColors.glassWhite
        ),
        shape = RoundedCornerShape(20.dp),
        border = null
    ) {
        content()
    }
}

@Composable
private fun MetricItem(icon: String, label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(100.dp)
    ) {
        Text(icon, fontSize = 28.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = WeatherColors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            label,
            fontSize = 12.sp,
            color = WeatherColors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MiniChip(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = WeatherColors.glassWhite),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, color = WeatherColors.textSecondary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(value, fontSize = 13.sp, color = WeatherColors.textPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

// ─── Weather Animation Layer ───────────────────────────────────────────────────

@Composable
private fun WeatherAnimationLayer(condition: String, theme: WeatherTheme) {
    when (condition.lowercase()) {
        "rain", "drizzle", "thunderstorm" -> RainAnimation()
        "snow" -> SnowAnimation()
        "clouds", "mist", "haze", "fog" -> CloudAnimation()
        else -> SunAnimation(theme.accentColor)
    }
}

@Composable
private fun SunAnimation(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "sun")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30000, easing = LinearEasing)
        ),
        label = "sunRotation"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(0.4f)
    ) {
        val cx = size.width * 0.82f
        val cy = size.height * 0.12f
        val radius = 60.dp.toPx()

        // Glow
        drawCircle(
            color = accentColor.copy(alpha = glowAlpha),
            radius = radius * 2.5f,
            center = Offset(cx, cy)
        )

        // Sun body
        drawCircle(
            color = accentColor,
            radius = radius,
            center = Offset(cx, cy)
        )

        // Rays
        val rayCount = 12
        rotate(rotation, pivot = Offset(cx, cy)) {
            for (i in 0 until rayCount) {
                val angle = (360f / rayCount) * i
                val rad = Math.toRadians(angle.toDouble())
                val startR = radius * 1.3f
                val endR = radius * 1.8f
                drawLine(
                    color = accentColor.copy(alpha = 0.6f),
                    start = Offset(
                        cx + (startR * cos(rad)).toFloat(),
                        cy + (startR * sin(rad)).toFloat()
                    ),
                    end = Offset(
                        cx + (endR * cos(rad)).toFloat(),
                        cy + (endR * sin(rad)).toFloat()
                    ),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun RainAnimation() {
    data class Raindrop(val x: Float, val speed: Float, val length: Float, val delay: Int)

    val drops = remember {
        List(40) {
            Raindrop(
                x = (Math.random() * 1.0).toFloat(),
                speed = (2000 + Math.random() * 2000).toInt().toFloat(),
                length = (15 + Math.random() * 25).toFloat(),
                delay = (Math.random() * 2000).toInt()
            )
        }
    }


    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(0.3f)
    ) {
        drops.forEachIndexed { _, drop ->
            val progress = ((System.currentTimeMillis() + drop.delay * 100L) % drop.speed.toLong()) / drop.speed
            val y = progress * (size.height + drop.length * 2) - drop.length

            drawLine(
                color = Color(0xFF80DEEA),
                start = Offset(drop.x * size.width, y),
                end = Offset(drop.x * size.width - 2f, y + drop.length),
                strokeWidth = 1.5f.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Force recomposition for animation
    @Suppress("UNUSED_VARIABLE")
    val tick by rememberInfiniteTransition(label = "rainTick").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(50, easing = LinearEasing)
        ),
        label = "tick"
    )
}

@Composable
private fun SnowAnimation() {
    data class Snowflake(val x: Float, val speed: Float, val size: Float, val drift: Float, val delay: Int)

    val flakes = remember {
        List(30) {
            Snowflake(
                x = (Math.random() * 1.0).toFloat(),
                speed = (4000 + Math.random() * 4000).toInt().toFloat(),
                size = (3 + Math.random() * 6).toFloat(),
                drift = (Math.random() * 30 - 15).toFloat(),
                delay = (Math.random() * 3000).toInt()
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "snow")
    @Suppress("UNUSED_VARIABLE")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(50, easing = LinearEasing)
        ),
        label = "snowTick"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(0.4f)
    ) {
        flakes.forEach { flake ->
            val progress = ((System.currentTimeMillis() + flake.delay * 100L) % flake.speed.toLong()) / flake.speed
            val y = progress * (size.height + flake.size * 2)
            val x = flake.x * size.width + sin(progress * Math.PI * 2).toFloat() * flake.drift

            drawCircle(
                color = Color.White,
                radius = flake.size,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun CloudAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "clouds")
    val offset1 by infiniteTransition.animateFloat(
        initialValue = -200f,
        targetValue = 200f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud1"
    )
    val offset2 by infiniteTransition.animateFloat(
        initialValue = 100f,
        targetValue = -100f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud2"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(0.15f)
    ) {
        // Cloud 1
        drawCircle(Color.White, radius = 80f, center = Offset(200f + offset1, 150f))
        drawCircle(Color.White, radius = 60f, center = Offset(260f + offset1, 130f))
        drawCircle(Color.White, radius = 50f, center = Offset(150f + offset1, 140f))

        // Cloud 2
        drawCircle(Color.White, radius = 70f, center = Offset(size.width - 150f + offset2, 250f))
        drawCircle(Color.White, radius = 55f, center = Offset(size.width - 90f + offset2, 230f))
        drawCircle(Color.White, radius = 45f, center = Offset(size.width - 200f + offset2, 240f))
    }
}

// ─── Utility functions ─────────────────────────────────────────────────────────

private fun formatTime(unixTimestamp: Long): String {
    val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
    sdf.timeZone = TimeZone.getDefault()
    return sdf.format(Date(unixTimestamp * 1000))
}

private fun dayName(timestamp: Long): String {
    val sdf = SimpleDateFormat("EEEE", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

private fun getWeatherEmoji(condition: String): String {
    return when (condition.lowercase()) {
        "clear" -> "☀️"
        "clouds" -> "☁️"
        "rain" -> "🌧️"
        "drizzle" -> "🌦️"
        "thunderstorm" -> "⛈️"
        "snow" -> "🌨️"
        "mist", "haze", "fog" -> "🌫️"
        "smoke" -> "🌫️"
        "dust", "sand" -> "🏜️"
        "tornado" -> "🌪️"
        else -> "🌤️"
    }
}
