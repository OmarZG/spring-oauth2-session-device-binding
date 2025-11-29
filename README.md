# OAuth2 Security - Spring Boot Demo

Implementación completa de OAuth2 con protección CSRF, vinculación de sesión y validación de dispositivos.

## 🔐 Características de Seguridad

- ✅ **CSRF Protection** - Double Submit Cookie pattern
- ✅ **Session Binding** - Tokens vinculados a sesiones específicas
- ✅ **Device Validation** - Validación de User-Agent, IP y fingerprint
- ✅ **Token Theft Prevention** - Detección de robo de tokens
- ✅ **Refresh Token Rotation** - Rotación segura de tokens

## 🚀 Quick Start (5 minutos)

### 1. Crear OAuth App en GitHub

1. Ve a https://github.com/settings/developers
2. Click **"New OAuth App"**
3. Configura:
   - **Application name:** `OAuth2 Security Demo`
   - **Homepage URL:** `http://localhost:8080`
   - **Callback URL:** `http://localhost:8080/login/oauth2/code/github`
4. Copia el **Client ID** y **Client Secret**

### 2. Configurar Variables de Entorno

```powershell
# Windows PowerShell
$env:GITHUB_CLIENT_ID="tu-client-id"
$env:GITHUB_CLIENT_SECRET="tu-client-secret"
```

### 3. Iniciar Redis y la Aplicación

```powershell
# Iniciar Redis
docker-compose up -d

# Compilar y ejecutar
mvn spring-boot:run
```

### 4. Probar

1. Abre: http://localhost:8080
2. Click **"Get Started"**
3. Login con GitHub
4. ¡Listo! Verás el dashboard con tu información

## 📦 Estructura del Proyecto

```
oauth2-security/
├── src/main/java/com/example/oauth2security/
│   ├── config/              # Configuración de seguridad
│   ├── controller/          # Endpoints REST
│   ├── model/              # Modelos de dominio
│   └── security/           # Componentes de seguridad
│       ├── filter/         # Filtros personalizados
│       └── service/        # Servicios de seguridad
├── src/main/resources/
│   ├── application.yml     # Configuración de la app
│   └── templates/          # Plantillas HTML
├── docker-compose.yml      # Redis para sesiones
├── pom.xml                # Dependencias Maven
└── OAuth2-Security-Demo.postman_collection.json
```

## 🧪 Probar con Postman

### Importar Colección

1. Importa: `OAuth2-Security-Demo.postman_collection.json`
2. La colección incluye 13 requests de prueba

### Flujo de Pruebas

**Fase 1: Verificación Básica**
- Request 1: Home Page
- Request 2: Login Page (extrae CSRF token)
- Request 3: Endpoint protegido (debe fallar sin auth)

**Fase 2: Autenticación OAuth2**
- Request 5: GitHub OAuth2 (manual en navegador)
  1. Copia URL: `http://localhost:8080/oauth2/authorization/github`
  2. Pega en navegador y autoriza
  3. Abre DevTools → Application → Cookies
  4. Copia `JSESSIONID` y `XSRF-TOKEN`
  5. Actualiza variables en Postman

**Fase 3: Pruebas de Seguridad**
- Request 7: Get Security Info (debe funcionar)
- Request 8: Test CSRF sin token (debe fallar con 403)
- Request 9: Test CSRF con token (debe funcionar)
- Request 10: Test Device Validation (cambiar User-Agent)
- Request 11: Test Session Hijacking (sesión inválida)

## 🔧 Configuración Avanzada

### Modo Estricto de Validación

En `application.yml`:

```yaml
security:
  device:
    validation:
      strict-mode: true  # false = modo leniente
      ip-validation: true
      user-agent-validation: true
```

### Sesiones Concurrentes

```yaml
security:
  theft-detection:
    max-concurrent-sessions: 1  # Solo 1 sesión por usuario
```

### Producción (HTTPS)

```yaml
server:
  servlet:
    session:
      cookie:
        secure: true  # Requiere HTTPS
        same-site: strict
```

## 📊 Endpoints Disponibles

| Endpoint | Método | Descripción | Auth |
|----------|--------|-------------|------|
| `/` | GET | Página de inicio | No |
| `/login` | GET | Página de login | No |
| `/dashboard` | GET | Dashboard del usuario | Sí |
| `/api/security-info` | GET | Info de seguridad | Sí |
| `/api/revoke-token` | POST | Revocar token | Sí |
| `/logout` | POST | Cerrar sesión | Sí |

## 🛑 Detener Todo

```powershell
# Detener aplicación: Ctrl+C

# Detener Redis
docker-compose down

# Detener y eliminar datos
docker-compose down -v
```

## ❓ Troubleshooting

### Error: "Connection refused to Redis"
```powershell
docker ps  # Verifica que Redis está corriendo
docker-compose up -d  # Inicia Redis si no está
```

### Error: "Invalid OAuth2 credentials"
```powershell
# Verifica variables de entorno
echo $env:GITHUB_CLIENT_ID
echo $env:GITHUB_CLIENT_SECRET
```

### Error: "Port 8080 already in use"
```powershell
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

## 🎯 Cómo Funciona

### 1. CSRF Protection
- Genera token CSRF en cada sesión
- Valida token en requests POST/PUT/DELETE
- Usa Double Submit Cookie pattern

### 2. Session Binding
- Vincula OAuth2 tokens al Session ID
- Previene reutilización de tokens
- Revoca tokens al invalidar sesión

### 3. Device Validation
- Captura fingerprint del dispositivo
- Valida User-Agent, IP, y device ID
- Detecta uso sospechoso desde otros dispositivos

### 4. Token Theft Detection
- Monitorea patrones de uso
- Detecta uso concurrente desde diferentes ubicaciones
- Revoca automáticamente en actividad sospechosa

## 📚 Stack Tecnológico

- **Spring Boot 3.2.12**
- **Spring Security 6.x**
- **Spring Session + Redis**
- **OAuth2 Client**
- **Thymeleaf**
- **Lombok**
- **JWT (jjwt 0.12.3)**

## 🔒 Mejores Prácticas Implementadas

- ✅ Variables de entorno para credenciales
- ✅ Cookies HttpOnly y SameSite
- ✅ CSRF protection habilitado
- ✅ Session fixation protection
- ✅ Secure headers (CSP, X-Frame-Options)
- ✅ Token expiration y rotación
- ✅ Device fingerprinting
- ✅ Audit logging

---

**Desarrollado con Spring Boot 3.2.12 | Java 21**
