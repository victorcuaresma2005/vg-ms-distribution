# MS-ORGANIZATIONS - Integración con MS-USERS

## Resumen de la Adaptación

Este microservicio de organizaciones ha sido completamente adaptado para operar como un **sistema público sin autenticación** que consume servicios del microservicio MS-USERS hospedado en `https://lab.vallegrande.edu.pe/jass/ms-users`. La integración permite:

1. **Crear administradores** a través del endpoint `/internal/organizations/{organizationId}/create-admin` (corregido)
2. **Validar usuarios** a través del endpoint `/internal/users/validate`
3. **Gestión completa de organizaciones, zonas y calles** sin restricciones de autenticación
4. **Monitoreo y observabilidad** via Actuator y Prometheus

## Endpoints Implementados

### **IMPORTANTE: ARQUITECTURA SIN AUTENTICACIÓN**

**TODOS los endpoints son públicos y no requieren autenticación**. El sistema ha sido configurado con `SecurityConfig` que permite acceso libre (`permitAll()`) a todas las rutas. No hay validación de JWT ni OAuth2.

### Super Admin Endpoints (`/api/management`)

#### 1. Crear Organización
```http
POST /api/management/organizations
Content-Type: application/json

{
  "organizationName": "Universidad Valle Grande",
  "organizationAddress": "Av. Unión 123, Lima",
  "organizationPhone": "+51987654321",
  "organizationEmail": "admin@vallegrande.edu.pe"
}
```
- **Descripción**: Endpoint público para crear organizaciones
- **Autorización**: PÚBlICO (Sin autenticación)
- **Body**: `OrganizationRequest`

#### 2. Listar Organizaciones
```http
GET /api/management/organizations
```
- **Descripción**: Lista todas las organizaciones del sistema
- **Autorización**: PÚBlICO (Sin autenticación)
- **Response**: `List<OrganizationResponse>`

#### 3. Ver Organización por ID
```http
GET /api/management/organizations/{id}
```
- **Descripción**: Obtiene detalles de una organización específica
- **Autorización**: PÚBlICO (Sin autenticación)
- **Parámetros**: `id` - ID de la organización

#### 4. Crear Administrador
```http
POST /api/management/organizations/{id}/admins
Content-Type: application/json

{
  "firstName": "Juan",
  "lastName": "Pérez",
  "documentType": "DNI",
  "documentNumber": "12345678",
  "email": "admin@organization.com",
  "phone": "+51987654321",
  "address": "Calle Principal 123",
  "roles": ["ADMIN"]
}
```
- **Descripción**: Crea un administrador para una organización usando MS-USERS
- **Autorización**: PÚBlICO (Sin autenticación)
- **Parámetros**: `id` - ID de la organización
- **Body**: `UserCreateRequest`
- **Integración**: Consume `MS-USERS:/internal/organizations/{organizationId}/create-admin`

#### 5. Estadísticas Generales
```http
GET /api/management/organizations/statistics
```
- **Descripción**: Obtiene estadísticas generales del sistema
- **Autorización**: PÚBlICO (Sin autenticación)
- **Response**: Objeto con `totalOrganizations` y `timestamp`

### Admin Endpoints (`/api/admin`)

#### 1. Gestionar Zonas
```http
# Crear zona
POST /api/admin/zones
Content-Type: application/json

{
  "zoneName": "Zona Residencial A",
  "zoneDescription": "Zona destinada a viviendas",
  "organizationId": "64f1a2b3c4d5e6f7g8h9i0j1"
}

# Listar todas las zonas
GET /api/admin/zones

# Obtener zona por ID
GET /api/admin/zones/{id}

# Actualizar zona
PUT /api/admin/zones/{id}

# Eliminar zona (soft delete)
DELETE /api/admin/zones/{id}

# Restaurar zona
PATCH /api/admin/zones/{id}/restore

# Obtener zonas por organización
GET /api/admin/zones/organization/{organizationId}
```

#### 2. Gestionar Calles
```http
# Crear calle
POST /api/admin/streets
Content-Type: application/json

{
  "streetName": "Av. Principal",
  "streetDescription": "Avenida principal del distrito",
  "zoneId": "64f1a2b3c4d5e6f7g8h9i0j2"
}

# Listar todas las calles
GET /api/admin/streets

# Obtener calle por ID
GET /api/admin/streets/{id}

# Actualizar calle
PUT /api/admin/streets/{id}

# Eliminar calle (soft delete)
DELETE /api/admin/streets/{id}

# Restaurar calle
PATCH /api/admin/streets/{id}/restore

# Obtener calles por zona
GET /api/admin/streets/zone/{zoneId}
```

