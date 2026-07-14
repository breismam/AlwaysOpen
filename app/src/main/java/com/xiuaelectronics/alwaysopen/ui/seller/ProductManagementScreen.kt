package com.xiuaelectronics.alwaysopen.ui.seller

import android.net.Uri
import android.content.Context
import android.util.Log
import android.content.pm.PackageManager
import android.widget.Toast
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xiuaelectronics.alwaysopen.ui.theme.AlwaysOpenTheme
import com.xiuaelectronics.alwaysopen.ui.theme.PrimaryRed
import com.xiuaelectronics.alwaysopen.ui.theme.AccentYellow
import com.xiuaelectronics.alwaysopen.util.AdManager
import com.xiuaelectronics.alwaysopen.util.AdConfig
import com.xiuaelectronics.alwaysopen.util.findActivity
import com.xiuaelectronics.alwaysopen.ui.components.SpotlightTour
import com.xiuaelectronics.alwaysopen.ui.components.TourStep
import android.app.Activity

data class Product(
    val id: String,
    val name: String,
    val price: Double,
    val isAvailable: Boolean,
    val imageUrl: String? = null,
    val stock: Int = 0,
    val category: String = "Otros",
    val storeId: String? = null,
    val storeName: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductManagementScreen(
    state: com.xiuaelectronics.alwaysopen.ui.auth.SignInState,
    onSignOut: () -> Unit,
    onAddProduct: (String, Double, Int, String, Uri?) -> Unit,
    onUpdateProduct: (String, String, Double, Int, String, Uri?) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onEditProfile: () -> Unit,
    onAvailabilityChange: (String, Boolean) -> Unit,
    onMessagesClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onSyncClick: () -> Unit,
    onCompleteTour: () -> Unit = {}
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<Product?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    // Positions for Tour
    var statsRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var fabRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var headerRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

    LaunchedEffect(state.isUploading) {
        if (!state.isUploading && isSaving) {
            showAddDialog = false
            productToEdit = null
            isSaving = false
            context.findActivity()?.let { AdManager.showInterstitial(it) {} }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                PillFAB(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.onGloballyPositioned {
                        fabRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // PORTADA DE LA TIENDA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(MaterialTheme.colorScheme.primary)
                        .onGloballyPositioned {
                            headerRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                        }
                ) {
                    // Renderizado de Imagen de Portada (Base64 o URL)
                    val storeBitmap = remember(state.storeLogoUrl) {
                        try {
                            val url = state.storeLogoUrl
                            if (url != null && url.startsWith("data:image")) {
                                val base64Data = url.substringAfter(",")
                                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            } else null
                        } catch (e: Exception) { null }
                    }

                    if (storeBitmap != null) {
                        Image(
                            bitmap = storeBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (!state.storeLogoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = state.storeLogoUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    
                    // Overlay gradiente para legibilidad del texto
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                                    startY = 100f
                                )
                            )
                    )

                    // Texto e Información sobre la imagen
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Text(
                            state.storeName.ifBlank { "Mi Negocio" },
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            state.storeCategory,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        
                        if (!AdConfig.IS_PRO_VERSION) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = Color.Gray.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "VERSIÓN FREE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    
                    // Botón de Cerrar Sesión en la esquina superior
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.3f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color.White)
                    }
                }

                // Stats Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .onGloballyPositioned {
                            statsRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                        },
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Productos",
                        value = state.products.size.toString(),
                        icon = Icons.Default.Inventory,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Pedidos",
                        value = state.orders.count { it.status != "DELIVERED" && it.status != "CANCELLED" }.toString(),
                        icon = Icons.Default.Receipt,
                        color = if (state.orders.any { it.status == "PENDING" }) Color.Red else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f).clickable { onOrdersClick() }
                    )
                }

                if (state.isLoading && state.products.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (state.products.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Inventory2, null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Empieza a vender", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Agrega tu primer producto", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.products) { product ->
                            ModernProductItem(
                                product = product,
                                onEdit = { productToEdit = product },
                                onAvailabilityChange = { onAvailabilityChange(product.id, it) }
                            )
                        }
                    }
                }
            }

            if (showAddDialog) {
                ProductDialog(
                    isLoading = state.isLoading,
                    isUploading = state.isUploading,
                    errorMessage = state.signInError,
                    onDismiss = { if (!state.isLoading && !state.isUploading) showAddDialog = false },
                    onConfirm = { name, price, stock, category, uri ->
                        isSaving = true
                        onAddProduct(name, price, stock, category, uri)
                    }
                )
            }

            if (productToEdit != null) {
                ProductDialog(
                    product = productToEdit,
                    isLoading = state.isLoading,
                    isUploading = state.isUploading,
                    errorMessage = state.signInError,
                    onDismiss = { if (!state.isLoading && !state.isUploading) productToEdit = null },
                    onConfirm = { name, price, stock, category, uri ->
                        isSaving = true
                        onUpdateProduct(productToEdit!!.id, name, price, stock, category, uri)
                    },
                    onDelete = {
                        onDeleteProduct(productToEdit!!.id)
                        productToEdit = null
                    }
                )
            }
        }

        if (!state.hasCompletedHomeTour && headerRect != androidx.compose.ui.geometry.Rect.Zero) {
            SpotlightTour(
                steps = listOf(
                    TourStep(
                        title = "Tu Identidad",
                        description = "Este es tu banner de portada. Asegúrate de tener un logo profesional para atraer más clientes.",
                        rect = headerRect
                    ),
                    TourStep(
                        title = "Control de Ventas",
                        description = "Mira cuántos productos tienes activos y gestiona tus pedidos entrantes aquí.",
                        rect = statsRect
                    ),
                    TourStep(
                        title = "Crea tu Catálogo",
                        description = "Usa este botón para subir tus productos. ¡Recuerda el límite de 35 artículos!",
                        rect = fabRect,
                        shape = TourStep.TourShape.Circle
                    )
                ),
                onFinish = onCompleteTour
            )
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun PillFAB(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.9f else 1f)

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.scale(scale).padding(8.dp),
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = Color.White,
        shape = CircleShape,
        interactionSource = interactionSource
    ) {
        Row(modifier = Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Add, "Agregar")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Vender más", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ModernProductItem(
    product: Product,
    onEdit: () -> Unit,
    onAvailabilityChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.98f else 1f, label = "scale")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(interactionSource = interactionSource, indication = null) { onEdit() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(85.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                // MÉTODO DE RENDERIZADO BASADO EN MYAPPLICATION1112 (SOPORTE BASE64)
                val bitmap = remember(product.imageUrl) {
                    try {
                        val url = product.imageUrl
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
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(product.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(android.R.drawable.ic_menu_gallery),
                        error = painterResource(android.R.drawable.ic_menu_report_image)
                    )
                }
                
                if (!product.isAvailable || product.stock == 0) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "AGOTADO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        if (product.stock < 5) "¡Quedan pocos!" else "En inventario",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.stock < 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "$${String.format(Locale.getDefault(), "%.2f", product.price)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ) {
                        Text(
                            "x${product.stock}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Switch(
                checked = product.isAvailable && product.stock > 0,
                onCheckedChange = { onAvailabilityChange(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.secondary,
                    uncheckedThumbColor = Color.LightGray,
                    uncheckedTrackColor = Color.Transparent
                ),
                modifier = Modifier.scale(0.8f)
            )
        }
    }
}


@Composable
fun ProductDialog(
    product: Product? = null,
    isLoading: Boolean = false,
    isUploading: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Int, String, Uri?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var price by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var stock by remember { mutableStateOf(product?.stock?.toString() ?: "") }
    var category by remember { mutableStateOf(product?.category ?: "Combos") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    
    val currentImageUrl = product?.imageUrl?.takeIf { it.isNotBlank() }
    val context = LocalContext.current
    val categories = listOf("Combos", "Piezas", "Sandwiches", "Bebidas", "Postres", "Complementos", "Otros")

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            selectedImageUri = tempCameraUri
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = try {
                val directory = File(context.cacheDir, "camera_images")
                if (!directory.exists()) directory.mkdirs()
                val file = File(directory, "camera_image_${System.currentTimeMillis()}.jpg")
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } catch (e: Exception) { null }

            if (uri != null) {
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            }
        } else {
            Toast.makeText(context, "Permiso de cámara necesario", Toast.LENGTH_SHORT).show()
        }
    }

    fun openCamera() {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val uri = try {
                val directory = File(context.cacheDir, "camera_images")
                if (!directory.exists()) directory.mkdirs()
                val file = File(directory, "camera_image_${System.currentTimeMillis()}.jpg")
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } catch (e: Exception) { null }

            if (uri != null) {
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            }
        } else {
            permissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (product == null) "Nuevo Producto" else "Editar Producto", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(enabled = !isUploading) { },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedImageUri != null) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.3f)),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                enabled = !isUploading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Text("Galería", color = Color.Black, fontSize = 10.sp)
                            }
                            Button(
                                onClick = { openCamera() },
                                enabled = !isUploading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Text("Cámara", color = Color.Black, fontSize = 10.sp)
                            }
                        }
                    } else if (currentImageUrl != null) {
                        // RENDERIZADO MANUAL PARA DIÁLOGO
                        val bitmap = remember(currentImageUrl) {
                            try {
                                if (currentImageUrl.startsWith("data:image")) {
                                    val base64Data = currentImageUrl.substringAfter(",")
                                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                } else null
                            } catch (e: Exception) { null }
                        }

                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            AsyncImage(
                                model = currentImageUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.3f)),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                enabled = !isUploading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Text("Galería", color = Color.Black, fontSize = 10.sp)
                            }
                            Button(
                                onClick = { openCamera() },
                                enabled = !isUploading,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Text("Cámara", color = Color.Black, fontSize = 10.sp)
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.AddAPhoto,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { galleryLauncher.launch("image/*") },
                                    enabled = !isUploading
                                ) {
                                    Text("Galería", fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = { openCamera() },
                                    enabled = !isUploading
                                ) {
                                    Text("Cámara", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                
                Column {
                    Text("Categoría", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Precio") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, price.toDoubleOrNull() ?: 0.0, stock.toIntOrNull() ?: 0, category, selectedImageUri) },
                enabled = name.isNotBlank() && price.isNotBlank() && !isLoading && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading || isUploading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(if (product == null) "Agregar" else "Guardar")
                }
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, enabled = !isLoading && !isUploading) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss, enabled = !isLoading && !isOccupiedSaving(isLoading, isUploading)) { Text("Cancelar") }
            }
        }
    )
}

private fun isOccupiedSaving(l: Boolean, u: Boolean) = l || u

@Preview(showBackground = true)
@Composable
fun ProductManagementPreview() {
    AlwaysOpenTheme {
        ProductManagementScreen(
            state = com.xiuaelectronics.alwaysopen.ui.auth.SignInState(),
            onSignOut = {},
            onAddProduct = { _, _, _, _, _ -> },
            onUpdateProduct = { _, _, _, _, _, _ -> },
            onDeleteProduct = { _ -> },
            onEditProfile = {},
            onAvailabilityChange = { _, _ -> },
            onMessagesClick = {},
            onOrdersClick = {},
            onSyncClick = {}
        )
    }
}

