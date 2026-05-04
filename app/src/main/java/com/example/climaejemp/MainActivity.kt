package com.example.climaejemp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.climaejemp.ui.theme.ClimaejempTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class Ubicacion(
    val nombre: String,
    val lat: Double,
    val lon: Double
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClimaejempTheme {
                PantallaClima()
            }
        }
    }
}

@Composable
fun PantallaClima() {
    var ciudad      by remember { mutableStateOf("") }
    var temperatura by remember { mutableStateOf("--") }
    var humedad     by remember { mutableStateOf("--") }
    var viento      by remember { mutableStateOf("--") }
    var descripcion by remember { mutableStateOf("") }
    var ciudadNombre by remember { mutableStateOf("") }
    var cargando    by remember { mutableStateOf(false) }
    var error       by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    fun buscar() {
        if (ciudad.isBlank()) return
        focusManager.clearFocus()
        scope.launch {
            cargando = true
            error = ""
            ciudadNombre = ""
            try {
                val ubicacion = buscarCiudad(ciudad.trim())
                    ?: throw Exception("No encontré \"${ciudad.trim()}\"\nIntenta con otro nombre")
                val clima = obtenerClima(ubicacion.lat, ubicacion.lon)
                ciudadNombre = ubicacion.nombre
                temperatura  = clima["temp"] ?: "--"
                humedad      = clima["humedad"] ?: "--"
                viento       = clima["viento"] ?: "--"
                descripcion  = clima["desc"] ?: "--"
            } catch (e: Exception) {
                error = e.message ?: "Error de conexión"
            }
            cargando = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF42A5F5))
                )
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(64.dp))

            Text("🌤️", fontSize = 64.sp)
            Text(
                "Clima México",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Busca cualquier ciudad",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp
            )

            Spacer(Modifier.height(36.dp))

            OutlinedTextField(
                value = ciudad,
                onValueChange = { ciudad = it },
                label = { Text("Ciudad o municipio", color = Color.White.copy(alpha = 0.8f)) },
                placeholder = { Text("ej: villahermosa", color = Color.White.copy(alpha = 0.4f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { buscar() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                    cursorColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = { buscar() },
                enabled = !cargando && ciudad.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.25f),
                    disabledContainerColor = Color.White.copy(alpha = 0.1f)
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    if (cargando) "⏳ Buscando..." else "🔍  Buscar clima",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(28.dp))

            // Error
            if (error.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFB71C1C).copy(alpha = 0.75f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "⚠️ $error",
                        color = Color.White,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center,
                        fontSize = 15.sp
                    )
                }
            }

            // Resultado
            if (ciudadNombre.isNotBlank()) {
                Text(
                    ciudadNombre,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "$temperatura°C",
                    color = Color.White,
                    fontSize = 86.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    descripcion,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Tarjeta("💧", "Humedad", "$humedad%")
                    Tarjeta("💨", "Viento", "$viento m/s")
                }
            }
        }
    }
}

@Composable
fun Tarjeta(emoji: String, etiqueta: String, valor: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.15f)),
        modifier = Modifier.width(140.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.height(4.dp))
            Text(valor, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(etiqueta, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
    }
}

// Usa OpenStreetMap Nominatim — mucho mejor para ciudades mexicanas
suspend fun buscarCiudad(nombre: String): Ubicacion? = withContext(Dispatchers.IO) {
    val query = java.net.URLEncoder.encode("$nombre, Mexico", "UTF-8")
    val url = "https://nominatim.openstreetmap.org/search" +
            "?q=$query&format=json&limit=5&countrycodes=mx&accept-language=es"

    val client  = OkHttpClient()
    val request = Request.Builder()
        .url(url)
        .header("User-Agent", "ClimaApp Android/1.0")
        .build()

    val response = client.newCall(request).execute()
    if (!response.isSuccessful) throw Exception("Error de red ${response.code}")

    val body = response.body?.string() ?: return@withContext null
    val arr  = JSONArray(body)

    if (arr.length() == 0) return@withContext null

    val lugar = arr.getJSONObject(0)
    val nombreLugar = lugar.getString("display_name")
        .split(",")
        .take(2)
        .joinToString(",")
        .trim()

    Ubicacion(
        nombre = nombreLugar,
        lat    = lugar.getString("lat").toDouble(),
        lon    = lugar.getString("lon").toDouble()
    )
}

suspend fun obtenerClima(lat: Double, lon: Double): Map<String, String> = withContext(Dispatchers.IO) {
    val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code" +
            "&wind_speed_unit=ms&timezone=America%2FMexico_City"

    val client   = OkHttpClient()
    val request  = Request.Builder().url(url).build()
    val response = client.newCall(request).execute()
    val json     = JSONObject(response.body!!.string())
    val current  = json.getJSONObject("current")

    val desc = when (current.getInt("weather_code")) {
        0       -> "Despejado ☀️"
        1, 2, 3 -> "Parcialmente nublado ⛅"
        45, 48  -> "Neblina 🌫️"
        51, 53  -> "Llovizna 🌦️"
        61, 63  -> "Lluvia 🌧️"
        65      -> "Lluvia intensa 🌧️"
        80, 81  -> "Chubascos 🌦️"
        95      -> "Tormenta ⛈️"
        else    -> "Variable 🌡️"
    }

    mapOf(
        "temp"    to current.getDouble("temperature_2m").toInt().toString(),
        "humedad" to current.getInt("relative_humidity_2m").toString(),
        "viento"  to current.getDouble("wind_speed_10m").toString(),
        "desc"    to desc
    )
}