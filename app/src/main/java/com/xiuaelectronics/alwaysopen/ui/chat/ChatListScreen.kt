package com.xiuaelectronics.alwaysopen.ui.chat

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.xiuaelectronics.alwaysopen.ui.auth.SignInState
import com.xiuaelectronics.alwaysopen.ui.components.SpotlightTour
import com.xiuaelectronics.alwaysopen.ui.components.TourStep
import com.xiuaelectronics.alwaysopen.ui.theme.PrimaryRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    state: SignInState,
    onChatClick: (String) -> Unit,
    onBack: () -> Unit,
    onCompleteTour: () -> Unit = {}
) {
    val currentUserId = state.userData?.userId ?: return
    
    val recentChats = state.messages
        .filter { it.senderId == currentUserId || it.receiverId == currentUserId }
        .map { if (it.senderId == currentUserId) it.receiverId else it.senderId }
        .distinct()

    var listRect by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Mensajes", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        ) { padding ->
            if (recentChats.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No tienes conversaciones aún", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .onGloballyPositioned {
                            listRect = androidx.compose.ui.geometry.Rect(it.positionInRoot(), it.size.toSize())
                        },
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentChats) { otherUserId ->
                        val hasUnread = state.messages.any { 
                            it.senderId == otherUserId && it.receiverId == currentUserId && !it.isRead 
                        }
                        val lastMessage = state.messages.lastOrNull { 
                            it.senderId == otherUserId || it.receiverId == otherUserId 
                        }
                        
                        val otherUserName = state.stores.find { it.id == otherUserId }?.name 
                            ?: state.orders.find { it.clientId == otherUserId }?.clientName
                            ?: "Usuario / Tienda"

                        ModernChatListItem(
                            userId = otherUserId,
                            userName = otherUserName,
                            hasUnread = hasUnread,
                            lastMessage = lastMessage?.text ?: "",
                            onClick = { onChatClick(otherUserId) }
                        )
                    }
                }
            }
        }

        if (!state.hasCompletedChatTour && listRect != androidx.compose.ui.geometry.Rect.Zero && recentChats.isNotEmpty()) {
            SpotlightTour(
                steps = listOf(
                    TourStep(
                        title = "Tus Conversaciones",
                        description = "Aquí aparecerán todos tus chats con clientes o tiendas. Los mensajes nuevos se marcan con un punto rojo.",
                        rect = listRect
                    )
                ),
                onFinish = onCompleteTour
            )
        }
    }
}

@Composable
fun ModernChatListItem(userId: String, userName: String, hasUnread: Boolean, lastMessage: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (hasUnread) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hasUnread) 4.dp else 1.dp),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasUnread) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person, 
                    null, 
                    tint = if (hasUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = userName, 
                        fontWeight = if (hasUnread) FontWeight.Black else FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (hasUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.size(8.dp)
                        ) {}
                    }
                }
                Text(
                    text = if (lastMessage.isNotEmpty()) lastMessage else "Toca para chatear",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    color = if (hasUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, 
                null, 
                modifier = Modifier.size(20.dp), 
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            )
        }
    }
}

