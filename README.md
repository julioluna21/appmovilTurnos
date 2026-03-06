# 📋 Regency Turnos - App Móvil

App Android para el control de asistencia del personal de Regency Services mediante reconocimiento facial y registro de entrada/salida con geolocalización.

---

## 📝 Descripción del proyecto

Regency Turnos es una aplicación móvil desarrollada en Android (Java) que permite:
- Autenticar usuarios mediante usuario y contraseña
- Enrolar personal capturando su rostro con la cámara frontal
- Registrar entrada y salida del personal mediante reconocimiento facial
- Obtener la ubicación GPS en el momento del registro
- Consultar el turno asignado para el día

La app se comunica con una API REST desarrollada en Django, protegida con tokens JWT.

---

## ✅ Requisitos

### Dispositivo
- Android 8.0 (API 26) o superior
- Cámara frontal
- GPS / Ubicación activada
- Conexión a internet (WiFi o datos móviles)

### Desarrollo
- Android Studio Hedgehog o superior
- JDK 11 o superior
- Gradle 8+

### Dependencias principales
```gradle
// Cámara
implementation 'androidx.camera:camera-core:1.3.0'
implementation 'androidx.camera:camera-camera2:1.3.0'
implementation 'androidx.camera:camera-lifecycle:1.3.0'
implementation 'androidx.camera:camera-view:1.3.0'

// ML Kit - Detección de rostros
implementation 'com.google.mlkit:face-detection:16.1.5'

// TensorFlow Lite - Reconocimiento facial
implementation 'org.tensorflow:tensorflow-lite:2.13.0'

// Ubicación GPS
implementation 'com.google.android.gms:play-services-location:21.3.0'

// HTTP
implementation 'com.squareup.okhttp3:okhttp:4.11.0'
```

### Instalación
1. Clona el repositorio:
```bash
git clone https://github.com/julioluna21/apiturnos.git
```
2. Abre el proyecto en Android Studio
3. Sincroniza Gradle
4. Actualiza la URL de la API en `login.java` y `MainActivity.java`:
```java
private static final String BASE_URL = "http://IP_DEL_SERVIDOR:8005/api/";
```
5. Ejecuta en un dispositivo físico o emulador con cámara

---

## ⚙️ Funcionalidades

### 🔐 Login
- Autenticación con usuario y contraseña
- Token JWT almacenado en SharedPreferences
- Redirección automática si el token es válido
- Cierre de sesión automático al expirar el token (8 horas)

### 👤 Enrolamiento de personal
- Captura 4 fotos del rostro del empleado
- Genera embeddings faciales con modelo FaceNet (TFLite)
- Almacena los datos en base de datos local SQLite
- Validación para evitar duplicados por cédula

### 📋 Marcación de asistencia
- Reconocimiento facial en tiempo real con cámara frontal
- Guía visual con óvalo para posicionar el rostro
- Obtención automática de coordenadas GPS
- Registro de entrada y salida en el servidor
- Validaciones:
  - No permite doble entrada el mismo día
  - No permite salida sin entrada previa
  - Detecta jornada ya completada

### 📅 Consulta de turno
- Consulta el turno asignado para el día actual
- Muestra hora de inicio, hora final y total de horas

---

## 🗂️ Estructura del proyecto

```
app/
├── src/main/
│   ├── java/com/example/myapplication/
│   │   ├── login.java                  # Pantalla de autenticación
│   │   ├── menuGenral.java             # Menú principal
│   │   ├── MainActivity.java           # Cámara, enrolamiento y marcación
│   │   ├── DatabaseHelper.java         # Base de datos SQLite local
│   │   ├── Funsiones.java              # Utilidades (embeddings, distancias)
│   │   └── FaceGuideOverlay.java       # Overlay del óvalo facial
│   ├── res/
│   │   ├── drawable/                   # Recursos visuales y selectores
│   │   ├── layout/                     # Layouts de las pantallas
│   │   ├── values/                     # Strings, colores, temas
│   │   └── xml/
│   │       ├── network_security_config.xml  # Configuración de red HTTP
│   │       └── backup_rules.xml
│   └── assets/
│       └── facenet.tflite              # Modelo de reconocimiento facial
└── AndroidManifest.xml
```

---

## 🔒 Permisos requeridos

```xml
<uses-permission android:name="android.permission.CAMERA"/>
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION"/>
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION"/>
```

---

## 🌐 API REST

La app consume una API REST desarrollada en Django. Repositorio:
👉 [https://github.com/julioluna21/apiturnos](https://github.com/julioluna21/apiturnos)

### Endpoints utilizados
| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/login/` | Autenticación |
| GET | `/api/turno/<documento>/` | Consultar turno del día |
| POST | `/api/entrada/` | Registrar entrada |
| POST | `/api/salida/` | Registrar salida |

---

## 👨‍💻 Desarrollado por
**Julio Luna** — Regency Services de Colombia S.A.S