#### 3. Ver Organización
```http
# Ver organización específica
GET /api/admin/organization/{organizationId}

# Resumen completo de organización con zonas y estadísticas
GET /api/admin/organization/{organizationId}/summary
```

**NOTA**: Todos los endpoints de admin son públicos y no requieren autenticación.

## Configuración

### Variables de Entorno

```bash
# MS-USERS Configuration (REQUERIDA)
MS_USERS_URL=https://lab.vallegrande.edu.pe/jass/ms-users

# Database Configuration
MONGO_USERNAME=sistemajass
MONGO_PASSWORD=ZC7O1Ok40SwkfEje
MONGO_DATABASE=JASS_DIGITAL

# OAuth2/Keycloak Configuration (Comentado pero disponible)
# KEYCLOAK_REALM=sistema-jass

# Application Configuration
NOMBRE_MICROSERVICIO=vg-ms-organizations
```

### Configuración en application.yml

```yaml
# Configuración de MS-USERS
microservices:
  users:
    name: ms-users
    base-url: ${MS_USERS_URL:https://lab.vallegrande.edu.pe/jass/ms-users}
    endpoints:
      create-admin: /internal/organizations/{organizationId}/create-admin
      validate: /internal/users/validate
    timeout: 10000

# Configuración del servidor
server:
  port: 8081
  servlet:
    context-path: /jass/ms-organizations
  forward-headers-strategy: framework

# Configuración de MongoDB
spring:
  data:
    mongodb:
      uri: mongodb+srv://${MONGO_USERNAME}:${MONGO_PASSWORD}@sistemajass.jn6cpoz.mongodb.net/${MONGO_DATABASE}?retryWrites=true&w=majority

# Configuración de CORS (Permitir todos los orígenes)
cors:
  allowed-origins: "*"
  allowed-methods: GET,POST,PUT,DELETE,PATCH,OPTIONS,HEAD
  allowed-headers: "*"
  allow-credentials: true
  max-age: 3600
```

## Componentes Clave

### 1. UserAuthClient
- **Ubicación**: [`infrastructure/adapter/out/UserAuthClient.java`](./src/main/java/pe/edu/vallegrande/vgmsorganizations/infrastructure/adapter/out/UserAuthClient.java)
- **Funciones**:
  - `createAdmin(CreateAdminRequest, String organizationId)`: Crea administradores en MS-USERS con el organizationId en la URL
  - `validateUser(ValidateUserRequest)`: Valida existencia de usuarios
  - `validateUserByEmail(String email)`: Valida por email
  - `validateUserById(String userId)`: Valida por ID
- **Características**:
  - **Retry Logic**: 3 reintentos con backoff exponencial
  - **Redirect Support**: `.followRedirect(true)` para manejar redirecciones HTTP → HTTPS
  - **Timeout**: 10 segundos configurables
  - **Manejo de Errores**: Mapeo automático de códigos HTTP a excepciones personalizadas

### 2. WebClientConfig
- **Ubicación**: [`application/config/WebClientConfig.java`](./src/main/java/pe/edu/vallegrande/vgmsorganizations/application/config/WebClientConfig.java)
- **Funciones**:
  - **Connection Pooling**: Máximo 50 conexiones, idle time 30s, lifetime 5min
  - **Timeout Configuration**: 10 segundos para conexión y respuesta
  - **Redirect Handling**: Manejo automático de redirecciones HTTPS
  - **Memory Management**: Buffer máximo de 1MB
  - **Headers por defecto**: Content-Type, Accept, User-Agent

### 3. SecurityConfig
- **Ubicación**: [`application/config/SecurityConfig.java`](./src/main/java/pe/edu/vallegrande/vgmsorganizations/application/config/SecurityConfig.java)
- **Configuración Actual**: **TODOS los endpoints son públicos**
- **Detalles**:
  ```java
  .authorizeExchange(exchanges -> exchanges
      .anyExchange().permitAll()) // SIN AUTENTICACIÓN
  ```
- **OAuth2 Comentado**: Las dependencias OAuth2 están comentadas en `pom.xml` para operación pública

