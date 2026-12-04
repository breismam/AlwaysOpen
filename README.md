# AlwaysOpen Bogotá 🇨🇴

AlwaysOpen es una plataforma de e-commerce multi-rol diseñada específicamente para fortalecer el comercio local en Bogotá. Conecta a tenderos y clientes de barrio mediante un sistema de alta confianza, entregas seguras y una experiencia de usuario humanizada.

## 📱 Capturas

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/login.png" width="240" alt="Inicio de sesión"/><br/><sub>Inicio de sesión con Google</sub></td>
    <td align="center"><img src="docs/screenshots/tienda.png" width="240" alt="Panel de tienda"/><br/><sub>Panel del vendedor: inventario y pedidos</sub></td>
    <td align="center"><img src="docs/screenshots/perfil.png" width="240" alt="Perfil de la tienda"/><br/><sub>Perfil de la tienda</sub></td>
  </tr>
</table>

## 🚀 Características Principales

### 📸 Sistema de Imágenes Blindado (Base64)
A diferencia de las aplicaciones convencionales que dependen de servidores de archivos externos, AlwaysOpen utiliza un motor de **Imagen como Texto**. Las fotos se comprimen y convierten a Base64, guardándose directamente en la base de datos de Firestore.
- **Beneficio**: Adiós a los errores de "Archivo no encontrado" (404) y carga instantánea de productos.

### 🛡️ Seguridad Estilo "Rappi"
- **Código de Verificación**: Al aceptar un pedido, el vendedor genera un código único de 6 dígitos.
- **Confirmación Final**: La transacción solo se cierra cuando el cliente pulsa "He recibido mi pedido", garantizando que el dinero y el producto cambiaron de manos de forma segura.

### ⭐ Sistema de Reputación "Bono de Confianza"
- Todas las tiendas nuevas inician con **5.0 estrellas**.
- Algoritmo sensible: La calidad es prioridad. Un solo voto negativo impacta significativamente la calificación para mantener un estándar alto en la comunidad.

### 💬 Chat Humanizado
- Mensajería en tiempo real con respuestas automáticas en lenguaje natural (uso de emojis y frases amigables) para mejorar la cercanía entre vecino y tendero.

## 🛠️ Tecnologías Utilizadas

- **Lenguaje**: Kotlin
- **Interfaz**: Jetpack Compose (UI Moderna y Declarativa)
- **Base de Datos**: 
  - **Firebase Firestore**: Sincronización en la nube en tiempo real.
  - **Room Database**: Almacenamiento local para persistencia de mensajes y pedidos en el celular.
- **Autenticación**: Google Sign-In para acceso rápido y seguro.
- **Arquitectura**: MVVM (Model-View-ViewModel).

## ⚖️ Blindaje Legal
La plataforma opera bajo el modelo de **Portal de Contacto** (Directorio Tecnológico):
- AlwaysOpen **no procesa pagos** ni retiene dinero.
- Se deslinda de responsabilidad por transacciones privadas, robos o estafas.
- Aceptación obligatoria de términos antes del registro.

## 🏗️ Estructura del Proyecto
- `ui/auth`: Gestión de Login, Roles y Aceptación Legal.
- `ui/seller`: Panel de Inventario (límite de 35 productos) y gestión de pedidos.
- `ui/client`: Home de exploración, Carrito multitienda e historial.
- `util/ImageUtils`: Motor de compresión y procesamiento gráfico.

---
**Desarrollado por Xiua Electronics S.A.S**  
*Por Breismam Alfonso Rueda Diaz*  
[www.xiuaelectronics.com](https://www.xiuaelectronics.com)
