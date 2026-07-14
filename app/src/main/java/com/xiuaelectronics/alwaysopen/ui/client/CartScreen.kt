package com.xiuaelectronics.alwaysopen.ui.client

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import coil.compose.AsyncImage
import com.xiuaelectronics.alwaysopen.ui.auth.SignInState
import com.xiuaelectronics.alwaysopen.ui.components.SpotlightTour
import com.xiuaelectronics.alwaysopen.ui.components.TourStep
import com.xiuaelectronics.alwaysopen.ui.theme.PrimaryRed
import com.xiuaelectronics.alwaysopen.ui.theme.AccentYellow
import com.xiuaelectronics.alwaysopen.util.AdManager
import com.xiuaelectronics.alwaysopen.util.findActivity
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    state: SignInState,
    onBack: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onOrderClick: (String) -> Unit,
    onCompleteTour: () -> Unit = {}
) {
    val cartItems = state.cart.values.toList()
    val context = LocalContext.current
    
    val total = cartItems.sumOf { it.product.price * it.quantity }
    var orderSuccess by remember { mutableStateOf(false) }
    var selectedPayment by remember { mutableStateOf("Contraentrega Efectivo") }

    var paymentRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var confirmBtnRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

    val paymentOptions = listOf(
        Triple("Contraentrega Efectivo", "Paga al recibir", Icons.Default.Payments),
        Triple("Contraentrega Datáfono", "Tarjeta al recibir", Icons.Default.Storefront),
        Triple("Contraentrega Transferencia", "Nequi/Daviplata", Icons.Default.Payments)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Resumen de Pedido", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (cartItems.isNotEmpty() && !orderSuccess) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 16.dp,
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(24.dp).navigationBarsPadding()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Total a pagar", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                Text("$${total}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            
                            Button(
                                onClick = { 
                                    onOrderClick(selectedPayment)
                                    orderSuccess = true
                                    context.findActivity()?.let { AdManager.showInterstitial(it) {} }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .onGloballyPositioned {
                                        confirmBtnRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                                    },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("Confirmar Pedido", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSecondary)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            if (orderSuccess) {
                SuccessOverlay(onBack = onBack)
            } else if (cartItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.ShoppingBag,
                            null,
                            modifier = Modifier.size(100.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "No hay ningún producto en el carrito de compras",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "¡Anímate a explorar nuestras tiendas y encontrar lo que necesitas hoy!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(32.dp))
                        Button(
                            onClick = onBack,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Explorar Tiendas", modifier = Modifier.padding(horizontal = 8.dp))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text("Tus productos", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    }

                    items(cartItems) { item ->
                        val product = item.product
                        val qty = item.quantity
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = null,
                                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                if (product.storeName != null) {
                                    Text("De: ${product.storeName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("${qty} x $${product.price}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                            }
                            Text("$${product.price * qty}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                            IconButton(onClick = { onRemoveItem(product.id) }) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f))
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Método de pago (Contraentrega)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Column(modifier = Modifier.onGloballyPositioned {
                            paymentRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                        }) {
                            paymentOptions.forEach { (id, subtitle, icon) ->
                                PaymentOption(
                                    title = id,
                                    subtitle = subtitle,
                                    icon = icon,
                                    selected = selectedPayment == id,
                                    onClick = { selectedPayment = id }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        if (!state.hasCompletedOrdersTour && paymentRect != androidx.compose.ui.geometry.Rect.Zero && cartItems.isNotEmpty()) {
            SpotlightTour(
                steps = listOf(
                    TourStep(
                        title = "Elige cómo pagar",
                        description = "Selecciona tu medio de pago favorito. Recuerda que AlwaysOpen no maneja dinero; pagas directo al tendero.",
                        rect = paymentRect
                    ),
                    TourStep(
                        title = "Finaliza tu Compra",
                        description = "Al confirmar, se enviará tu pedido y se abrirá un chat directo con la tienda.",
                        rect = confirmBtnRect
                    )
                ),
                onFinish = onCompleteTour
            )
        }
    }
}

@Composable
fun PaymentOption(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            if (selected) {
                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun SuccessOverlay(onBack: () -> Unit) {
    val scale by animateFloatAsState(targetValue = 1f, animationSpec = androidx.compose.animation.core.spring())
    
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(5000) 
        onBack()
    }
    
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.scale(scale)) {
            Surface(color = MaterialTheme.colorScheme.tertiary, shape = CircleShape, modifier = Modifier.size(100.dp)) {
                Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(20.dp).fillMaxSize())
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("¡Pedido Enviado!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text("La tienda te contactará en breve", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onBack,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Volver al inicio", modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