### 4. DTOs Externos
- **CreateAdminRequest**: Estructura completa para crear administradores
  - Incluye: firstName, lastName, documentType, documentNumber, email, phone, address, organizationId, streetId, zoneId, roles
  - **Validaciones**: Email válido, campos obligatorios, longitudes mínimas/máximas
- **CreateAdminResponse**: Respuesta de creación con userId, status, timestamps
- **ValidateUserRequest/Response**: Para validación de usuarios existentes

### 5. Controllers

#### SuperAdminRest
- **Ubicación**: [`infrastructure/rest/superAdmin/SuperAdminRest.java`](./src/main/java/pe/edu/vallegrande/vgmsorganizations/infrastructure/rest/superAdmin/SuperAdminRest.java)
- **Endpoints**: Gestión completa de organizaciones y administradores
- **Características**: Manejo de errores con ResponseDto, logging detallado

#### AdminRest
- **Ubicación**: [`infrastructure/rest/admin/AdminRest.java`](./src/main/java/pe/edu/vallegrande/vgmsorganizations/infrastructure/rest/admin/AdminRest.java)
- **Endpoints**: Gestión de zonas, calles y visualización de organizaciones
- **Características**: CRUD completo con soft delete y restore

## Flujo de Trabajo

### Crear Administrador

1. **Cliente** hace `POST` a `/api/management/organizations/{id}/admins` (endpoint público)
2. **SuperAdminRest** recibe la petición sin validación de autenticación
3. **UserServiceImpl** procesa la solicitud:
   - Busca la primera zona de la organización (`zoneService.findByOrganizationId()`)
   - Busca la primera calle de esa zona (`streetService.findByZoneId()`)
   - Construye `CreateAdminRequest` con datos reales de zona/calle
   - Si no hay zonas/calles, usa "pending" como marcador
4. **UserAuthClient** consume `MS-USERS:/internal/organizations/{organizationId}/create-admin`
   - **URL Correcta**: El organizationId va en la URL, no en el body
   - **HTTPS Redirect**: WebClient maneja automáticamente redirecciones 308
   - **Retry**: 3 reintentos con backoff exponencial para fallos transitorios
5. **MS-USERS** crea el usuario administrador y retorna `CreateAdminResponse`
6. Se retorna la respuesta al cliente

### Validar Usuario

1. **Sistema interno** requiere validación de usuario
2. **UserAuthClient** consume `MS-USERS:/internal/users/validate`
3. **MS-USERS** verifica si el usuario existe en el sistema de autenticación
4. Se retorna `ValidateUserResponse` con `exists: true/false`
5. El sistema procede según el resultado de la validación

### Manejo de Zonas y Calles

1. **Clientes** pueden crear zonas mediante `POST /api/admin/zones`
2. **Clientes** pueden crear calles asociadas a zonas mediante `POST /api/admin/streets`
3. **Soft Delete**: Los recursos eliminados se marcan como inactivos, no se borran físicamente
4. **Restore**: Los recursos pueden ser restaurados mediante endpoints `PATCH .../restore`

## Manejo de Errores

### Estrategias de Resilencia
- **Retry Logic**: 3 reintentos con backoff exponencial (1s, 2s, 4s)
- **Timeout Configuration**: 10 segundos para conexión y respuesta
- **Connection Pooling**: Máximo 50 conexiones concurrentes
- **Redirect Handling**: Manejo automático de redirecciones HTTP → HTTPS (308 Permanent Redirect)

### Mapeo de Errores HTTP
```java
400 Bad Request → "Bad request to MS-USERS service"
404 Not Found → "MS-USERS service endpoint not found"
500 Internal Server Error → "MS-USERS service internal error"
503 Service Unavailable → "MS-USERS service unavailable"
```

### Excepciones Personalizadas
- **CustomException**: Clase base para excepciones del dominio
- **GlobalExceptionHandler**: Manejo centralizado de excepciones
- **ResponseDto**: Wrapper estándar para todas las respuestas

### Logging Detallado
```yaml
logging:
  level:
    pe.edu.vallegrande: DEBUG  # Logs de la aplicación
    reactor.netty: INFO        # Logs de comunicación HTTP
    org.springframework.data.mongodb: DEBUG  # Logs de base de datos
```

## Monitoreo y Observabilidad

