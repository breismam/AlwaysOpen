package com.xiuaelectronics.alwaysopen.ui.profile

import android.content.Intent
import android.net.Uri
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.xiuaelectronics.alwaysopen.R
import com.xiuaelectronics.alwaysopen.ui.auth.SignInState
import com.xiuaelectronics.alwaysopen.ui.auth.UserRole
import com.xiuaelectronics.alwaysopen.ui.components.SpotlightTour
import com.xiuaelectronics.alwaysopen.ui.components.TourStep
import com.xiuaelectronics.alwaysopen.ui.theme.PrimaryRed
import com.xiuaelectronics.alwaysopen.util.AdConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: SignInState,
    onSignOut: () -> Unit,
    onSyncBackup: () -> Unit,
    onEditProfile: () -> Unit,
    onUpdateProfilePicture: (Uri) -> Unit = {},
    onOrdersClick: () -> Unit = {},
    onSaveAddress: (String, String, String) -> Unit = { _, _, _ -> },
    onCompleteTour: () -> Unit = {}
) {
    var showAddressDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    var syncRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var addressRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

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

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Mi Perfil", fontWeight = FontWeight.ExtraBold) },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header con Foto e Info
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.selectedRole == UserRole.CLIENT) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (state.userData?.username?.take(1) ?: "U").uppercase(),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Black
                            )
                        }
                    } else {
                        val displayImageUrl = state.storeLogoUrl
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
                                contentDescription = "Logo",
                                modifier = Modifier.fillMaxSize().clip(CircleShape).clickable { launcher.launch("image/*") },
                                contentScale = ContentScale.Crop
                            )
                        } else if (!displayImageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = displayImageUrl,
                                contentDescription = "Logo",
                                modifier = Modifier.fillMaxSize().clip(CircleShape).clickable { launcher.launch("image/*") },
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize().clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)).clickable { launcher.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = (state.storeName.take(1).ifBlank { "T" }).uppercase(),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(Icons.Default.CameraAlt, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Box(
                            modifier = Modifier.size(36.dp).align(Alignment.BottomEnd).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable { launcher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp)) }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = state.storeName.ifBlank { state.userData?.username ?: "Usuario" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                // BADGE VERSIÓN FREE
                if (!AdConfig.IS_PRO_VERSION) {
                    Surface(
                        color = Color.Gray.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        Text(
                            "VERSIÓN FREE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = if (state.selectedRole == UserRole.SELLER) "Administrador de Tienda" else "Cliente AlwaysOpen",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                if (state.isLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(32.dp))

                if (state.selectedRole == UserRole.CLIENT) {
                    ProfileOptionItem(
                        title = "Mi Dirección de Envío",
                        icon = Icons.Default.LocationOn,
                        onClick = { showAddressDialog = true },
                        modifier = Modifier.onGloballyPositioned {
                            addressRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                        }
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
                    title = "Sincronizar Datos",
                    icon = Icons.Default.Sync,
                    onClick = onSyncBackup,
                    isLoading = state.isLoading,
                    modifier = Modifier.onGloballyPositioned {
                        syncRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                    }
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
                    title = "Acerca de AlwaysOpen",
                    icon = Icons.Default.Info,
                    onClick = { showAboutDialog = true }
                )
                
                Spacer(modifier = Modifier.height(12.dp))

                ProfileOptionItem(
                    title = "Cerrar Sesión",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    onClick = onSignOut,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        if (!state.hasCompletedProfileTour && syncRect != androidx.compose.ui.geometry.Rect.Zero) {
            SpotlightTour(
                steps = listOf(
                    TourStep(
                        title = "Respaldo en la Nube",
                        description = "Usa este botón para sincronizar tus pedidos y mensajes locales con la base de datos de AlwaysOpen.",
                        rect = syncRect
                    ),
                    if (state.selectedRole == UserRole.CLIENT) TourStep(
                        title = "Tu Ubicación",
                        description = "Configura tu dirección para que los tenderos sepan a dónde llevar tus pedidos.",
                        rect = addressRect
                    ) else TourStep(
                        title = "Gestión de Perfil",
                        description = "Desde aquí puedes cambiar tu logo, nombre de tienda o cerrar sesión.",
                        rect = syncRect // Backup context
                    )
                ),
                onFinish = onCompleteTour
            )
        }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val surveyUrl = "https://docs.google.com/forms/d/e/1FAIpQLScMeH1HnEHxz12w1zHwpjyJchprrMy9wDI0Uq4QWaQ5gAtJDQ/viewform?usp=publish-editor"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Acerca de AlwaysOpen",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.alwaysopenlogo),
                        contentDescription = "Logo",
                        modifier = Modifier.padding(12.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("Versión 1.0.0", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                
                Spacer(modifier = Modifier.height(24.dp))
                Text("Desarrollado por:", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Xiua Electronics S.A.S",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text("por Breismam Alfonso Rueda Diaz", style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(surveyUrl))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF74A9C1))
                ) {
                    Icon(Icons.Default.Chat, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cuéntanos tu experiencia", fontSize = 14.sp)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "www.xiuaelectronics.com",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.xiuaelectronics.com"))
                        context.startActivity(intent)
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", fontWeight = FontWeight.Bold)
            }
        }
    )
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
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    isLoading: Boolean = false
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(enabled = !isLoading) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, color = color, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
            } else {
                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            }
        }
    }
}

