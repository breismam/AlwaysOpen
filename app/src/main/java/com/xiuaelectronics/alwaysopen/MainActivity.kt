package com.xiuaelectronics.alwaysopen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.xiuaelectronics.alwaysopen.auth.GoogleAuthUiClient
import com.xiuaelectronics.alwaysopen.ui.auth.AuthViewModel
import com.xiuaelectronics.alwaysopen.ui.auth.LoginScreen
import com.xiuaelectronics.alwaysopen.ui.auth.RoleSelectionScreen
import com.xiuaelectronics.alwaysopen.ui.auth.UserRole
import com.xiuaelectronics.alwaysopen.ui.client.CartScreen
import com.xiuaelectronics.alwaysopen.ui.client.ClientHomeScreen
import com.xiuaelectronics.alwaysopen.ui.client.OrderHistoryScreen
import com.xiuaelectronics.alwaysopen.ui.client.StoreDetailScreen
import com.xiuaelectronics.alwaysopen.ui.legal.TermsAndConditionsScreen
import com.xiuaelectronics.alwaysopen.ui.seller.Product
import com.xiuaelectronics.alwaysopen.ui.seller.OrdersScreen
import com.xiuaelectronics.alwaysopen.ui.seller.ProductManagementScreen
import com.xiuaelectronics.alwaysopen.ui.seller.SellerRegistrationScreen
import com.xiuaelectronics.alwaysopen.ui.theme.AlwaysOpenTheme
import com.xiuaelectronics.alwaysopen.ui.chat.ChatListScreen
import com.xiuaelectronics.alwaysopen.ui.chat.ChatScreen
import com.xiuaelectronics.alwaysopen.ui.settings.SettingsScreen
import com.xiuaelectronics.alwaysopen.ui.profile.ProfileScreen
import androidx.compose.material.icons.automirrored.filled.Chat
import com.xiuaelectronics.alwaysopen.ui.auth.Message
import com.xiuaelectronics.alwaysopen.ui.theme.PrimaryRed
import com.xiuaelectronics.alwaysopen.ui.auth.TermsAcceptanceScreen
import com.xiuaelectronics.alwaysopen.util.AdManager
import com.xiuaelectronics.alwaysopen.ui.components.AdBanner
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val googleAuthUiClient by lazy {
        GoogleAuthUiClient(
            context = applicationContext,
            onTapClient = Identity.getSignInClient(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize AdMob
        MobileAds.initialize(this) {}
        AdManager.loadInterstitial(this)

        // Request permissions immediately
        val permissions = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.READ_MEDIA_IMAGES,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
        
        val requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { _ -> }
        
        requestPermissionLauncher.launch(permissions)

        // Request battery optimization exemption
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
        
        // Xiaomi/Poco Specific guidance
        val manufacturer = android.os.Build.MANUFACTURER.lowercase()
        if (manufacturer.contains("xiaomi") || manufacturer.contains("poco")) {
            android.widget.Toast.makeText(
                this, 
                "Xiaomi/Poco detectado: Activa 'Inicio Automático' y 'Sin Restricciones' en la info de la app para recibir pedidos.", 
                android.widget.Toast.LENGTH_LONG
            ).show()
        }

        enableEdgeToEdge()
        setContent {
            AlwaysOpenTheme {
                val navController = rememberNavController()
                val viewModel = viewModel<AuthViewModel>()
                val state by viewModel.state.collectAsStateWithLifecycle()
                val context = LocalContext.current

                LaunchedEffect(state.userData, state.selectedRole) {
                    if (state.userData != null && state.selectedRole != UserRole.UNDEFINED) {
                        viewModel.listenForNotifications()
                        viewModel.listenForOrders()
                        viewModel.listenForChatList()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Modern Notification Banner
                    AnimatedVisibility(
                        visible = state.pendingNotification != null,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp, start = 16.dp, end = 16.dp)
                            .zIndex(100f)
                    ) {
                        state.pendingNotification?.let { msg ->
                            NotificationBanner(
                                message = msg,
                                onDismiss = { viewModel.dismissNotification() }
                            )
                            
                            LaunchedEffect(msg) {
                                delay(7000)
                                viewModel.dismissNotification()
                            }
                        }
                    }

                    val launcher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartIntentSenderForResult(),
                        onResult = { result ->
                            if (result.resultCode == RESULT_OK) {
                                lifecycleScope.launch {
                                    val signInResult = googleAuthUiClient.signInWithIntent(
                                        intent = result.data ?: return@launch
                                    )
                                    viewModel.onSignInResult(signInResult)
                                }
                            }
                        }
                    )

                    LaunchedEffect(state.isSignInSuccessful, state.isRoleSaved, state.isLoading, state.isStoreCreated, state.isTermsAccepted) {
                        if (state.isSignInSuccessful && !state.isLoading) {
                            if (!state.isTermsAccepted) {
                                if (navController.currentBackStackEntry?.destination?.route != "terms_acceptance") {
                                    navController.navigate("terms_acceptance") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                                return@LaunchedEffect
                            }

                            if (state.isRoleSaved) {
                                val destination = if (state.selectedRole == UserRole.SELLER && !state.isStoreCreated) {
                                    "seller_registration"
                                } else {
                                    "main_container"
                                }
                                val currentRoute = navController.currentBackStackEntry?.destination?.route
                                if (currentRoute == "login" || currentRoute == "role_selection" || currentRoute == "terms_acceptance" || currentRoute == "seller_registration" || currentRoute == null) {
                                    navController.navigate(destination) {
                                        if (currentRoute != null) {
                                            popUpTo(currentRoute) { inclusive = true }
                                        } else {
                                            popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                        }
                                    }
                                }
                            } else {
                                if (navController.currentBackStackEntry?.destination?.route == "login" || navController.currentBackStackEntry?.destination?.route == "terms_acceptance") {
                                    navController.navigate("role_selection") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        }
                    }

                    NavHost(navController = navController, startDestination = "login") {
                        composable("login") {
                            LoginScreen(
                                state = state,
                                onSignInClick = {
                                    viewModel.onSignInClick()
                                    viewModel.resetState()
                                    lifecycleScope.launch {
                                        val signInIntentSender = googleAuthUiClient.signIn()
                                        if (signInIntentSender == null) {
                                            viewModel.onSignInResult(com.xiuaelectronics.alwaysopen.auth.SignInResult(null, "Error al iniciar Google Sign-In"))
                                        } else {
                                            launcher.launch(IntentSenderRequest.Builder(signInIntentSender).build())
                                        }
                                    }
                                },
                                onTermsClick = { navController.navigate("terms") }
                            )
                        }

                        composable("terms") {
                            TermsAndConditionsScreen(onBack = { navController.popBackStack() })
                        }

                        composable("terms_acceptance") {
                            TermsAcceptanceScreen(
                                onAccept = { viewModel.acceptTerms() },
                                onSignOut = {
                                    viewModel.signOut(googleAuthUiClient)
                                    navController.navigate("login") { popUpTo(0) { inclusive = true } }
                                },
                                isLoading = state.isLoading
                            )
                        }

                        composable("role_selection") {
                            Box(modifier = Modifier.fillMaxSize()) {
                                RoleSelectionScreen(state = state, onRoleSelected = { role -> viewModel.onRoleSelected(role) })
                                TextButton(
                                    onClick = { viewModel.signOut(googleAuthUiClient) },
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
                                ) { Text("Cerrar Sesión / Cambiar Cuenta") }
                            }
                        }

                        composable("seller_registration") {
                            SellerRegistrationScreen(
                                onUpdateField = { name, cat, phone, addr, city, desc, open, logo ->
                                    viewModel.updateStoreDraft(name, cat, phone, addr, city, desc, open, logo)
                                },
                                onFinalize = {
                                    viewModel.saveStoreProfile(state.storeName, state.storeCategory, state.storePhone, state.storeAddress, state.storeCity, state.storeDescription, state.storeIsAlwaysOpen, state.storeLogoUrl)
                                },
                                onBack = { navController.popBackStack() },
                                state = state
                            )
                        }

                        composable("main_container") {
                            var currentBottomTab by remember { mutableStateOf("home") }
                            Scaffold(
                                bottomBar = {
                                    Column {
                                        // AD BANNER Integration
                                        AdBanner(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface))
                                        
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 0.dp
                                        ) {
                                            val items = if (state.selectedRole == UserRole.SELLER) {
                                                listOf(
                                                    Triple("home", "Tienda", Icons.Default.Storefront),
                                                    Triple("chat_list", "Chats", Icons.AutoMirrored.Filled.Chat),
                                                    Triple("cart", "Pedidos", Icons.Default.Receipt),
                                                    Triple("profile", "Perfil", Icons.Default.Person)
                                                )
                                            } else {
                                                listOf(
                                                    Triple("home", "Inicio", Icons.Default.Home),
                                                    Triple("chat_list", "Mensajes", Icons.AutoMirrored.Filled.Chat),
                                                    Triple("cart", "Carrito", Icons.Default.ShoppingBag),
                                                    Triple("profile", "Perfil", Icons.Default.Person)
                                                )
                                            }
                                            items.forEach { (tab, label, icon) ->
                                                val hasUnreadMessages = tab == "chat_list" && state.messages.any { 
                                                    it.receiverId == state.userData?.userId && !it.isRead 
                                                }
                                                
                                                NavigationBarItem(
                                                    selected = currentBottomTab == tab,
                                                    onClick = { currentBottomTab = tab },
                                                    icon = { 
                                                        BadgedBox(
                                                            badge = {
                                                                if (hasUnreadMessages) {
                                                                    Badge { Text("") }
                                                                }
                                                            }
                                                        ) {
                                                            Icon(icon, contentDescription = label)
                                                        }
                                                    },
                                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                        indicatorColor = Color.Transparent
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { padding ->
                                Box(modifier = Modifier.padding(padding)) {
                                    if (state.selectedRole == UserRole.SELLER) {
                                        // VISTA TENDEROS
                                        when (currentBottomTab) {
                                            "home" -> ProductManagementScreen(
                                                state = state,
                                                onSignOut = {
                                                    viewModel.signOut(googleAuthUiClient)
                                                    navController.navigate("login") { popUpTo(0) { inclusive = true } }
                                                },
                                                onAddProduct = { name, price, stock, category, uri ->
                                                    viewModel.addProduct(name, price, stock, category, uri)
                                                },
                                                onUpdateProduct = { id, name, price, stock, category, uri ->
                                                    viewModel.updateProduct(id, name, price, stock, category, uri)
                                                },
                                                onDeleteProduct = { id ->
                                                    viewModel.deleteProduct(id)
                                                },
                                                onEditProfile = { navController.navigate("seller_registration") },
                                                onAvailabilityChange = { productId, available -> viewModel.updateProductAvailability(productId, available) },
                                                onMessagesClick = { currentBottomTab = "chat_list" },
                                                onOrdersClick = { currentBottomTab = "cart" },
                                                onSyncClick = { viewModel.syncBackup() },
                                                onCompleteTour = { viewModel.markHomeTourAsCompleted() }
                                            )
                                            "chat_list" -> {
                                                ChatListScreen(
                                                    state = state,
                                                    onChatClick = { userId -> navController.navigate("chat/$userId") },
                                                    onBack = { currentBottomTab = "home" },
                                                    onCompleteTour = { viewModel.markChatTourAsCompleted() }
                                                )
                                            }
                                            "cart" -> {
                                                OrdersScreen(
                                                    state = state,
                                                    onBack = { currentBottomTab = "home" },
                                                    onUpdateStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                                                    onChatClick = { clientId -> 
                                                        navController.navigate("chat/$clientId")
                                                    },
                                                    onCompleteTour = { viewModel.markOrdersTourAsCompleted() }
                                                )
                                            }
                                            "profile" -> {
                                                ProfileScreen(
                                                    state = state,
                                                    onSignOut = {
                                                        viewModel.signOut(googleAuthUiClient)
                                                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                                                    },
                                                    onSyncBackup = { viewModel.syncBackup() },
                                                    onEditProfile = { navController.navigate("seller_registration") },
                                                    onUpdateProfilePicture = { uri -> viewModel.updateProfilePicture(uri) },
                                                    onOrdersClick = { navController.navigate("order_history") },
                                                    onSaveAddress = { addr, neigh, city -> viewModel.saveUserAddress(addr, neigh, city) },
                                                    onCompleteTour = { viewModel.markProfileTourAsCompleted() }
                                                )
                                            }
                                        }
                                    } else {
                                        // VISTA CLIENTES
                                        when (currentBottomTab) {
                                            "home" -> {
                                                ClientHomeScreen(
                                                    stores = state.stores,
                                                    state = state,
                                                    onSignOut = { viewModel.signOut(googleAuthUiClient); navController.navigate("login") { popUpTo(0) } },
                                                    onRefresh = { viewModel.fetchStores() },
                                                    onStoreClick = { store ->
                                                        viewModel.fetchProducts(store.id)
                                                        viewModel.clearCart()
                                                        navController.navigate("store_detail/${store.id}")
                                                    },
                                                    onMessagesClick = { currentBottomTab = "profile" },
                                                    onOrdersClick = { navController.navigate("order_history") },
                                                    onCompleteTour = { viewModel.markHomeTourAsCompleted() }
                                                )
                                            }
                                            "chat_list" -> {
                                                ChatListScreen(
                                                    state = state,
                                                    onChatClick = { userId -> navController.navigate("chat/$userId") },
                                                    onBack = { currentBottomTab = "home" },
                                                    onCompleteTour = { viewModel.markChatTourAsCompleted() }
                                                )
                                            }
                                            "cart" -> {
                                                CartScreen(
                                                    state = state,
                                                    onBack = { currentBottomTab = "home" },
                                                    onRemoveItem = { productId -> viewModel.removeFromCart(productId) },
                                                    onOrderClick = { paymentMethod ->
                                                        viewModel.placeOrder(context, paymentMethod)
                                                    },
                                                    onCompleteTour = { viewModel.markOrdersTourAsCompleted() }
                                                )
                                            }
                                            "profile" -> {
                                                ProfileScreen(
                                                    state = state,
                                                    onSignOut = {
                                                        viewModel.signOut(googleAuthUiClient)
                                                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                                                    },
                                                    onSyncBackup = { viewModel.syncBackup() },
                                                    onEditProfile = {
                                                        if (state.selectedRole == UserRole.SELLER) {
                                                            navController.navigate("seller_registration")
                                                        }
                                                    },
                                                    onUpdateProfilePicture = { uri -> viewModel.updateProfilePicture(uri) },
                                                    onOrdersClick = { navController.navigate("order_history") },
                                                    onSaveAddress = { addr, neigh, city -> viewModel.saveUserAddress(addr, neigh, city) },
                                                    onCompleteTour = { viewModel.markProfileTourAsCompleted() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        composable(
                            "store_detail/{storeId}",
                            arguments = listOf(navArgument("storeId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val storeId = backStackEntry.arguments?.getString("storeId")
                            val store = state.stores.find { it.id == storeId }
                            if (store != null) {
                                StoreDetailScreen(
                                    store = store,
                                    products = state.products,
                                    cart = state.products.filter { state.cart.containsKey(it.id) },
                                    isLoading = state.isLoading,
                                    isFavorite = state.favoriteStoreIds.contains(store.id),
                                    onBack = { navController.popBackStack() },
                                    onAddToCart = { product -> viewModel.addToCart(product) },
                                    onCartClick = { navController.navigate("cart") },
                                    onToggleFavorite = { viewModel.toggleFavorite(store.id) }
                                )
                            }
                        }

                        composable("cart") {
                            CartScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onRemoveItem = { productId -> viewModel.removeFromCart(productId) },
                                onOrderClick = { paymentMethod ->
                                    viewModel.placeOrder(context, paymentMethod)
                                    navController.navigate("main_container") {
                                        popUpTo("cart") { inclusive = true }
                                    }
                                },
                                onCompleteTour = { viewModel.markOrdersTourAsCompleted() }
                            )
                        }

                        composable("order_history") {
                            OrderHistoryScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onCancelOrder = { orderId ->
                                    viewModel.updateOrderStatus(orderId, "CANCELLED")
                                },
                                onConfirmOrder = { orderId ->
                                    viewModel.updateOrderStatus(orderId, "DELIVERED")
                                },
                                onRateStore = { storeId, isLike ->
                                    viewModel.rateStore(storeId, isLike)
                                }
                            )
                        }

                        composable("chat/{otherUserId}",
                            arguments = listOf(navArgument("otherUserId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val otherUserId = backStackEntry.arguments?.getString("otherUserId") ?: return@composable
                            val otherUserName = state.stores.find { it.id == otherUserId }?.name 
                                ?: if (state.selectedRole == UserRole.SELLER) "Cliente" else "Tienda"

                            LaunchedEffect(otherUserId) {
                                viewModel.listenForMessages(otherUserId)
                            }

                            DisposableEffect(Unit) {
                                onDispose { viewModel.stopListeningMessages() }
                            }

                            ChatScreen(
                                state = state,
                                otherUserName = otherUserName,
                                onBack = { navController.popBackStack() },
                                onSendMessage = { text -> viewModel.sendMessage(otherUserId, text) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationBanner(message: String, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onDismiss() },
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D3B66))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.2f),
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Aviso de AlwaysOpen",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    message,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.5f))
            }
        }
    }
}

