package com.xiuaelectronics.alwaysopen.ui.auth

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xiuaelectronics.alwaysopen.ui.legal.LegalSection

@Composable
fun TermsAcceptanceScreen(
    onAccept: () -> Unit,
    onSignOut: () -> Unit,
    isLoading: Boolean
) {
    var showFullTerms by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Encabezado amigable
        Surface(
            modifier = Modifier.size(80.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            shape = RoundedCornerShape(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Gavel,
                    null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "¡Ya casi estamos listos!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        
        Text(
            text = "Para brindarte la mejor experiencia en Bogotá, es necesario que aceptes nuestro acuerdo de uso.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        // ACORDEÓN / SECCIÓN EXPANDIBLE PARA LEER
        AnimatedVisibility(
            visible = showFullTerms,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
            modifier = Modifier.weight(if (showFullTerms) 1f else 0.001f)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(scrollState)
                ) {
                    Text("Acuerdo de Uso de AlwaysOpen", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    LegalSection(
                        title = "1. Naturaleza de la Plataforma",
                        content = "AlwaysOpen es un portal de contacto y directorio publicitario. Su función se limita a facilitar un espacio tecnológico para que vendedores de Bogotá publiquen sus productos y clientes los contacten. No somos parte del contrato de compraventa."
                    )

                    LegalSection(
                        title = "2. Exclusión de Responsabilidad Económica",
                        content = "No somos pasarela de pagos. Toda transacción (Nequi, Daviplata, Efectivo) es un acuerdo privado entre las partes. AlwaysOpen no retiene ni garantiza el dinero, por lo que no asume responsabilidad ante robos, estafas o inconformidad en el pago."
                    )

                    LegalSection(
                        title = "3. Responsabilidad del Producto y Entrega",
                        content = "El vendedor es el único responsable por la calidad, garantía, legalidad y entrega efectiva de los productos. AlwaysOpen no verifica la condición física de los artículos ni coordina la logística de transporte."
                    )

                    LegalSection(
                        title = "4. Publicidad y Gratuidad",
                        content = "Esta plataforma es gratuita para los usuarios y se financia mediante pauta publicitaria. Al no cobrar comisiones por venta, el usuario acepta que AlwaysOpen no tiene obligación de resultado sobre las ventas o compras realizadas."
                    )
                    
                    LegalSection(
                        title = "5. Habeas Data y Privacidad",
                        content = "Sus datos básicos se utilizan exclusivamente para conectar con comercios cercanos. Respetamos la privacidad del usuario conforme a los estándares nacionales de protección de datos personales."
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Al continuar, liberas a AlwaysOpen de toda responsabilidad civil o penal derivada de interacciones privadas con otros usuarios.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red
                    )
                }
            }
        }

        if (showFullTerms) Spacer(modifier = Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else {
            // BOTÓN PRINCIPAL DE ACEPTAR
            Button(
                onClick = onAccept,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("ACEPTAR TÉRMINOS Y CONTINUAR", fontWeight = FontWeight.ExtraBold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BOTÓN PARA LEER (Alterna visibilidad)
            OutlinedButton(
                onClick = { showFullTerms = !showFullTerms },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(if (showFullTerms) Icons.Default.Gavel else Icons.Default.Description, null)
                Spacer(modifier = Modifier.width(12.dp))
                Text(if (showFullTerms) "OCULTAR LECTURA" else "LEER TÉRMINOS Y CONDICIONES", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(onClick = onSignOut) {
                Text("Cerrar sesión", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

