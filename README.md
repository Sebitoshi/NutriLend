# 🥗 NutriLens API

NutriLens es una plataforma avanzada de gestión nutricional impulsada por Inteligencia Artificial. Permite a los usuarios realizar un seguimiento detallado de su ingesta de alimentos mediante análisis de imágenes y audio, recibir recomendaciones personalizadas y gestionar su perfil nutricional de manera eficiente.

---

## ✨ Características Principales
- **🤖 Análisis de Comidas con IA**: Sube fotos o audios de tus comidas para obtener un desglose nutricional automático (calorías, proteínas, carbohidratos, grasas).
- **🥘 Generación de Recetas**: Obtén sugerencias de recetas personalizadas basadas en tus objetivos y preferencias.
- **📈 Seguimiento Nutricional**: Historial completo de consumos y progreso diario hacia tus metas calóricas.
- **💬 Asistente Nutricional**: Chat integrado con IA para resolver dudas sobre alimentación y salud.
- **🔐 Seguridad y Autenticación**: Soporte para autenticación tradicional y Google OAuth2.

---

## 🛠️ Tecnologías Usadas
- **Backend**: Java 21, Spring Boot 4.2.0
- **Seguridad**: Spring Security, JWT (JSON Web Tokens)
- **Base de Datos**: MySQL (Relacional), MongoDB (Conversaciones)
- **IA**: Google Gemini AI (Análisis y Chat)
- **Multimedia**: Cloudinary (Almacenamiento de imágenes)
- **Documentación**: SpringDoc OpenAPI (Swagger)

---

## 🔐 Endpoints de Autenticación (`/auth`)
Para la mayoría de los endpoints, se requiere un header `Authorization: Bearer <TOKEN>`.

### Registro de Usuario
**POST** `/auth/register`
*Crea una nueva cuenta y perfil nutricional.*

### Inicio de Sesión
**POST** `/auth/login`
*Retorna `accessToken` y `refreshToken`.*

### Login con Google
**POST** `/auth/google`

Envía `{"idToken":"<token de identidad emitido por Google>"}`. El token debe estar emitido para el cliente configurado en `GOOGLE_CLIENT_ID`. [Verificación del token de Google en el servidor](https://developers.google.com/identity/sign-in/android/backend-auth).

---

## 👤 Usuario (`/api/users`)
- **GET** `/api/users/profile`: Obtener perfil actual.
- **PUT** `/api/users/profile`: Actualizar datos físicos y metas.

---

## 🥗 Comidas y Análisis (`/api/meals`)
- **POST** `/api/meals/analyze`: Subir imagen/audio para análisis con IA.
- **GET** `/api/meals/history`: Historial de comidas analizadas.
- **GET** `/api/meals/summary`: Resumen nutricional del día.

---

## 🍲 Recetas y Chat
- **GET** `/api/recipes`: Sugerencias de recetas según el tipo (Desayuno, Almuerzo, etc.).
- **GET** `/api/chat/history/{conversationId}`: Recuperar mensajes de una conversación.
- **POST** `/api/chat/history`: Guardar mensajes nuevos en el historial.

---

## ⚙️ Desarrollo local

Con Java 21 y Docker Compose, copia `.env.example` a `.env`, genera un valor independiente para cada contraseña y para `JWT_SECRET` con `openssl rand -hex 32`, y configura tus credenciales de Cloudinary y del proveedor de IA. Usa un valor hexadecimal para `MONGO_APP_PASSWORD`, que se incluye en la URI de MongoDB.

Ejecuta `docker compose up --build -d`. La API escucha en `http://localhost:8080`. Para usar Swagger localmente, configura `API_DOCS_ENABLED=true` y abre `/swagger-ui/index.html`. Si tu cliente web usa otro origen, configura su origen completo en `CORS_ALLOWED_ORIGINS`. Los orígenes se separan por comas.

Si ejecutas el backend directamente con `./mvnw spring-boot:run`, exporta las variables de aplicación en tu entorno, incluidas `MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASSWORD` y `MONGODB_URI`.

## Actualización de una instalación existente

- Cambia `JWT_SECRET` por un valor aleatorio nuevo y pide a los usuarios que vuelvan a iniciar sesión. La API requiere un token de acceso emitido por esta versión. Actualiza el cliente de Google para enviar `idToken` y revisa las cuentas de Google creadas antes de la corrección.
- Si usaste las contraseñas antiguas de Docker Compose, cámbialas en MySQL y MongoDB. Los valores de inicialización de `.env` se aplican a volúmenes nuevos. Para reutilizar volúmenes de MongoDB, crea el usuario `nutriuser` con el rol `readWrite` en la base `nutrilens`. Haz una copia de seguridad antes de actualizar de MySQL 8.0 a 8.4.
- Las fotos y los audios se guardan en Cloudinary y pueden abrirse con su URL. La entrega autenticada requiere cambios en el almacenamiento y en los clientes que muestran esos archivos.