### Actuator Endpoints
```http
# Estado del servicio
GET /jass/ms-organizations/actuator/health

GET /jass/ms-organizations/actuator/info

# Métricas de la aplicación  
GET /jass/ms-organizations/actuator/metrics

# Métricas para Prometheus
GET /jass/ms-organizations/actuator/prometheus

# Variables de entorno
GET /jass/ms-organizations/actuator/env
```

### Configuración de Actuator
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,env
      base-path: /actuator
  endpoint:
    health:
      show-details: when-authorized
      show-components: always
```

### Métricas Disponibles
- **JVM Metrics**: Memoria, garbage collection, threads
- **HTTP Metrics**: Request count, duration, status codes
- **Database Metrics**: Connection pool, query performance
- **Custom Metrics**: Business logic counters via Micrometer

### Logs Estructurados
- **Archivo**: `logs/users-authentication.log`
- **Rotación**: Máximo 10MB por archivo, 10 archivos históricos
- **Formato**: Timestamp, thread, level, logger, mensaje
- **Levels**: DEBUG para desarrollo, INFO para producción

## Seguridad

### **CONFIGURACIÓN ACTUAL: ACCESO PÚBLICO**

**IMPORTANTE**: El sistema actual está configurado para **acceso público sin autenticación**.

```java
// SecurityConfig.java
.authorizeExchange(exchanges -> exchanges
    .anyExchange().permitAll()) // TODOS los endpoints son públicos
```

### Dependencias OAuth2 (Comentadas)
```xml
<!-- Comentado en pom.xml -->
<!-- 
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
-->
```

### CORS (Cross-Origin Resource Sharing)
```yaml
cors:
  allowed-origins: "*"          # Permite todos los orígenes
  allowed-methods: GET,POST,PUT,DELETE,PATCH,OPTIONS,HEAD
  allowed-headers: "*"          # Permite todos los headers
  allow-credentials: true
  max-age: 3600
```

### Configuración OAuth2/JWT (Disponible pero Comentada)
```yaml
# Si se requiere habilitar autenticación en el futuro:
# spring:
#   security:
#     oauth2:
#       resourceserver:
#         jwt:
#           issuer-uri: https://auth-jass.ddns.net/realms/sistema-jass
#           jwk-set-uri: https://auth-jass.ddns.net/realms/sistema-jass/protocol/openid-connect/certs
```

### Seguridad en Contenedor
- **Usuario no-root**: El contenedor ejecuta como `appuser:appgroup` (UID/GID 1001)
- **JVM Optimizado**: `-XX:+UseG1GC -XX:+UseContainerSupport`
- **Recursos limitados**: Xms512m, Xmx1024m

## Tecnologías y Dependencias

### Stack Tecnológico
- **Java**: 17 (LTS)
- **Spring Boot**: 3.5.3
- **Framework Web**: Spring WebFlux (Reactive)
- **Base de Datos**: MongoDB (Reactive Driver)
- **Build Tool**: Maven
- **Containerization**: Docker con Eclipse Temurin

### Dependencias Principales
```xml
<!-- Web Reactive -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- MongoDB Reactive -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-mongodb-reactive</artifactId>
</dependency>

<!-- Validación -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>

<!-- Monitoreo -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>

<!-- Documentación API -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webflux-api</artifactId>
    <version>2.8.8</version>
</dependency>
```

## Ejecución y Despliegue

### Requisitos del Sistema
- **Java**: 17 (LTS) o superior
- **Maven**: 3.6+ (incluido wrapper: `./mvnw`)
- **MongoDB**: Instancia accesible (local o MongoDB Atlas)
- **MS-USERS**: Servicio disponible en `https://lab.vallegrande.edu.pe/jass/ms-users`
- **Docker**: Para contenerización (opcional)

### Comandos de Desarrollo

```bash
# Compilación y empaquetado
./mvnw clean compile

# Ejecución en modo desarrollo
./mvnw spring-boot:run

# Empaquetado JAR (sin tests)
./mvnw clean package -DskipTests

# Empaquetado JAR (con tests)
./mvnw clean package
```

### Comandos Docker

```bash
# Construir imagen Docker
docker build -t vg-ms-organizations:latest .

# Ejecutar contenedor (desarrollo)
docker run -p 8081:8081 \
  -e MS_USERS_URL=https://lab.vallegrande.edu.pe/jass/ms-users \
  -e MONGO_USERNAME=sistemajass \
  -e MONGO_PASSWORD=ZC7O1Ok40SwkfEje \
  -e MONGO_DATABASE=JASS_DIGITAL \
  vg-ms-organizations:latest

# Ejecutar con script incluido
./build-docker.sh
```

