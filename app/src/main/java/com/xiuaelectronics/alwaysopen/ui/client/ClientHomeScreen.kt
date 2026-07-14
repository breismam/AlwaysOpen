package com.xiuaelectronics.alwaysopen.ui.client

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.xiuaelectronics.alwaysopen.R
import com.xiuaelectronics.alwaysopen.util.AdConfig
import com.xiuaelectronics.alwaysopen.ui.components.SpotlightTour
import com.xiuaelectronics.alwaysopen.ui.components.TourStep
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import java.util.Locale

data class Store(
    val id: String,
    val name: String,
    val category: String,
    val address: String,
    val city: String = "Bogotá",
    val logoUrl: String? = null,
    val isAlwaysOpen: Boolean = true,
    val phone: String = "",
    val likes: Int = 0,
    val dislikes: Int = 0
) {
    val rating: Float
        get() = ((likes + 1).toFloat() / (likes + dislikes + 1).toFloat()) * 5f
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientHomeScreen(
    stores: List<Store>,
    state: com.xiuaelectronics.alwaysopen.ui.auth.SignInState,
    onSignOut: () -> Unit,
    onRefresh: () -> Unit,
    onStoreClick: (Store) -> Unit,
    onMessagesClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onCompleteTour: () -> Unit = {}
) {
    val activeOrdersCount = state.orders.count { it.status != "DELIVERED" && it.status != "CANCELLED" }
    var searchQuery by remember { mutableStateOf("") }
    
    // Positions for Tour
    var searchBarRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var ordersRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var favoritesRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var storeListRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

    // Asegurar que los datos estén actualizados al entrar a la pantalla
    LaunchedEffect(Unit) {
        onRefresh()
    }
    
    val filteredStores = remember(stores, searchQuery, state.allGlobalProducts) {
        if (searchQuery.isBlank()) {
            stores
        } else {
            val query = searchQuery.trim().lowercase()
            
            // 1. Buscamos IDs de tiendas que tengan productos que coincidan con la búsqueda
            val matchingProductStoreIds = state.allGlobalProducts
                .filter { it.name.lowercase().contains(query) && it.isAvailable }
                .map { it.storeId }
                .toSet()

            // 2. Filtramos la lista de tiendas
            stores.filter { store ->
                store.name.lowercase().contains(query) ||
                store.category.lowercase().contains(query) ||
                store.city.lowercase().contains(query) ||
                matchingProductStoreIds.contains(store.id)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.primary).padding(top = 16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .onGloballyPositioned {
                                searchBarRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                            },
                        placeholder = { Text("Busca tiendas, productos o ciudad...", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onPrimary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.onPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.onPrimary,
                            focusedTextColor = MaterialTheme.colorScheme.onPrimary,
                            unfocusedTextColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    if (searchQuery.isBlank()) {
                        Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                            AsyncImage(
                                model = "https://images.unsplash.com/photo-1513104890138-7c749659a591?q=80&w=2070&auto=format&fit=crop",
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)))))
                            
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart).padding(24.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    "Siempre Abierto\nPara Ti",
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 28.sp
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
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .offset(y = if (searchQuery.isBlank()) (-20).dp else 0.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    ) {
                        if (searchQuery.isBlank()) {
                            val favoriteStores = stores.filter { state.favoriteStoreIds.contains(it.id) }
                            if (favoriteStores.isNotEmpty()) {
                                Text("Mis Favoritos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    modifier = Modifier.onGloballyPositioned {
                                        favoritesRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                                    },
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp)
                                ) {
                                    items(favoriteStores) { store ->
                                        FavoriteStoreCircle(store, onClick = { onStoreClick(store) })
                                    }
                                }
                            }
                        }

                        if (searchQuery.isNotBlank()) {
                            Text(
                                text = "Resultados para \"$searchQuery\"",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().onGloballyPositioned {
                                    ordersRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                                }, 
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BrandActionButton(
                                    title = "A DOMICILIO",
                                    icon = Icons.Default.DeliveryDining,
                                    modifier = Modifier.weight(1f),
                                    onClick = {}
                                )
                                BrandActionButton(
                                    title = "MIS PEDIDOS",
                                    icon = Icons.Default.ReceiptLong,
                                    modifier = Modifier.weight(1f),
                                    onClick = onOrdersClick,
                                    badgeCount = activeOrdersCount
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        
                        if (searchQuery.isBlank()) {
                            Text("Explora Tiendas Cercanas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                if (filteredStores.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp).background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("No encontramos tiendas con esos criterios.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), textAlign = TextAlign.Center)
                                if (searchQuery.isNotBlank()) {
                                    TextButton(onClick = { searchQuery = "" }) {
                                        Text("Borrar búsqueda", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredStores) { store ->
                        ModernStoreCard(
                            store = store, 
                            onClick = { onStoreClick(store) },
                            modifier = if (filteredStores.indexOf(store) == 0) {
                                Modifier.onGloballyPositioned {
                                    storeListRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                                }
                            } else Modifier
                        )
                    }
                }
                
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }

        if (!state.hasCompletedHomeTour && searchBarRect != androidx.compose.ui.geometry.Rect.Zero) {
            SpotlightTour(
                steps = listOf(
                    TourStep(
                        title = "Buscador Maestro",
                        description = "Encuentra tiendas, productos o incluso filtra por barrio o ciudad desde aquí.",
                        rect = searchBarRect
                    ),
                    TourStep(
                        title = "Acceso Rápido",
                        description = "Consulta tus pedidos activos o coordina domicilios con un solo toque.",
                        rect = ordersRect
                    ),
                    if (state.favoriteStoreIds.isNotEmpty()) TourStep(
                        title = "Tus Favoritos",
                        description = "Accede rápidamente a los negocios en los que más confías.",
                        rect = favoritesRect
                    ) else TourStep(
                        title = "Explora Bogotá",
                        description = "Desliza para descubrir todos los comercios cerca de ti.",
                        rect = storeListRect
                    )
                ),
                onFinish = onCompleteTour
            )
        }
    }
}

@Composable
fun FavoriteStoreCircle(store: Store, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }.width(70.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = remember(store.logoUrl) {
                try {
                    val url = store.logoUrl
                    if (url != null && url.startsWith("data:image")) {
                        val data = url.substringAfter(",")
                        val bytes = Base64.decode(data, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                } catch (e: Exception) { null }
            }

            if (bitmap != null) {
                Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else if (!store.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = store.logoUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(store.name.take(1).uppercase(), fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = store.name,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PaymentMethodChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@Composable
fun BrandActionButton(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit, badgeCount: Int = 0) {
    Card(
        modifier = modifier.height(90.dp).clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.height(4.dp))
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
            
            if (badgeCount > 0) {
                Surface(
                    color = Color.Red,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(20.dp),
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = badgeCount.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModernStoreCard(store: Store, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val bitmap = remember(store.logoUrl) {
                try {
                    val url = store.logoUrl
                    if (url != null && url.startsWith("data:image")) {
                        val data = url.substringAfter(",")
                        val bytes = Base64.decode(data, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                } catch (e: Exception) { null }
            }

            if (bitmap != null) {
                Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(65.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            } else if (!store.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = store.logoUrl,
                    contentDescription = null,
                    modifier = Modifier.size(65.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(65.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = store.name.take(2).uppercase(),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(store.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f", store.rating),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = " (${store.likes + store.dislikes})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                Text("${store.category} • ${store.city}", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                if (store.address.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(store.address, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
        }
    }
}

