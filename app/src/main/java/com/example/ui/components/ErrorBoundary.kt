package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class ErrorBoundaryState {
    var hasError by mutableStateOf(false)
    var errorMessage by mutableStateOf("")
    var errorCode by mutableStateOf("ERR-AF-UI-500")

    fun triggerError(throwable: Throwable) {
        android.util.Log.e("AiForgeErrorBoundary", "Intercepted UI error [${throwable::class.java.simpleName}]", throwable)
        hasError = true
        errorCode = "ERR-AF-UI-${(throwable::class.java.simpleName.hashCode() and 0xFF) + 100}"
        errorMessage = "An unexpected rendering issue occurred ($errorCode). Your saved projects and credits remain safe."
    }

    fun reset() {
        hasError = false
        errorMessage = ""
        errorCode = "ERR-AF-UI-500"
    }
}

val LocalErrorBoundaryState = compositionLocalOf { ErrorBoundaryState() }

@Composable
fun rememberErrorBoundaryState(): ErrorBoundaryState = remember { ErrorBoundaryState() }

@Composable
fun ErrorBoundary(
    modifier: Modifier = Modifier,
    state: ErrorBoundaryState = rememberErrorBoundaryState(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalErrorBoundaryState provides state) {
        if (state.hasError) {
            Surface(
                modifier = modifier.fillMaxSize(),
                color = CyberBackground
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = NeonRed,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "SYSTEM RECOVERY MODE",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = NeonRed,
                                letterSpacing = 1.5.sp
                            )
                            Text(
                                text = "AiForge intercepted a runtime exception during preview rendering.",
                                fontSize = 13.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = CyberBackground,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { state.reset() },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                                ) {
                                    Text("RETRY PREVIEW", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { state.reset() },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberBackground)
                                ) {
                                    Text("RESET STATE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            content()
        }
    }
}
