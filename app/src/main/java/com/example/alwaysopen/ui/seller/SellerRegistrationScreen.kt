package com.example.alwaysopen.ui.seller

import android.net.Uri
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.alwaysopen.ui.auth.SignInState
import com.example.alwaysopen.ui.theme.AlwaysOpenTheme
import com.example.alwaysopen.ui.theme.PrimaryRed
import com.example.alwaysopen.ui.theme.AccentYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerRegistrationScreen(
    onUpdateField: (String?, String?, String?, String?, String?, String?, Boolean?, String?) -> Unit,
    onFinalize: () -> Unit,
    onBack: () -> Unit,
    state: SignInState
) {
    val categories = listOf("Minimercado", "Droguería", "Licorería", "Comida Rápida", "Tienda de Barrio", "Otro")
    var expanded by remember { mutableStateOf(false) }

    val logoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        onUpdateField(null, null, null, null, null, null, null, uri?.toString())
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mi Negocio", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (state.signInError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.signInError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Logo Picker - Modern & Large
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { logoLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                // NUEVO MOTOR DE VISUALIZACIÓN BASE64 (IGUAL QUE EN PRODUCTOS)
                val bitmap = remember(state.storeLogoUrl) {
                    try {
                        val url = state.storeLogoUrl
                        if (url != null && url.startsWith("data:image")) {
                            val base64Data = url.substringAfter(",")
                            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } else null
                    } catch (e: Exception) { null }
                }

                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (!state.storeLogoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = state.storeLogoUrl,
                        contentDescription = "Logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (state.storeName.isNotBlank()) {
                    Text(
                        text = state.storeName.take(2).uppercase(),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Subir Logo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Info Section
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Información Básica", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                
                RegistrationTextField(
                    value = state.storeName,
                    onValueChange = { onUpdateField(it, null, null, null, null, null, null, null) },
                    label = "Nombre de la Tienda",
                    icon = Icons.Default.Store
                )

                OutlinedTextField(
                    value = state.storeDescription,
                    onValueChange = { onUpdateField(null, null, null, null, null, it, null, null) },
                    label = { Text("Descripción del Negocio") },
                    leadingIcon = { Icon(Icons.Default.Description, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
                )

                // Category Selector
                ExposedDropdownMenuBox(
                    expanded = expanded && !state.isStoreCreated,
                    onExpandedChange = { if (!state.isStoreCreated) expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = state.storeCategory,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !state.isStoreCreated,
                        label = { Text("Categoría del Negocio") },
                        leadingIcon = { Icon(Icons.Default.Category, null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = { if (!state.isStoreCreated) ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
                    )
                    if (!state.isStoreCreated) {
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        onUpdateField(null, cat, null, null, null, null, null, null)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                
                if (state.isStoreCreated) {
                    Text("La categoría no se puede cambiar después de crear la tienda.", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }

                RegistrationTextField(
                    value = state.storePhone,
                    onValueChange = { onUpdateField(null, null, it, null, null, null, null, null) },
                    label = "Número de WhatsApp",
                    icon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone
                )

                RegistrationTextField(
                    value = state.storeAddress,
                    onValueChange = { onUpdateField(null, null, null, it, null, null, null, null) },
                    label = "Dirección Física",
                    icon = Icons.Default.LocationOn
                )

                RegistrationTextField(
                    value = state.storeCity,
                    onValueChange = { onUpdateField(null, null, null, null, it, null, null, null) },
                    label = "Ciudad / Sector",
                    icon = Icons.Default.LocationCity
                )
            }

            // Options Section
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Configuración", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Servicio 24 Horas", fontWeight = FontWeight.Bold)
                                Text("Aparece en la sección 'Abierto ahora'", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(
                            checked = state.storeIsAlwaysOpen,
                            onCheckedChange = { onUpdateField(null, null, null, null, null, null, it, null) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onFinalize,
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                enabled = state.storeName.isNotBlank() && state.storePhone.isNotBlank() && !state.isLoading
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(if (!state.isStoreCreated) "Abrir mi Tienda" else "Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun RegistrationTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary)
    )
}

@Preview(showBackground = true)
@Composable
fun SellerRegistrationPreview() {
    AlwaysOpenTheme {
        SellerRegistrationScreen(
            onUpdateField = { _, _, _, _, _, _, _, _ -> },
            onFinalize = {},
            onBack = {},
            state = SignInState()
        )
    }
}
