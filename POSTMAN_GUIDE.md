# OAuth2 Security Demo - Postman Collection Guide

## 📦 Colección Postman

La colección `OAuth2-Security-Demo.postman_collection.json` contiene **13 requests** para probar todos los aspectos de seguridad de la implementación OAuth2.

## 🚀 Configuración Inicial

### 1. Importar la Colección

1. Abre Postman
2. Click en **Import**
3. Selecciona el archivo `OAuth2-Security-Demo.postman_collection.json`
4. La colección aparecerá en tu sidebar

### 2. Configurar OAuth2 con GitHub (Recomendado)

> 💡 **Recomendación:** Usa GitHub OAuth2 ya que es más simple y no requiere habilitar APIs adicionales.

#### Configuración de GitHub OAuth2

1. Ve a [GitHub Developer Settings](https://github.com/settings/developers)
2. Click en **New OAuth App**
3. Configura:
   - **Application name:** `OAuth2 Security Demo`
   - **Homepage URL:** `http://localhost:8080`
   - **Authorization callback URL:** `http://localhost:8080/login/oauth2/code/github`
4. Click en **Register application**
5. Copia el **Client ID**
6. Click en **Generate a new client secret** y cópialo

#### (Opcional) Google OAuth2

<details>
<summary>Click para ver instrucciones de Google OAuth2</summary>

1. Ve a [Google Cloud Console](https://console.cloud.google.com/)
2. Crea un nuevo proyecto o selecciona uno existente
3. Habilita la API de Google+ 
4. Ve a **Credentials** → **Create Credentials** → **OAuth 2.0 Client ID**
5. Configura:
   - Application type: **Web application**
   - Authorized redirect URIs: `http://localhost:8080/login/oauth2/code/google`
6. Copia el **Client ID** y **Client Secret**

</details>

### 3. Configurar Variables de Entorno

Configura las credenciales usando variables de entorno (recomendado para seguridad):

```powershell
# Windows PowerShell
$env:GITHUB_CLIENT_ID="tu-github-client-id"
$env:GITHUB_CLIENT_SECRET="tu-github-client-secret"
$env:JWT_SECRET="tu-secreto-de-256-bits-cambia-esto-en-produccion"

# Opcional: Si también usas Google
$env:GOOGLE_CLIENT_ID="tu-google-client-id"
$env:GOOGLE_CLIENT_SECRET="tu-google-client-secret"
```

Las variables de entorno ya están configuradas en `application.yml` con valores por defecto que las leen automáticamente.

### 4. Iniciar Redis (Requerido para Sesiones)

```powershell
# Opción 1: Docker
docker run -d -p 6379:6379 redis:latest

# Opción 2: Redis local
# Descarga Redis para Windows desde: https://github.com/microsoftarchive/redis/releases
redis-server
```

### 5. Iniciar la Aplicación

```powershell
mvn spring-boot:run
```

La aplicación estará disponible en: `http://localhost:8080`

## 📋 Flujo de Pruebas

### Fase 1: Verificación Básica (Sin Autenticación)

#### Request 1: Home Page
- **Método:** GET
- **URL:** `http://localhost:8080/`
- **Propósito:** Verificar que la aplicación está corriendo
- **Resultado Esperado:** 200 OK con página de inicio

#### Request 2: Login Page
- **Método:** GET
- **URL:** `http://localhost:8080/login`
- **Propósito:** Obtener CSRF token y Session ID
- **Resultado Esperado:** 200 OK, cookies XSRF-TOKEN y JSESSIONID

#### Request 3: Get Security Info (Protected)
- **Método:** GET
- **URL:** `http://localhost:8080/api/security-info`
- **Propósito:** Verificar que endpoints protegidos requieren autenticación
- **Resultado Esperado:** 401 Unauthorized o 302 Redirect a /login

### Fase 2: Autenticación OAuth2 (Manual)

#### Request 5: OAuth2 Authorization con GitHub (Recomendado)

> 💡 **Usa GitHub** - Es más simple y rápido de configurar

**Pasos:**

1. **Copia la URL del Request 5 (GitHub):**
   ```
   http://localhost:8080/oauth2/authorization/github
   ```

2. **Pega en tu navegador** y presiona Enter

3. **Completa el flujo OAuth2:**
   - Inicia sesión con tu cuenta de GitHub (si no lo has hecho)
   - Click en **Authorize** para autorizar la aplicación
   - Serás redirigido automáticamente a `/dashboard`

4. **Extrae las cookies:**
   - Abre DevTools (F12 o Ctrl+Shift+I)
   - Ve a **Application** → **Cookies** → `http://localhost:8080`
   - Copia los valores de:
     - `JSESSIONID` (ejemplo: `A1B2C3D4E5F6...`)
     - `XSRF-TOKEN` (ejemplo: `abc123-def456...`)

5. **Actualiza las variables de la colección en Postman:**
   - Click derecho en la colección → **Edit**
   - Ve a **Variables**
   - Actualiza:
     - `sessionId` = valor de JSESSIONID
     - `csrfToken` = valor de XSRF-TOKEN
   - Click **Save**

#### (Alternativa) Request 4: OAuth2 con Google

Si prefieres usar Google, sigue los mismos pasos pero con la URL:
```
http://localhost:8080/oauth2/authorization/google
```

### Fase 3: Pruebas Autenticadas

#### Request 6: Dashboard (After Login)
- **Método:** GET
- **URL:** `http://localhost:8080/dashboard`
- **Headers:** Cookie con JSESSIONID
- **Propósito:** Verificar acceso al dashboard
- **Resultado Esperado:** 200 OK con información del usuario

#### Request 7: Get Security Info (Authenticated)
- **Método:** GET
- **URL:** `http://localhost:8080/api/security-info`
- **Headers:** Cookie + CSRF token
- **Propósito:** Obtener información de seguridad de la sesión
- **Resultado Esperado:** JSON con sessionId, userId, deviceInfo, tokenInfo

**Ejemplo de Respuesta:**
```json
{
  "sessionId": "A1B2C3D4E5F6...",
  "userId": "user@example.com",
  "provider": "google",
  "deviceInfo": {
    "ipAddress": "127.0.0.1",
    "browserName": "Chrome",
    "operatingSystem": "Windows",
    "deviceType": "Desktop"
  },
  "tokenInfo": {
    "tokenId": "abc-123-def-456",
    "createdAt": "2025-11-29T15:30:00",
    "expiresAt": "2025-11-29T16:30:00",
    "usageCount": 5
  }
}
```

### Fase 4: Pruebas de Seguridad

#### Request 8: Test CSRF Protection (Without Token)
- **Método:** POST
- **URL:** `http://localhost:8080/api/test`
- **Headers:** Solo Cookie (SIN X-XSRF-TOKEN)
- **Propósito:** Verificar que CSRF protection bloquea requests sin token
- **Resultado Esperado:** ❌ 403 Forbidden

**✅ Si obtienes 403, la protección CSRF está funcionando correctamente**

#### Request 9: Test CSRF Protection (With Token)
- **Método:** POST
- **URL:** `http://localhost:8080/api/test`
- **Headers:** Cookie + X-XSRF-TOKEN
- **Propósito:** Verificar que requests con token válido son aceptados
- **Resultado Esperado:** ✅ 200 OK o 404 (si el endpoint no existe)

#### Request 10: Test Device Validation (Different User-Agent)
- **Método:** GET
- **URL:** `http://localhost:8080/api/security-info`
- **Headers:** 
  - Cookie con JSESSIONID
  - User-Agent modificado (simulando iPhone)
  - X-XSRF-TOKEN
- **Propósito:** Probar validación de metadatos del dispositivo
- **Resultado Esperado:** 
  - **Strict Mode:** ❌ 401/403 (dispositivo diferente detectado)
  - **Lenient Mode:** ✅ 200 OK (si la similitud es > 50%)

#### Request 11: Test Session Hijacking (Different Session)
- **Método:** GET
- **URL:** `http://localhost:8080/api/security-info`
- **Headers:** 
  - Cookie con JSESSIONID **INVÁLIDO**
  - X-XSRF-TOKEN válido
- **Propósito:** Probar protección contra session hijacking
- **Resultado Esperado:** ❌ 401/403 (sesión inválida)

**✅ Si obtienes 401/403, la vinculación de sesión está funcionando**

#### Request 12: Revoke Token
- **Método:** POST
- **URL:** `http://localhost:8080/api/revoke-token`
- **Headers:** Cookie + CSRF token
- **Propósito:** Revocar el token actual
- **Resultado Esperado:** 200 OK con mensaje de confirmación

#### Request 13: Logout
- **Método:** POST
- **URL:** `http://localhost:8080/logout`
- **Headers:** Cookie + CSRF token
- **Propósito:** Cerrar sesión e invalidar todas las cookies
- **Resultado Esperado:** 302 Redirect a `/`

## 🔍 Interpretación de Resultados

### ✅ Pruebas Exitosas

| Request | Código Esperado | Significado |
|---------|----------------|-------------|
| Home Page | 200 | Aplicación funcionando |
| Login Page | 200 | CSRF token generado |
| Protected (sin auth) | 401/302 | Protección funcionando |
| Dashboard (con auth) | 200 | Autenticación exitosa |
| Security Info | 200 | Token válido |
| CSRF sin token | 403 | CSRF protection activa |
| CSRF con token | 200/404 | Token validado |
| Session hijacking | 401/403 | Session binding activo |
| Logout | 302 | Sesión invalidada |

### ❌ Problemas Comunes

#### Error: "Connection refused"
- **Causa:** La aplicación no está corriendo
- **Solución:** Ejecuta `mvn spring-boot:run`

#### Error: "Redis connection failed"
- **Causa:** Redis no está corriendo
- **Solución:** Inicia Redis con Docker o localmente

#### Error: "Invalid OAuth2 credentials"
- **Causa:** Client ID/Secret incorrectos
- **Solución:** Verifica las credenciales en `application.yml`

#### Error: "CSRF token mismatch"
- **Causa:** Token expirado o incorrecto
- **Solución:** Ejecuta Request 2 nuevamente para obtener un nuevo token

#### Error: "Session expired"
- **Causa:** La sesión ha expirado (timeout: 30 minutos)
- **Solución:** Realiza el login OAuth2 nuevamente

## 🎯 Escenarios de Prueba Avanzados

### Escenario 1: Token Theft Detection

1. Login con Google/GitHub (Request 4/5)
2. Obtén security info (Request 7) - ✅ Funciona
3. Cambia el User-Agent a un dispositivo completamente diferente (Request 10)
4. Resultado esperado: ❌ Request bloqueado si `strict-mode: true`

### Escenario 2: Concurrent Session Prevention

1. Login en navegador A
2. Login en navegador B con la misma cuenta
3. Intenta usar el token del navegador A
4. Resultado esperado: ❌ Token del navegador A revocado (max-concurrent-sessions: 1)

### Escenario 3: CSRF Attack Simulation

1. Login normalmente
2. Intenta hacer POST sin CSRF token (Request 8)
3. Resultado esperado: ❌ 403 Forbidden
4. Agrega CSRF token (Request 9)
5. Resultado esperado: ✅ Request aceptado

## 📊 Variables de Colección

La colección usa las siguientes variables:

| Variable | Descripción | Ejemplo |
|----------|-------------|---------|
| `baseUrl` | URL base de la aplicación | `http://localhost:8080` |
| `csrfToken` | Token CSRF actual | `abc123...` |
| `sessionId` | ID de sesión actual | `JSESSIONID=xyz789...` |
| `accessToken` | Token de acceso OAuth2 | (auto-extraído) |

## 🔧 Configuración de Seguridad

Puedes ajustar el comportamiento de seguridad en `application.yml`:

```yaml
security:
  device:
    validation:
      enabled: true
      strict-mode: true  # false = modo leniente
      ip-validation: true
      user-agent-validation: true
      
  theft-detection:
    enabled: true
    max-concurrent-sessions: 1
    suspicious-activity-threshold: 3
```

## 📝 Notas Importantes

1. **Redis es obligatorio** para el almacenamiento de sesiones
2. **Las cookies son HttpOnly** para prevenir XSS
3. **CSRF tokens** se regeneran en cada sesión
4. **Device fingerprints** se validan en cada request
5. **Tokens expirados** se limpian automáticamente cada hora

## 🎓 Aprendizajes Clave

Esta implementación demuestra:

- ✅ **OAuth2 Client Flow** con múltiples providers
- ✅ **CSRF Protection** con Double Submit Cookie pattern
- ✅ **Session Binding** para prevenir token theft
- ✅ **Device Metadata Validation** para detectar hijacking
- ✅ **Token Rotation** en refresh
- ✅ **Automatic Token Cleanup** de tokens expirados

---

**¿Necesitas ayuda?** Revisa los logs de la aplicación en la consola donde ejecutaste `mvn spring-boot:run`
