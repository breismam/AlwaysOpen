package com.xiuaelectronics.alwaysopen.ui.legal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndConditionsScreen(
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Acuerdo de Uso", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Términos y Condiciones Generales",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            LegalSection(
                title = "1. Rol de la Aplicación",
                content = "AlwaysOpen es exclusivamente un portal de contacto (directorio tecnológico). Facilitamos el encuentro entre el consumidor y el proveedor en Bogotá, pero no somos parte de la relación de consumo ni del contrato de compraventa."
            )

            LegalSection(
                title = "2. Responsabilidad sobre Productos",
                content = "El tendero o vendedor es el único responsable por la calidad, idoneidad, seguridad y garantía de los productos ofrecidos. AlwaysOpen no realiza control físico de los inventarios ni garantiza la veracidad de los precios publicados."
            )

            LegalSection(
                title = "3. Gestión de Pagos",
                content = "La aplicación no es una pasarela de pagos. Los flujos de dinero se gestionan de forma privada entre usuarios. AlwaysOpen no asume responsabilidad por fraudes, robos o disputas financieras derivadas de dichos pagos directos."
            )

            LegalSection(
                title = "4. Logística de Entrega",
                content = "La entrega de pedidos es responsabilidad exclusiva del vendedor. El código de verificación es una herramienta de coordinación, pero no constituye una garantía de transporte por parte de la plataforma."
            )

            LegalSection(
                title = "5. Gratuidad y Publicidad",
                content = "El acceso a la plataforma es gratuito para el usuario final. Al ser un servicio financiado por publicidad y no por comisiones sobre ventas, AlwaysOpen se exime de cualquier obligación de resultado comercial."
            )

            LegalSection(
                title = "6. Privacidad y Datos",
                content = "El manejo de sus datos se rige por las normas de protección de la privacidad nacional. Sus datos solo se comparten con el comercio con el fin estricto de facilitar la entrega de su pedido."
            )

            Spacer(modifier = Modifier.height(32.dp))
            
            Surface(
                color = Color.Red.copy(alpha = 0.05f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "IMPORTANTE: El uso de AlwaysOpen implica la liberación de responsabilidad de la plataforma ante cualquier daño o pérdida en transacciones privadas.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp),
                    color = Color.Red,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun LegalSection(title: String, content: String) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(
            text = title, 
            style = MaterialTheme.typography.titleMedium, 
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = content, 
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp
        )
    }
}