### Configuración de Puertos
- **Aplicación**: 8081
- **Context Path**: `/jass/ms-organizations`
- **URL Completa**: `http://localhost:8081/jass/ms-organizations`

### Verificación de Despliegue

```bash
# Health Check
curl http://localhost:8081/jass/ms-organizations/actuator/health

# Info de la aplicación
curl http://localhost:8081/jass/ms-organizations/actuator/info

# Swagger UI
open http://localhost:8081/jass/ms-organizations/swagger-ui.html
```

## Testing y Validación

### Estructura de Tests
```
src/test/java/pe/edu/vallegrande/vgmsorganizations/
├── service/
│   ├── OrganizationServiceImplTest.java
│   ├── StreetServiceImplTest.java
│   └── ZoneServiceImplTest.java
└── VgMsOrganizationsApplicationTests.java
```

### Tipos de Tests

#### Unit Tests
- **Servicios**: Tests aislados con mocking de repositorios y clientes externos
- **Controllers**: Tests de endpoints con WebTestClient
- **DTOs**: Validación de estructuras de datos
- **Mappers**: Tests de transformación de datos

#### Integration Tests (Requieren MS-USERS)
- **UserAuthClient**: Tests reales de comunicación con MS-USERS
- **End-to-end**: Flujos completos de creación de administradores
- **Database**: Tests con MongoDB embebido o testcontainers

### Comandos de Testing

```bash
# Ejecutar todos los tests
./mvnw test

# Solo tests unitarios (excluir integration tests)
./mvnw test -Dtest="!**/*IntegrationTest"

# Tests con reporte de cobertura
./mvnw test jacoco:report

# Tests en modo continuo (watch)
./mvnw spring-boot:test-run
```

### Configuración de Tests

```yaml
# application-test.yml
spring:
  data:
    mongodb:
      uri: mongodb://localhost:27017/test-db
      
microservices:
  users:
    base-url: http://localhost:${wiremock.server.port:8089}
    timeout: 5000

logging:
  level:
    pe.edu.vallegrande: DEBUG
```

## API Documentation y Recursos

### Swagger UI (OpenAPI 3.0)
- **URL**: `http://localhost:8081/jass/ms-organizations/swagger-ui.html`
- **Características**:
  - Documentación interactiva de todos los endpoints
  - Validación en tiempo real de requests/responses
  - Ejemplos de uso para cada endpoint
  - Esquemas de DTOs con validaciones

### OpenAPI Specification
- **JSON**: `http://localhost:8081/jass/ms-organizations/v3/api-docs`
- **YAML**: `http://localhost:8081/jass/ms-organizations/v3/api-docs.yaml`

### Configuración de Documentación
```yaml
springdoc:
  api-docs:
    path: /v3/api-docs
    enabled: true
  swagger-ui:
    path: /swagger-ui.html
    try-it-out-enabled: true
    operations-sorter: method
    tags-sorter: alpha
    display-request-duration: true
```

### Enlaces Importantes
- **Código Fuente**: [GitHub Repository](./)
- **MS-USERS**: `https://lab.vallegrande.edu.pe/jass/ms-users`
- **MongoDB Atlas**: [Cluster sistemajass](https://cloud.mongodb.com)
- **Keycloak**: `https://auth-jass.ddns.net` (disponible pero no usado)

---

## Resumen de Estado Actual

✅ **Implementado**:
- Integración completa con MS-USERS
- Endpoints públicos sin autenticación
- CRUD completo para organizaciones, zonas y calles
- Manejo de errores y resilencia
- Monitoreo con Actuator y Prometheus
- Documentación API con Swagger
- Contenerización Docker

⚠️ **Configuración Actual**:
- **Acceso público**: Sin autenticación requerida
- **CORS abierto**: Permite todos los orígenes
- **OAuth2 deshabilitado**: Dependencias comentadas

🔍 **Para Habilitar Autenticación** (si se requiere):
1. Descomentar dependencias OAuth2 en `pom.xml`
2. Actualizar `SecurityConfig.java`
3. Configurar variables de entorno de Keycloak
4. Agregar `@PreAuthorize` en controllers