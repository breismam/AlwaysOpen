package com.xiuaelectronics.alwaysopen.ui.seller

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.xiuaelectronics.alwaysopen.ui.auth.Order
import com.xiuaelectronics.alwaysopen.ui.auth.SignInState
import com.xiuaelectronics.alwaysopen.ui.components.SpotlightTour
import com.xiuaelectronics.alwaysopen.ui.components.TourStep
import com.xiuaelectronics.alwaysopen.ui.theme.PrimaryRed
import com.xiuaelectronics.alwaysopen.ui.theme.SuccessGreen
import com.xiuaelectronics.alwaysopen.ui.theme.InfoBlue
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    state: SignInState,
    onBack: () -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onChatClick: (String) -> Unit = {},
    onCompleteTour: () -> Unit = {}
) {
    var filterStatus by remember { mutableStateOf("ALL") }
    var tabsRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var listRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Gestión de Pedidos", fontWeight = FontWeight.ExtraBold) },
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
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // Filter Tabs
                ScrollableTabRow(
                    selectedTabIndex = when(filterStatus) {
                        "ALL" -> 0
                        "PENDING" -> 1
                        "ACCEPTED" -> 2
                        "SHIPPED" -> 3
                        "DELIVERED" -> 4
                        else -> 0
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 16.dp,
                    divider = {},
                    modifier = Modifier.onGloballyPositioned {
                        tabsRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                    }
                ) {
                    listOf("ALL" to "Todos", "PENDING" to "Pendientes", "ACCEPTED" to "Aceptados", "SHIPPED" to "En Camino", "DELIVERED" to "Entregados").forEach { (status, label) ->
                        Tab(
                            selected = filterStatus == status,
                            onClick = { filterStatus = status },
                            text = { 
                                Text(
                                    label, 
                                    color = if (filterStatus == status) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                ) 
                            }
                        )
                    }
                }

                val filteredOrders = if (filterStatus == "ALL") state.orders else state.orders.filter { it.status == filterStatus }

                if (filteredOrders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay pedidos en esta sección", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().onGloballyPositioned {
                            listRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                        },
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredOrders) { order ->
                            OrderCard(order, onUpdateStatus, onChatClick)
                        }
                    }
                }
            }
        }

        if (!state.hasCompletedOrdersTour && tabsRect != androidx.compose.ui.geometry.Rect.Zero) {
            SpotlightTour(
                steps = listOf(
                    TourStep(
                        title = "Filtros de Pedido",
                        description = "Organiza tus ventas por estado: desde los nuevos pendientes hasta los entregados exitosamente.",
                        rect = tabsRect
                    ),
                    if (state.orders.isNotEmpty()) TourStep(
                        title = "Tarjetas de Pedido",
                        description = "Aquí verás qué pidió el cliente y podrás aceptar o enviar el domicilio con un clic.",
                        rect = listRect
                    ) else TourStep(
                        title = "Listado de Pedidos",
                        description = "Cuando recibas ventas, aquí aparecerán todos los detalles del cliente y su ubicación.",
                        rect = listRect
                    )
                ),
                onFinish = onCompleteTour
            )
        }
    }
}

@Composable
fun OrderCard(order: Order, onUpdateStatus: (String, String) -> Unit, onChatClick: (String) -> Unit) {
    val sdf = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    val dateStr = sdf.format(Date(order.createdAt * 1000))

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(order.clientName, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(dateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                StatusChip(order.status)
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            
            order.items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${item.quantity}x ${item.name}", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    Text("$${item.price * item.quantity}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

            if (order.status != "DELIVERED" && order.status != "CANCELLED" && order.status != "PENDING" && order.securityCode.isNotEmpty()) {
                SecurityCodeStoreSection(order.securityCode)
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Text("$${order.total}", fontWeight = FontWeight.Black, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (order.status) {
                        "PENDING" -> {
                            Button(
                                onClick = { 
                                    onUpdateStatus(order.id, "ACCEPTED")
                                    onChatClick(order.clientId)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Aceptar", fontSize = 12.sp, color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(order.id, "CANCELLED") },
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red)
                            ) {
                                Text("Rechazar", fontSize = 12.sp, color = Color.Red)
                            }
                        }
                        "ACCEPTED" -> {
                            Button(
                                onClick = { onUpdateStatus(order.id, "SHIPPED") },
                                colors = ButtonDefaults.buttonColors(containerColor = InfoBlue),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LocalShipping, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Enviar", fontSize = 12.sp, color = Color.White)
                            }
                        }
                        "SHIPPED" -> {
                            // Solo el cliente puede confirmar la entrega
                        }
                    }
                }
            }
            
            Text("Pago: ${order.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun SecurityCodeStoreSection(code: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "CÓDIGO DE ENTREGA",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2E7D32)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            code,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp,
            color = Color(0xFF2E7D32)
        )
        Text(
            "Solicita este código al cliente para entregar",
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
        )
    }
}

@Composable
fun StatusChip(status: String) {
    val (color, label) = when (status) {
        "PENDING" -> Color(0xFFFF9800) to "Pendiente"
        "ACCEPTED" -> Color(0xFF4CAF50) to "Aceptado"
        "SHIPPED" -> Color(0xFF2196F3) to "En Camino"
        "DELIVERED" -> Color(0xFF8BC34A) to "Entregado"
        "CANCELLED" -> Color(0xFFF44336) to "Cancelado"
        else -> Color.Gray to status
    }
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when(status) {
                    "PENDING" -> Icons.Default.AccessTime
                    "SHIPPED" -> Icons.Default.LocalShipping
                    else -> Icons.Default.Check
                },
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

