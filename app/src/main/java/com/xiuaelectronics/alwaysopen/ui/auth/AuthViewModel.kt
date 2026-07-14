package com.xiuaelectronics.alwaysopen.ui.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.app.Application
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import com.xiuaelectronics.alwaysopen.data.*
import com.xiuaelectronics.alwaysopen.util.ImageUtils
import androidx.lifecycle.viewModelScope
import com.xiuaelectronics.alwaysopen.auth.SignInResult
import com.xiuaelectronics.alwaysopen.auth.UserData
import com.xiuaelectronics.alwaysopen.ui.seller.Product
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(SignInState())
    val state = _state.asStateFlow()

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val localDb = AppDatabase.getDatabase(application)

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val userData = UserData(
                userId = currentUser.uid,
                username = currentUser.displayName,
                profilePictureUrl = currentUser.photoUrl?.toString()
            )
            _state.update { it.copy(
                isSignInSuccessful = true,
                userData = userData,
                isLoading = true
            ) }
            checkExistingUserRole(currentUser.uid)
        }
    }

    fun onSignInClick() {
        _state.update { it.copy(isLoading = true, signInError = null) }
    }

    fun resetState() {
        _state.update { SignInState() }
    }

    fun onSignInResult(result: SignInResult) {
        _state.update { it.copy(
            isSignInSuccessful = result.data != null,
            signInError = result.errorMessage,
            userData = result.data,
            isLoading = result.data != null
        ) }
        
        if (result.data != null) {
            checkExistingUserRole(result.data.userId)
        }
    }

    private fun checkExistingUserRole(userId: String) {
        viewModelScope.launch {
            try {
                val document = db.collection("users").document(userId).get().await()
                if (document.exists()) {
                    val roleStr = document.getString("role")
                    val role = try { UserRole.valueOf(roleStr ?: "UNDEFINED") } catch (e: Exception) { UserRole.UNDEFINED }
                    
                    val address = document.getString("address") ?: ""
                    val neighborhood = document.getString("neighborhood") ?: ""
                    val city = document.getString("city") ?: ""
                    val termsAccepted = document.getBoolean("termsAccepted") ?: false
                    val homeTour = document.getBoolean("hasCompletedHomeTour") ?: false
                    val chatTour = document.getBoolean("hasCompletedChatTour") ?: false
                    val ordersTour = document.getBoolean("hasCompletedOrdersTour") ?: false
                    val profileTour = document.getBoolean("hasCompletedProfileTour") ?: false

                    if (role != UserRole.UNDEFINED) {
                        if (role == UserRole.SELLER) {
                            checkIfStoreExists(userId)
                            _state.update { it.copy(
                                selectedRole = role, 
                                isRoleSaved = true, 
                                userAddress = address, 
                                userNeighborhood = neighborhood, 
                                userCity = city, 
                                isTermsAccepted = termsAccepted,
                                hasCompletedHomeTour = homeTour,
                                hasCompletedChatTour = chatTour,
                                hasCompletedOrdersTour = ordersTour,
                                hasCompletedProfileTour = profileTour
                            ) }
                        } else {
                            if (role == UserRole.CLIENT) { 
                                fetchStores()
                                fetchFavorites(userId)
                            }
                            _state.update { it.copy(
                                selectedRole = role, 
                                isRoleSaved = true, 
                                isLoading = false, 
                                userAddress = address, 
                                userNeighborhood = neighborhood, 
                                userCity = city, 
                                isTermsAccepted = termsAccepted,
                                hasCompletedHomeTour = homeTour,
                                hasCompletedChatTour = chatTour,
                                hasCompletedOrdersTour = ordersTour,
                                hasCompletedProfileTour = profileTour
                            ) }
                            performCloudCleanup()
                            startBackgroundService()
                        }
                    } else {
                        _state.update { it.copy(
                            isLoading = false, 
                            userAddress = address, 
                            userNeighborhood = neighborhood, 
                            userCity = city, 
                            isTermsAccepted = termsAccepted,
                            hasCompletedHomeTour = homeTour,
                            hasCompletedChatTour = chatTour,
                            hasCompletedOrdersTour = ordersTour,
                            hasCompletedProfileTour = profileTour
                        ) }
                    }
                } else {
                    _state.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun performCloudCleanup() {
        val userId = _state.value.userData?.userId ?: return
        val sevenDaysAgoSeconds = (System.currentTimeMillis() / 1000) - (7 * 24 * 60 * 60)
        val threshold = com.google.firebase.Timestamp(sevenDaysAgoSeconds, 0)
        
        viewModelScope.launch {
            try {
                // 1. Limpiar chats antiguos donde el usuario participa
                val oldMessages = db.collection("chats")
                    .whereArrayContains("participants", userId)
                    .whereLessThan("timestamp", threshold)
                    .get().await()
                
                oldMessages.documents.forEach { it.reference.delete() }

                // 2. Limpiar pedidos antiguos finalizados (entregados o cancelados)
                val roleField = if (_state.value.selectedRole == UserRole.SELLER) "storeId" else "clientId"
                val oldOrders = db.collection("orders")
                    .whereEqualTo(roleField, userId)
                    .whereLessThan("createdAt", threshold)
                    .get().await()
                
                oldOrders.documents.forEach { doc ->
                    val status = doc.getString("status") ?: ""
                    if (status == "DELIVERED" || status == "CANCELLED") {
                        doc.reference.delete()
                    }
                }
                
                // 3. Limpiar notificaciones antiguas
                val oldNotifications = db.collection("notifications")
                    .whereEqualTo("userId", userId)
                    .whereLessThan("createdAt", threshold)
                    .get().await()
                
                oldNotifications.documents.forEach { it.reference.delete() }

                Log.d("AuthViewModel", "Limpieza de nube completada: Datos de más de 7 días eliminados.")
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error en limpieza de nube: ${e.message}")
            }
        }
    }

    private fun checkIfStoreExists(userId: String) {
        viewModelScope.launch {
            try {
                val storeDoc = db.collection("stores").document(userId).get().await()
                if (storeDoc.exists()) {
                    _state.update { it.copy(
                        isStoreCreated = true,
                        storeName = storeDoc.getString("name") ?: "",
                        storeCategory = storeDoc.getString("category") ?: "",
                        storePhone = storeDoc.getString("phone") ?: "",
                        storeAddress = storeDoc.getString("address") ?: "",
                        storeCity = storeDoc.getString("city") ?: "Bogotá",
                        storeDescription = storeDoc.getString("description") ?: "",
                        storeIsAlwaysOpen = storeDoc.getBoolean("isAlwaysOpen") ?: false,
                        storeLogoUrl = storeDoc.getString("logoUrl"),
                        currentStore = com.xiuaelectronics.alwaysopen.ui.client.Store(
                            id = userId,
                            name = storeDoc.getString("name") ?: "",
                            category = storeDoc.getString("category") ?: "",
                            address = storeDoc.getString("address") ?: "",
                            city = storeDoc.getString("city") ?: "Bogotá",
                            logoUrl = storeDoc.getString("logoUrl"),
                            isAlwaysOpen = storeDoc.getBoolean("isAlwaysOpen") ?: false,
                            phone = storeDoc.getString("phone") ?: ""
                        )
                    ) }
                    fetchProducts(userId)
                }
                _state.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun fetchProducts(storeId: String? = null) {
        val id = storeId ?: _state.value.userData?.userId ?: return
        Log.d("AuthViewModel", "Fetching products for store: $id")
        viewModelScope.launch {
            try {
                val storeDoc = db.collection("stores").document(id).get().await()
                val storeName = storeDoc.getString("name") ?: _state.value.storeName
                
                val snapshot = db.collection("stores").document(id).collection("products").get().await()
                val productList = snapshot.documents.mapNotNull { doc ->
                    val rawImageUrl = doc.getString("imageUrl")
                    val updatedAt = try { 
                        doc.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis()
                    } catch (e: Exception) {
                        System.currentTimeMillis()
                    }
                    Product(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        price = doc.getDouble("price") ?: 0.0,
                        stock = doc.getLong("stock")?.toInt() ?: 0,
                        isAvailable = doc.getBoolean("isAvailable") ?: true,
                        imageUrl = if (rawImageUrl.isNullOrBlank()) null else rawImageUrl,
                        category = doc.getString("category") ?: "",
                        storeId = id,
                        storeName = storeName,
                        updatedAt = updatedAt
                    )
                }
                Log.d("AuthViewModel", "Fetched ${productList.size} products")
                _state.update { it.copy(products = productList) }
                
                // Sync to local
                localDb.productDao().insertProducts(productList.map { 
                    LocalProduct(it.id, it.name, it.price, it.stock, it.isAvailable, it.imageUrl, it.category, null, it.storeId, it.storeName, it.updatedAt)
                })
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error fetching products: ${e.message}", e)
            }
        }
    }

    private var saveJob: Job? = null

    fun updateStoreDraft(name: String? = null, category: String? = null, phone: String? = null, address: String? = null, city: String? = null, description: String? = null, isAlwaysOpen: Boolean? = null, logoUrl: String? = null) {
        _state.update { it.copy(
            storeName = name ?: it.storeName,
            storeCategory = category ?: it.storeCategory,
            storePhone = phone ?: it.storePhone,
            storeAddress = address ?: it.storeAddress,
            storeCity = city ?: it.storeCity,
            storeDescription = description ?: it.storeDescription,
            storeIsAlwaysOpen = isAlwaysOpen ?: it.storeIsAlwaysOpen,
            storeLogoUrl = logoUrl ?: it.storeLogoUrl
        ) }
        
        // Bloqueamos el auto-guardado si la imagen es local (content://) para evitar corromper Firestore
        // La imagen se procesará y guardará de forma oficial solo en saveStoreProfile()
        val currentLogo = _state.value.storeLogoUrl
        if (currentLogo != null && (currentLogo.startsWith("content") || currentLogo.startsWith("file"))) return

        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(1500)
            try {
                val userId = _state.value.userData?.userId ?: return@launch
                
                // Filtro estricto: Solo guardamos la URL si es de internet o Base64 real (no content://)
                val logoToSave = if (_state.value.storeLogoUrl?.startsWith("data:image") == true || _state.value.storeLogoUrl?.startsWith("http") == true) {
                    _state.value.storeLogoUrl
                } else {
                    null 
                }

                val storeData = mutableMapOf<String, Any>(
                    "name" to _state.value.storeName,
                    "category" to _state.value.storeCategory,
                    "phone" to _state.value.storePhone,
                    "address" to _state.value.storeAddress,
                    "city" to _state.value.storeCity,
                    "description" to _state.value.storeDescription,
                    "isAlwaysOpen" to _state.value.storeIsAlwaysOpen,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
                if (logoToSave != null) storeData["logoUrl"] = logoToSave

                db.collection("stores").document(userId).set(storeData, com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error en auto-save: ${e.message}")
            }
        }
    }

    fun fetchStores() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val snapshot = db.collection("stores").get().await()
                val storeList = snapshot.documents.mapNotNull { doc ->
                    com.xiuaelectronics.alwaysopen.ui.client.Store(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        category = doc.getString("category") ?: "",
                        address = doc.getString("address") ?: "",
                        city = doc.getString("city") ?: "Bogotá",
                        logoUrl = doc.getString("logoUrl"),
                        isAlwaysOpen = doc.getBoolean("isAlwaysOpen") ?: false,
                        phone = doc.getString("phone") ?: "",
                        likes = doc.getLong("likes")?.toInt() ?: 0,
                        dislikes = doc.getLong("dislikes")?.toInt() ?: 0
                    )
                }
                _state.update { it.copy(stores = storeList, isLoading = false) }
                
                // Fetch ALL products for global search in the same scope to ensure completion
                val allProducts = mutableListOf<Product>()
                storeList.forEach { store ->
                    try {
                        val prodSnapshot = db.collection("stores").document(store.id).collection("products").get().await()
                        val productList = prodSnapshot.documents.mapNotNull { doc ->
                            Product(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                price = doc.getDouble("price") ?: 0.0,
                                stock = doc.getLong("stock")?.toInt() ?: 0,
                                isAvailable = doc.getBoolean("isAvailable") ?: true,
                                imageUrl = doc.getString("imageUrl"),
                                category = doc.getString("category") ?: "",
                                storeId = store.id,
                                storeName = store.name,
                                updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                            )
                        }
                        allProducts.addAll(productList)
                    } catch (e: Exception) {
                        Log.w("AuthViewModel", "Failed to fetch products for store ${store.name}: ${e.message}")
                    }
                }
                Log.d("AuthViewModel", "Total global products for search: ${allProducts.size}")
                _state.update { it.copy(allGlobalProducts = allProducts) }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error fetching stores: ${e.message}")
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onRoleSelected(role: UserRole) {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId).update("role", role.name).await()
                _state.update { it.copy(selectedRole = role, isRoleSaved = true, isLoading = false) }
                if (role == UserRole.CLIENT) { fetchStores() }
            } catch (e: Exception) {
                // If update fails, maybe document doesn't have role yet, use set with merge
                db.collection("users").document(userId).set(hashMapOf("role" to role.name), com.google.firebase.firestore.SetOptions.merge()).await()
                _state.update { it.copy(selectedRole = role, isRoleSaved = true, isLoading = false) }
                if (role == UserRole.CLIENT) { fetchStores() }
            }
        }
    }

    fun acceptTerms() {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId).set(hashMapOf("termsAccepted" to true), com.google.firebase.firestore.SetOptions.merge()).await()
                _state.update { it.copy(isTermsAccepted = true, isLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun signOut(googleAuthUiClient: com.xiuaelectronics.alwaysopen.auth.GoogleAuthUiClient) {
        stopBackgroundService()
        viewModelScope.launch {
            googleAuthUiClient.signOut()
            _state.update { SignInState() }
        }
    }

    private suspend fun processImageToBase64(uri: Uri): String? {
        return try {
            val bytes = ImageUtils.compressImage(getApplication(), uri, 50) ?: return null
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Log.d("AuthViewModel", "Imagen convertida a Base64. Tamaño: ${base64.length} caracteres")
            "data:image/jpeg;base64,$base64"
        } catch (e: Exception) {
            Log.e("AuthViewModel", "Error al convertir imagen: ${e.message}")
            null
        }
    }

    fun saveStoreProfile(name: String, category: String, phone: String, address: String, city: String, description: String, isAlwaysOpen: Boolean, logoUri: String?) {
        saveJob?.cancel()
        _state.update { it.copy(isLoading = true, signInError = null) }
        
        viewModelScope.launch {
            try {
                val userId = _state.value.userData?.userId ?: return@launch
                var finalLogoUrl = logoUri ?: _state.value.storeLogoUrl

                if (logoUri != null && (logoUri.startsWith("content") || logoUri.startsWith("file"))) {
                    val base64 = processImageToBase64(Uri.parse(logoUri))
                    if (base64 != null) {
                        finalLogoUrl = base64
                    } else {
                        _state.update { it.copy(isLoading = false, signInError = "Error al procesar el logo") }
                        return@launch
                    }
                }

                val storeData = hashMapOf(
                    "name" to name,
                    "category" to category,
                    "phone" to phone,
                    "address" to address,
                    "city" to city,
                    "description" to description,
                    "isAlwaysOpen" to isAlwaysOpen,
                    "logoUrl" to (finalLogoUrl ?: ""),
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )

                db.collection("stores").document(userId).set(storeData).await()
                
                // Forzar actualización inmediata del estado local
                _state.update { it.copy(
                    isStoreCreated = true, 
                    storeLogoUrl = finalLogoUrl, 
                    storeCity = city,
                    storeName = name,
                    storeCategory = category,
                    isLoading = false
                ) }
                fetchStores()
                checkIfStoreExists(userId) // Recargar datos completos de la tienda recién creada
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, signInError = "Error Firestore: ${e.localizedMessage}") }
            }
        }
    }

    fun addProduct(name: String, price: Double, stock: Int, category: String, imageUri: Uri?) {
        val userId = _state.value.userData?.userId ?: return
        
        viewModelScope.launch {
            _state.update { it.copy(isUploading = true, signInError = null) }
            try {
                // Verificar límite de 35 productos
                val currentCount = _state.value.products.size
                if (currentCount >= 35) {
                    _state.update { it.copy(
                        isUploading = false, 
                        signInError = "Límite alcanzado: Máximo 35 productos por tienda." 
                    ) }
                    return@launch
                }

                var finalImageUrl = ""
                if (imageUri != null) {
                    val base64 = processImageToBase64(imageUri)
                    if (base64 != null) {
                        finalImageUrl = base64
                    } else {
                        _state.update { it.copy(isUploading = false, signInError = "Error al procesar la imagen") }
                        return@launch
                    }
                }

                val productData = hashMapOf(
                    "name" to name,
                    "price" to price,
                    "stock" to stock,
                    "category" to category,
                    "imageUrl" to finalImageUrl,
                    "isAvailable" to true,
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
                
                db.collection("stores").document(userId).collection("products").add(productData).await()
                Log.d("AuthViewModel", "Producto agregado con éxito. Refrescando lista...")
                fetchProducts(userId)
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error al agregar producto: ${e.message}")
                _state.update { it.copy(signInError = "Error Firestore: ${e.localizedMessage}") }
            } finally {
                _state.update { it.copy(isUploading = false) }
            }
        }
    }

    fun updateProduct(productId: String, name: String, price: Double, stock: Int, category: String, imageUri: Uri?) {
        val userId = _state.value.userData?.userId ?: return
        
        viewModelScope.launch {
            _state.update { it.copy(isUploading = true, signInError = null) }
            try {
                val currentProduct = _state.value.products.find { it.id == productId }
                var finalImageUrl = currentProduct?.imageUrl
                
                if (imageUri != null && (imageUri.toString().startsWith("content") || imageUri.toString().startsWith("file"))) {
                    val base64 = processImageToBase64(imageUri)
                    if (base64 != null) {
                        finalImageUrl = base64
                    } else {
                        _state.update { it.copy(isUploading = false, signInError = "Error al procesar la imagen") }
                        return@launch
                    }
                }

                val productData = mutableMapOf<String, Any>(
                    "name" to name,
                    "price" to price,
                    "stock" to stock,
                    "category" to category,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
                if (finalImageUrl != null) productData["imageUrl"] = finalImageUrl
                
                db.collection("stores").document(userId).collection("products").document(productId).update(productData).await()
                Log.d("AuthViewModel", "Producto actualizado con éxito. Refrescando lista...")
                fetchProducts(userId)
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error al actualizar producto: ${e.message}")
                _state.update { it.copy(signInError = "Error Firestore: ${e.localizedMessage}") }
            } finally {
                _state.update { it.copy(isUploading = false) }
            }
        }
    }

    fun deleteProduct(productId: String) {
        val userId = _state.value.userData?.userId ?: return
        viewModelScope.launch {
            try {
                db.collection("stores").document(userId).collection("products").document(productId).delete().await()
                fetchProducts(userId)
            } catch (e: Exception) { }
        }
    }

    fun updateProductAvailability(productId: String, isAvailable: Boolean) {
        val userId = _state.value.userData?.userId ?: return
        viewModelScope.launch {
            try {
                db.collection("stores").document(userId).collection("products").document(productId).update("isAvailable", isAvailable).await()
                fetchProducts(userId)
            } catch (e: Exception) { }
        }
    }

    fun addToCart(product: Product) {
        _state.update { currentState ->
            val newCart = currentState.cart.toMutableMap()
            val currentItem = newCart[product.id]
            val currentCount = currentItem?.quantity ?: 0
            if (currentCount < product.stock) {
                newCart[product.id] = CartItem(product, currentCount + 1)
            }
            currentState.copy(cart = newCart)
        }
    }

    fun removeFromCart(productId: String) {
        _state.update { currentState ->
            val newCart = currentState.cart.toMutableMap()
            val currentItem = newCart[productId] ?: return@update currentState
            if (currentItem.quantity > 1) {
                newCart[productId] = currentItem.copy(quantity = currentItem.quantity - 1)
            } else {
                newCart.remove(productId)
            }
            currentState.copy(cart = newCart)
        }
    }

    fun clearCart() { _state.update { it.copy(cart = emptyMap()) } }

    fun placeOrder(context: Context, paymentMethod: String) {
        val cartItems = _state.value.cart
        if (cartItems.isEmpty()) return

        val address = _state.value.userAddress
        val neighborhood = _state.value.userNeighborhood
        val city = _state.value.userCity

        if (address.isBlank() || city.isBlank()) {
            _state.update { it.copy(pendingNotification = "Por favor, configura tu dirección en el perfil antes de pedir.") }
            return
        }

        _state.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            try {
                // Verificar stock y disponibilidad antes de procesar
                for (item in cartItems.values) {
                    val prodDoc = db.collection("stores").document(item.product.storeId ?: "")
                        .collection("products").document(item.product.id).get().await()
                    
                    val currentStock = prodDoc.getLong("stock") ?: 0L
                    val isAvailable = prodDoc.getBoolean("isAvailable") ?: false
                    
                    if (!isAvailable || currentStock < item.quantity) {
                        _state.update { it.copy(
                            isLoading = false, 
                            pendingNotification = "El producto ${item.product.name} ya no está disponible o no hay stock suficiente."
                        ) }
                        return@launch
                    }
                }

                // Group items by storeId
                val itemsByStore = cartItems.values.groupBy { it.product.storeId ?: "Unknown" }

                itemsByStore.forEach { (storeId, items) ->
                    val userName = _state.value.userData?.username ?: "un cliente"
                    val orderSummary = StringBuilder("¡Hola! 👋 Soy $userName y acabo de hacer un pedido por AlwaysOpen. Me gustaría coordinar la entrega contigo.\n\n")
                    var total = 0.0
                    
                    orderSummary.append("*Detalle del Pedido:*\n")
                    items.forEach { item ->
                        val product = item.product
                        val qty = item.quantity
                        val subtotal = product.price * qty
                        orderSummary.append("• ${qty}x *${product.name}* ($${product.price})\n")
                        total += subtotal
                        
                        // Restar stock en Firestore
                        db.collection("stores").document(storeId)
                            .collection("products").document(product.id)
                            .update("stock", com.google.firebase.firestore.FieldValue.increment(-qty.toLong()))
                    }
                    
                    orderSummary.append("\n*Total Productos:* $${total}\n")
                    orderSummary.append("*Mi Dirección:* $address, $neighborhood, $city\n")
                    orderSummary.append("*Pagaré con:* $paymentMethod 🤝\n")
                    orderSummary.append("\n_¿Me confirmas por favor el valor total con el domicilio incluido?_ 🛵")

                    sendMessage(storeId, orderSummary.toString())
                    saveOrderToFirestore(storeId, items, total, paymentMethod, "$address, $neighborhood, $city")
                }
                clearCart()
                _state.update { it.copy(isLoading = false, pendingNotification = "¡Pedido realizado con éxito! 🎉") }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error placing order: ${e.message}")
                _state.update { it.copy(isLoading = false, pendingNotification = "Error al procesar el pedido. Inténtalo de nuevo.") }
            }
        }
    }

    private suspend fun saveOrderToFirestore(storeId: String, items: List<CartItem>, total: Double, paymentMethod: String, fullAddress: String) {
        val userId = _state.value.userData?.userId ?: return
        val userName = _state.value.userData?.username ?: "Cliente"
        
        val orderData = hashMapOf(
            "clientId" to userId,
            "clientName" to userName,
            "storeId" to storeId,
            "deliveryAddress" to fullAddress,
            "items" to items.map { 
                hashMapOf(
                    "productId" to it.product.id,
                    "name" to it.product.name,
                    "quantity" to it.quantity,
                    "price" to it.product.price
                )
            },
            "total" to total,
            "paymentMethod" to paymentMethod,
            "status" to "PENDING",
            "securityCode" to "",
            "createdAt" to com.google.firebase.Timestamp.now()
        )
        
        try {
            db.collection("orders").add(orderData).await()
            
            // Notify seller
            val notificationData = hashMapOf(
                "userId" to storeId,
                "message" to "¡Nuevo pedido de $userName!",
                "isRead" to false,
                "createdAt" to com.google.firebase.Timestamp.now()
            )
            db.collection("notifications").add(notificationData).await()
        } catch (e: Exception) {
            Log.e("AuthViewModel", "Error saving order: ${e.message}")
        }
    }

    fun sendMessage(receiverId: String, text: String) {
        val senderId = _state.value.userData?.userId ?: return
        val messageData = hashMapOf(
            "senderId" to senderId,
            "receiverId" to receiverId,
            "participants" to listOf(senderId, receiverId),
            "text" to text,
            "isRead" to false,
            "timestamp" to com.google.firebase.Timestamp.now()
        )

        viewModelScope.launch {
            try {
                db.collection("chats").add(messageData).await()
                
                // Crear notificación para el receptor
                val notificationData = hashMapOf(
                    "userId" to receiverId,
                    "message" to "Tienes un nuevo mensaje 💬",
                    "isRead" to false,
                    "createdAt" to com.google.firebase.Timestamp.now()
                )
                db.collection("notifications").add(notificationData).await()
            } catch (e: Exception) { }
        }
    }

    private var messageListener: ListenerRegistration? = null
    fun listenForMessages(otherUserId: String) {
        val currentUserId = _state.value.userData?.userId ?: return
        messageListener?.remove()

        viewModelScope.launch {
            try {
                messageListener = db.collection("chats")
                    .whereArrayContains("participants", currentUserId)
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.ASCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e("AuthViewModel", "Chat listener error: ${error.message}")
                            return@addSnapshotListener
                        }
                        
                        val msgs = snapshot?.documents?.mapNotNull { doc ->
                            val parts = doc.get("participants") as? List<String> ?: return@mapNotNull null
                            if (parts.contains(otherUserId)) {
                                // Mark as read if I am the receiver
                                if (doc.getString("receiverId") == currentUserId && doc.getBoolean("isRead") == false) {
                                    db.collection("chats").document(doc.id).update("isRead", true)
                                }
                                
                                val ts = doc.getTimestamp("timestamp")
                                Message(
                                    id = doc.id,
                                    senderId = doc.getString("senderId") ?: "",
                                    receiverId = doc.getString("receiverId") ?: "",
                                    text = doc.getString("text") ?: "",
                                    isRead = doc.getBoolean("isRead") ?: true,
                                    timestamp = ts?.seconds ?: (System.currentTimeMillis() / 1000)
                                )
                            } else null
                        } ?: emptyList()
                        
                        Log.d("AuthViewModel", "Updating messages for $otherUserId. Count: ${msgs.size}")
                        _state.update { it.copy(messages = msgs) }
                    }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Critical error in listenForMessages: ${e.message}")
            }
        }
    }

    fun listenForChatList() {
        val currentUserId = _state.value.userData?.userId ?: return
        messageListener?.remove()
        
        messageListener = db.collection("chats")
            .whereArrayContains("participants", currentUserId)
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val msgs = snapshot?.documents?.mapNotNull { doc ->
                    Message(
                        id = doc.id,
                        senderId = doc.getString("senderId") ?: "",
                        receiverId = doc.getString("receiverId") ?: "",
                        text = doc.getString("text") ?: "",
                        isRead = doc.getBoolean("isRead") ?: true,
                        timestamp = doc.getTimestamp("timestamp")?.seconds ?: 0L
                    )
                } ?: emptyList()
                _state.update { it.copy(messages = msgs) }
            }
    }

    fun stopListeningMessages() {
        messageListener?.remove()
        messageListener = null
    }

    fun syncBackup() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val userId = _state.value.userData?.userId ?: return@launch
                val products = localDb.productDao().getAllProductsSync()
                
                for (product in products) {
                    val imageUrlValue: String = product.imageUrl ?: ""
                    val productData = mutableMapOf<String, Any>(
                        "name" to product.name,
                        "price" to product.price,
                        "stock" to product.stock,
                        "category" to product.category,
                        "imageUrl" to imageUrlValue,
                        "isAvailable" to product.isAvailable,
                        "updatedAt" to com.google.firebase.Timestamp(product.updatedAt / 1000, ((product.updatedAt % 1000) * 1000000).toInt())
                    )
                    db.collection("stores").document(userId).collection("products").document(product.id).set(productData, com.google.firebase.firestore.SetOptions.merge()).await()
                }
                fetchProducts()
            } catch (e: Exception) { } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun listenForNotifications() {
        val userId = _state.value.userData?.userId ?: return
        db.collection("notifications")
            .whereEqualTo("userId", userId)
            .whereEqualTo("isRead", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val notification = snapshot?.documents?.firstOrNull()?.getString("message")
                if (notification != null) {
                    _state.update { it.copy(pendingNotification = notification) }
                }
            }
    }

    fun dismissNotification() {
        val userId = _state.value.userData?.userId ?: return
        viewModelScope.launch {
            try {
                val snapshot = db.collection("notifications")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("isRead", false)
                    .get().await()
                
                snapshot.documents.forEach { doc ->
                    db.collection("notifications").document(doc.id).update("isRead", true).await()
                }
            } catch (e: Exception) { }
        }
        _state.update { it.copy(pendingNotification = null) }
    }

    private var ordersListener: ListenerRegistration? = null
    fun listenForOrders() {
        val userId = _state.value.userData?.userId ?: return
        val role = _state.value.selectedRole
        
        Log.d("AuthViewModel", "Listening for orders. User: $userId, Role: $role")

        ordersListener?.remove()
        
        val query = if (role == UserRole.SELLER) {
            db.collection("orders").whereEqualTo("storeId", userId)
        } else {
            db.collection("orders").whereEqualTo("clientId", userId)
        }
        
        ordersListener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("AuthViewModel", "Error listening for orders: ${error.message}")
                return@addSnapshotListener
            }
            
            val orderList = snapshot?.documents?.mapNotNull { doc ->
                val itemsRaw = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
                val items = itemsRaw.map { 
                    OrderItem(
                        productId = it["productId"] as? String ?: "",
                        name = it["name"] as? String ?: "",
                        quantity = (it["quantity"] as? Long)?.toInt() ?: 0,
                        price = (it["price"] as? Double) ?: 0.0
                    )
                }
                Order(
                    id = doc.id,
                    clientId = doc.getString("clientId") ?: "",
                    clientName = doc.getString("clientName") ?: "",
                    storeId = doc.getString("storeId") ?: "",
                    items = items,
                    total = doc.getDouble("total") ?: 0.0,
                    paymentMethod = doc.getString("paymentMethod") ?: "",
                    status = doc.getString("status") ?: "PENDING",
                    securityCode = doc.getString("securityCode") ?: "",
                    codeGeneratedAt = doc.getTimestamp("codeGeneratedAt")?.seconds ?: 0L,
                    createdAt = doc.getTimestamp("createdAt")?.seconds ?: 0L
                )
            }?.sortedByDescending { it.createdAt } ?: emptyList()
            
            _state.update { it.copy(orders = orderList) }
        }
    }

    fun fetchOrders() {
        listenForOrders()
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                val updates = mutableMapOf<String, Any>("status" to newStatus)
                
                // Generar código solo al aceptar
                if (newStatus == "ACCEPTED") {
                    updates["securityCode"] = (100000..999999).random().toString()
                    updates["codeGeneratedAt"] = com.google.firebase.Timestamp.now()
                }

                db.collection("orders").document(orderId).update(updates).await()
                
                val orderDoc = db.collection("orders").document(orderId).get().await()
                val clientId = orderDoc.getString("clientId") ?: return@launch
                val storeId = orderDoc.getString("storeId") ?: return@launch
                val currentRole = _state.value.selectedRole
                
                // Determinamos quién debe recibir la notificación
                val targetUserId = if (currentRole == UserRole.SELLER) clientId else storeId
                
                val statusTextText = when(newStatus) {
                    "ACCEPTED" -> "He aceptado tu pedido ✅ ¡Ya mismo empiezo a prepararlo!"
                    "SHIPPED" -> "¡Tu pedido ya va en camino! 🛵"
                    "DELIVERED" -> "Pedido entregado con éxito 📦 ¡Espero que lo disfrutes!"
                    "CANCELLED" -> "Lo siento, el pedido ha sido cancelado ❌"
                    else -> "El estado del pedido cambió a $newStatus"
                }

                val statusText = when(newStatus) {
                    "ACCEPTED" -> "¡Tu pedido ha sido aceptado! ✅"
                    "SHIPPED" -> "¡Tu pedido va en camino! 2"
                    "DELIVERED" -> "Tu pedido ha sido entregado 📦"
                    "CANCELLED" -> {
                        if (currentRole == UserRole.CLIENT) "Un cliente ha cancelado un pedido ❌"
                        else "Tu pedido ha sido cancelado ❌"
                    }
                    else -> "El estado de tu pedido ha cambiado a $newStatus"
                }
                
                val notificationData = hashMapOf(
                    "userId" to targetUserId,
                    "message" to statusText,
                    "isRead" to false,
                    "createdAt" to com.google.firebase.Timestamp.now()
                )
                db.collection("notifications").add(notificationData).await()

                // Si es un cambio crítico, enviamos un mensaje automático al chat para dejar registro
                val storeName = _state.value.storeName.ifBlank { "La tienda" }
                val autoMsg = "$storeName: $statusTextText (Pedido #${orderId.takeLast(6).uppercase()})"
                sendMessage(targetUserId, autoMsg)

                fetchOrders()
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error updating order status: ${e.message}")
            }
        }
    }

    fun updateProfilePicture(imageUri: Uri) {
        val userId = _state.value.userData?.userId ?: return
        
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, signInError = null) }
            try {
                val base64 = processImageToBase64(imageUri)
                if (base64 != null) {
                    db.collection("users").document(userId).update("profilePictureUrl", base64).await()
                    _state.update { currentState ->
                        currentState.copy(
                            userData = currentState.userData?.copy(profilePictureUrl = base64),
                            isLoading = false
                        )
                    }
                } else {
                    _state.update { it.copy(isLoading = false, signInError = "Error al procesar la imagen de perfil") }
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Error updating profile picture: ${e.message}")
                _state.update { it.copy(isLoading = false, signInError = "Error al subir la imagen") }
            }
        }
    }

    fun saveUserAddress(address: String, neighborhood: String, city: String) {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                val data = hashMapOf(
                    "address" to address,
                    "neighborhood" to neighborhood,
                    "city" to city
                )
                db.collection("users").document(userId).set(data, com.google.firebase.firestore.SetOptions.merge()).await()
                _state.update { it.copy(
                    isLoading = false,
                    userAddress = address,
                    userNeighborhood = neighborhood,
                    userCity = city,
                    pendingNotification = "Dirección guardada correctamente"
                ) }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, pendingNotification = "Error al guardar dirección") }
            }
        }
    }

    private fun fetchFavorites(userId: String) {
        viewModelScope.launch {
            try {
                val doc = db.collection("users").document(userId).collection("favorites").document("list").get().await()
                val list = doc.get("ids") as? List<String> ?: emptyList()
                _state.update { it.copy(favoriteStoreIds = list) }
            } catch (e: Exception) { }
        }
    }

    fun toggleFavorite(storeId: String) {
        val userId = _state.value.userData?.userId ?: return
        val currentFavs = _state.value.favoriteStoreIds.toMutableList()
        
        if (currentFavs.contains(storeId)) {
            currentFavs.remove(storeId)
        } else {
            currentFavs.add(storeId)
        }

        _state.update { it.copy(favoriteStoreIds = currentFavs) }

        viewModelScope.launch {
            try {
                db.collection("users").document(userId).collection("favorites").document("list")
                    .set(hashMapOf("ids" to currentFavs)).await()
            } catch (e: Exception) { }
        }
    }

    fun rateStore(storeId: String, isLike: Boolean) {
        viewModelScope.launch {
            try {
                val field = if (isLike) "likes" else "dislikes"
                db.collection("stores").document(storeId)
                    .update(field, com.google.firebase.firestore.FieldValue.increment(1)).await()
                fetchStores() // Refresh to see new rating
                _state.update { it.copy(pendingNotification = "¡Gracias por calificar!") }
            } catch (e: Exception) { }
        }
    }

    fun markHomeTourAsCompleted() {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(hasCompletedHomeTour = true) }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId).set(hashMapOf("hasCompletedHomeTour" to true), com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (e: Exception) { }
        }
    }

    fun markChatTourAsCompleted() {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(hasCompletedChatTour = true) }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId).set(hashMapOf("hasCompletedChatTour" to true), com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (e: Exception) { }
        }
    }

    fun markOrdersTourAsCompleted() {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(hasCompletedOrdersTour = true) }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId).set(hashMapOf("hasCompletedOrdersTour" to true), com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (e: Exception) { }
        }
    }

    fun markProfileTourAsCompleted() {
        val userId = _state.value.userData?.userId ?: return
        _state.update { it.copy(hasCompletedProfileTour = true) }
        viewModelScope.launch {
            try {
                db.collection("users").document(userId).set(hashMapOf("hasCompletedProfileTour" to true), com.google.firebase.firestore.SetOptions.merge()).await()
            } catch (e: Exception) { }
        }
    }

    private fun startBackgroundService() {
        val userId = _state.value.userData?.userId ?: return
        val role = _state.value.selectedRole.name
        val intent = Intent(getApplication(), com.xiuaelectronics.alwaysopen.service.OrderListenerService::class.java).apply {
            putExtra("USER_ID", userId)
            putExtra("ROLE", role)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            getApplication<Application>().startForegroundService(intent)
        } else {
            getApplication<Application>().startService(intent)
        }
    }

    private fun stopBackgroundService() {
        val intent = Intent(getApplication(), com.xiuaelectronics.alwaysopen.service.OrderListenerService::class.java)
        getApplication<Application>().stopService(intent)
    }

    fun wipeAllDataForTesting() {
        stopBackgroundService()
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                // Clear local DB
                localDb.productDao().clearAll()
                
                val userId = _state.value.userData?.userId
                if (userId != null) {
                    db.collection("users").document(userId).delete().await()
                    db.collection("stores").document(userId).delete().await()
                    // Delete products subcollection
                    val prods = db.collection("stores").document(userId).collection("products").get().await()
                    prods.documents.forEach { it.reference.delete().await() }
                }
                
                _state.value = SignInState().copy(pendingNotification = "¡Todo limpio! Ya puedes crear tu tienda de cero. 🎉")
                fetchStores()
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Wipe failed: ${e.message}")
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}

