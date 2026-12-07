package com.example.miinventario
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import com.example.miinventario.ui.InventarioApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF176B63),
                secondary = Color(0xFF526B65),
                background = Color(0xFFF5F8F6)
            )) { InventarioApp() }
        }
    }
}
