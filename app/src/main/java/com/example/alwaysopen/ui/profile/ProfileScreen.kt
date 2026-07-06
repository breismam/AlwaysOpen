package com.example.alwaysopen.ui.profile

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.alwaysopen.ui.auth.SignInState
import com.example.alwaysopen.ui.auth.UserRole
import com.example.alwaysopen.ui.theme.PrimaryRed
import androidx.compose.runtime.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: SignInState,
    onSignOut: () -> Unit,
    onSyncBackup: () -> Unit,
    onEditProfile: () -> Unit,
    onUpdateProfilePicture: (Uri) -> Unit = {},
    onOrdersClick: () -> Unit = {},
    onSaveAddress: (String, String, String) -> Unit = { _, _, _ -> }
) {
    var showAddressDialog by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { onUpdateProfilePicture(it) }
    }

    if (showAddressDialog) {
        AddressDialog(
            currentAddress = state.userAddress,
            currentNeighborhood = state.userNeighborhood,
            currentCity = state.userCity,
            onDismiss = { showAddressDialog = false },
            onSave = { addr, neigh, city ->
                onSaveAddress(addr, neigh, city)
                showAddressDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mi Perfil", fontWeight = FontWeight.ExtraBold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFF8F9FA))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header con Foto e Info
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                val displayImageUrl = if (state.selectedRole == UserRole.SELLER) {
                    state.storeLogoUrl
                } else {
                    state.userData?.profilePictureUrl
                }

                // NUEVO MOTOR DE VISUALIZACIÓN BASE64 (IGUAL QUE EN PRODUCTOS)
                val bitmap = remember(displayImageUrl) {
                    try {
                        if (displayImageUrl != null && displayImageUrl.startsWith("data:image")) {
                            val base64Data = displayImageUrl.substringAfter(",")
                            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } else null
                    } catch (e: Exception) { null }
                }

                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Foto de perfil",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable { launcher.launch("image/*") },
                        contentScale = ContentScale.Crop
                    )
                } else if (!displayImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = displayImageUrl,
                        contentDescription = "Foto de perfil",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable { launcher.launch("image/*") },
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(PrimaryRed.copy(alpha = 0.1f))
                            .clickable { launcher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = (state.storeName.take(1).ifBlank { state.userData?.username?.take(1) ?: "U" }).uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = PrimaryRed,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.CameraAlt, null, tint = PrimaryRed.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
                
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(PrimaryRed)
                        .clickable { launcher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Edit, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = state.storeName.ifBlank { state.userData?.username ?: "Usuario" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = state.userData?.userId?.take(12) ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )

            if (state.isLoading) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = PrimaryRed)
            }

            Spacer(modifier = Modifier.height(32.dp))

            if (state.selectedRole == UserRole.CLIENT) {
                ProfileOptionItem(
                    title = "Mi Dirección de Envío",
                    icon = Icons.Default.LocationOn,
                    onClick = { showAddressDialog = true }
                )
                Spacer(modifier = Modifier.height(12.dp))

                ProfileOptionItem(
                    title = "Mis Pedidos",
                    icon = Icons.Default.History,
                    onClick = onOrdersClick
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            ProfileOptionItem(
                title = "Limpiar Todo (Pruebas)",
                icon = Icons.Default.DeleteForever,
                onClick = onSyncBackup,
                color = Color.Red
            )
            
            Spacer(modifier = Modifier.height(12.dp))

            if (state.selectedRole == UserRole.SELLER) {
                ProfileOptionItem(
                    title = "Configuración del Negocio",
                    icon = Icons.Default.Settings,
                    onClick = onEditProfile
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            ProfileOptionItem(
                title = "Cerrar Sesión",
                icon = Icons.AutoMirrored.Filled.Logout,
                onClick = onSignOut,
                color = PrimaryRed
            )
        }
    }
}

@Composable
fun AddressDialog(
    currentAddress: String,
    currentNeighborhood: String,
    currentCity: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var address by remember { mutableStateOf(currentAddress) }
    var neighborhood by remember { mutableStateOf(currentNeighborhood) }
    var city by remember { mutableStateOf(currentCity) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mi Dirección de Envío", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección (Ej: Calle 123 #45-67)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = neighborhood,
                    onValueChange = { neighborhood = it },
                    label = { Text("Barrio") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Ciudad / Municipio") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(address, neighborhood, city) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Guardar Dirección")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun ProfileOptionItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    color: Color = Color.DarkGray,
    isLoading: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = !isLoading) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, color = color, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PrimaryRed)
            } else {
                Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray)
            }
        }
    }
}