data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val quantity: Int = 0,
    val price: Double = 0.0
)

data class Order(
    val id: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val storeId: String = "",
    val items: List<OrderItem> = emptyList(),
    val total: Double = 0.0,
    val paymentMethod: String = "",
    val status: String = "PENDING",
    val securityCode: String = "",
    val codeGeneratedAt: Long = 0L,
    val createdAt: Long = 0L
)

data class Message(
    val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val text: String = "",
    val isRead: Boolean = true,
    val timestamp: Long = 0L
)

data class CartItem(
    val product: Product,
    val quantity: Int
)

data class SignInState(
    val isSignInSuccessful: Boolean = false,
    val signInError: String? = null,
    val userData: UserData? = null,
    val selectedRole: UserRole = UserRole.UNDEFINED,
    val isLoading: Boolean = false,
    val isRoleSaved: Boolean = false,
    val isStoreCreated: Boolean = false,
    val stores: List<com.xiuaelectronics.alwaysopen.ui.client.Store> = emptyList(),
    val currentStore: com.xiuaelectronics.alwaysopen.ui.client.Store? = null,
    val products: List<Product> = emptyList(),
    val cart: Map<String, CartItem> = emptyMap(),
    val messages: List<Message> = emptyList(),
    val orders: List<Order> = emptyList(),
    val isUploading: Boolean = false,
    val storeName: String = "",
    val storeCategory: String = "",
    val storePhone: String = "",
    val storeAddress: String = "",
    val storeCity: String = "Bogotá",
    val storeDescription: String = "",
    val storeIsAlwaysOpen: Boolean = false,
    val storeLogoUrl: String? = null,
    val pendingNotification: String? = null,
    val userAddress: String = "",
    val userNeighborhood: String = "",
    val userCity: String = "",
    val favoriteStoreIds: List<String> = emptyList(),
    val isTermsAccepted: Boolean = false,
    val allGlobalProducts: List<Product> = emptyList(),
    val hasCompletedHomeTour: Boolean = false,
    val hasCompletedChatTour: Boolean = false,
    val hasCompletedOrdersTour: Boolean = false,
    val hasCompletedProfileTour: Boolean = false
)

