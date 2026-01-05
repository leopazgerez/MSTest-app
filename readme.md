# Documentación del Proyecto MSTest

## Índice
1. [Introducción](#introducción)
2. [Arquitectura General](#arquitectura-general)
3. [Estructura del Proyecto](#estructura-del-proyecto)
4. [Capa de Presentación](#capa-de-presentación)
5. [Capa de Dominio](#capa-de-dominio)
6. [Capa de Datos](#capa-de-datos)
7. [Inyección de Dependencias](#inyección-de-dependencias)
8. [Flujos Principales](#flujos-principales)
9. [Tecnologías y Librerías](#tecnologías-y-librerías)
10. [Manejo de Almacenamiento](#manejo-de-almacenamiento)

---

## Introducción

**MSTest** es una aplicación Android nativa diseñada para realizar pruebas de rendimiento (benchmarks) de almacenamiento en dispositivos Android. La aplicación mide la velocidad de lectura/escritura tanto de almacenamiento interno como externo (tarjetas SD, dispositivos USB OTG).

### Características Principales
- Benchmark de almacenamiento interno y externo
- 4 tipos de pruebas: Lectura/Escritura Secuencial y Aleatoria (4K)
- Soporte para Android 11+ con Storage Access Framework (SAF)
- Persistencia de resultados históricos
- Visualización de resultados y progreso en tiempo real
- Información detallada del dispositivo

---

## Arquitectura General

El proyecto implementa **Clean Architecture** adaptada para Android, siguiendo las mejores prácticas y principios SOLID:

### Capas de la Arquitectura

```
┌─────────────────────────────────────┐
│      Presentation Layer             │
│   (UI, ViewModel, UIState)          │
└────────────┬────────────────────────┘
             │
             ▼
┌─────────────────────────────────────┐
│       Domain Layer                  │
│  (UseCases, Entities, Repositories) │
└────────────┬────────────────────────┘
             │
             ▼
┌─────────────────────────────────────┐
│        Data Layer                   │
│ (Repository Impl, DataSource, DB)   │
└─────────────────────────────────────┘
```

### Principios Aplicados
- **Single Responsibility**: Cada clase tiene una única responsabilidad
- **Dependency Inversion**: Las dependencias apuntan hacia abstracciones
- **Open/Closed**: Extensible sin modificación
- **Unidirectional Data Flow (UDF)**: Flujo de datos predecible
- **MVVM**: Patrón arquitectónico recomendado por Google

---

## Estructura del Proyecto

```
app/
├── src/main/java/com/lpg/mstest/
│   ├── MSTestApplication.kt              # Aplicación Hilt
│   ├── MainActivity.kt                    # Activity principal
│   │
│   ├── presentation/                      # Capa de Presentación
│   │   ├── benchmark/
│   │   │   ├── BenchmarkScreen.kt        # UI de benchmark
│   │   │   ├── BenchmarkViewModel.kt     # Lógica de presentación
│   │   │   └── BenchmarkUiState.kt       # Estado inmutable de UI
│   │   ├── results/
│   │   │   ├── ResultsScreen.kt          # UI de resultados
│   │   │   ├── ResultsViewModel.kt       # Lógica de resultados
│   │   │   └── ResultsUiState.kt         # Estado de resultados
│   │   ├── navigation/
│   │   │   ├── AppNavigation.kt          # Navegación Compose
│   │   │   └── NavigationRoute.kt        # Rutas de navegación
│   │   └── common/
│   │       └── UiState.kt                # Estados UI comunes
│   │
│   ├── domain/                            # Capa de Dominio
│   │   ├── model/                         # Entidades de dominio
│   │   │   ├── BenchmarkResult.kt
│   │   │   ├── BenchmarkConfig.kt
│   │   │   ├── BenchmarkType.kt
│   │   │   ├── BenchmarkProgress.kt
│   │   │   ├── BufferSize.kt
│   │   │   ├── StorageType.kt
│   │   │   ├── DeviceInfo.kt
│   │   │   └── ExternalStorageInfo.kt
│   │   ├── repository/                    # Interfaces de repositorios
│   │   │   ├── BenchmarkRepository.kt
│   │   │   └── StorageRepository.kt
│   │   └── usecase/                       # Casos de uso
│   │       ├── RunBenchmarkUseCase.kt
│   │       ├── SaveBenchmarkResultUseCase.kt
│   │       ├── GetBenchmarkResultUseCase.kt
│   │       ├── GetBenchmarkResultsUseCase.kt
│   │       ├── GetDeviceInfoUseCase.kt
│   │       └── CheckStoragePermissionUseCase.kt
│   │
│   ├── data/                              # Capa de Datos
│   │   ├── repository/                    # Implementaciones de repositorios
│   │   │   ├── BenchmarkRepositoryImpl.kt
│   │   │   └── StorageRepositoryImpl.kt
│   │   ├── datasource/
│   │   │   └── StorageDataSource.kt      # Acceso a almacenamiento
│   │   ├── local/
│   │   │   ├── database/
│   │   │   │   └── BenchmarkDatabase.kt  # Room Database
│   │   │   ├── dao/
│   │   │   │   └── BenchmarkResultDao.kt # DAO de Room
│   │   │   └── entity/
│   │   │       └── BenchmarkResultEntity.kt # Entidad de Room
│   │   ├── benchmark/
│   │   │   └── BenchmarkEngine.kt        # Motor de benchmarks
│   │   ├── mapper/
│   │   │   └── BenchmarkMapper.kt        # Mapeo Entity ↔ Domain
│   │   ├── manager/
│   │   │   └── StorageUriManager.kt      # Gestión de URIs SAF
│   │   └── storage/
│   │       └── StorageAccessor.kt
│   │
│   ├── di/                                # Inyección de Dependencias
│   │   ├── DatabaseModule.kt
│   │   └── RepositoryModule.kt
│   │
│   └── ui/
│       └── theme/                         # Tema de Compose
│           ├── Color.kt
│           ├── Theme.kt
│           └── Type.kt
```

---

## Capa de Presentación

La capa de presentación implementa el patrón **MVVM** con **Jetpack Compose** y sigue el principio de **Unidirectional Data Flow**.

### BenchmarkViewModel

**Ubicación**: `presentation/benchmark/BenchmarkViewModel.kt`

**Responsabilidades**:
- Gestionar el estado de la UI de benchmark
- Ejecutar benchmarks mediante casos de uso
- Manejar permisos de almacenamiento externo (SAF)
- Guardar resultados automáticamente
- Gestionar el ciclo de vida de las pruebas

**Flujo de datos**:
```
Usuario → ViewModel → UseCase → Repository → DataSource
                ↓
         StateFlow (UI State)
                ↓
           Compose UI
```

**Estado UI**:
```kotlin
data class BenchmarkUiState(
    val selectedStorageType: StorageType,
    val selectedBufferSize: BufferSize,
    val fileSizeMB: Int,
    val iterations: Int,
    val isRunning: Boolean,
    val progress: BenchmarkProgress?,
    val result: CompleteBenchmarkResult?,
    val error: String?,
    val hasExternalStorage: Boolean,
    val availableExternalStorages: List<ExternalStorageInfo>,
    val selectedExternalStorageId: String?
)
```

**Funciones principales**:
- `startBenchmark()`: Inicia la ejecución del benchmark
- `onStorageTypeSelected()`: Cambia el tipo de almacenamiento
- `onBufferSizeSelected()`: Configura el tamaño del buffer
- `onFileSizeChanged()`: Ajusta el tamaño del archivo de prueba
- `onStorageAccessGranted()`: Registra acceso SAF otorgado
- `loadExternalStorages()`: Carga almacenamientos externos disponibles

### ResultsViewModel

**Ubicación**: `presentation/results/ResultsViewModel.kt`

**Responsabilidades**:
- Cargar resultados históricos de benchmarks
- Gestionar selección de resultados para visualización
- Manejar estados de carga y errores

**Estado UI**:
```kotlin
data class ResultsUiState(
    val results: List<CompleteBenchmarkResult>,
    val isLoading: Boolean,
    val error: String?,
    val selectedResult: CompleteBenchmarkResult?
)
```

### Navegación

**Ubicación**: `presentation/navigation/AppNavigation.kt`

Utiliza **Navigation Compose** con dos rutas principales:
- `Benchmark`: Pantalla de configuración y ejecución de pruebas
- `Results`: Pantalla de visualización de resultados históricos

---

## Capa de Dominio

La capa de dominio contiene la **lógica de negocio** pura, independiente de frameworks y detalles de implementación.

### Modelos de Dominio

#### BenchmarkResult
```kotlin
data class BenchmarkResult(
    val type: BenchmarkType,
    val speedMBps: Double,
    val durationMs: Long
)
```

Representa el resultado de una prueba individual (lectura/escritura secuencial o aleatoria).

#### CompleteBenchmarkResult
```kotlin
data class CompleteBenchmarkResult(
    val id: Long,
    val timestamp: Long,
    val config: BenchmarkConfig,
    val results: List<BenchmarkResult>,
    val deviceInfo: DeviceInfo
)
```

Resultado completo de todas las pruebas ejecutadas, incluyendo configuración y contexto del dispositivo.

**Propiedades calculadas**:
- `averageReadSpeed`: Promedio de velocidades de lectura
- `averageWriteSpeed`: Promedio de velocidades de escritura

#### BenchmarkConfig
```kotlin
data class BenchmarkConfig(
    val storageType: StorageType,
    val bufferSize: BufferSize,
    val fileSizeMB: Int = 1000,
    val iterations: Int = 3,
    val externalStorageId: String? = null
)
```

Configuración de parámetros para ejecutar un benchmark.

#### BenchmarkType (Enum)
```kotlin
enum class BenchmarkType {
    SEQUENTIAL_READ,
    SEQUENTIAL_WRITE,
    RANDOM_READ_4K,
    RANDOM_WRITE_4K
}
```

#### StorageType (Enum)
```kotlin
enum class StorageType {
    INTERNAL,
    EXTERNAL
}
```

#### BufferSize (Enum)
Tamaños de buffer disponibles para las pruebas:
- `SIZE_4KB` (4096 bytes)
- `SIZE_8KB` (8192 bytes)
- `SIZE_16KB` (16384 bytes)
- `SIZE_32KB` (32768 bytes)
- `SIZE_64KB` (65536 bytes)
- `SIZE_128KB` (131072 bytes)
- `SIZE_256KB` (262144 bytes)

#### DeviceInfo
```kotlin
data class DeviceInfo(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val totalInternalStorageGB: Double,
    val availableInternalStorageGB: Double,
    val totalExternalStorageGB: Double?,
    val availableExternalStorageGB: Double?,
    val externalStorgeInfo: ExternalStorageInfo?
)
```

Información completa del dispositivo donde se ejecutó el benchmark.

#### ExternalStorageInfo
```kotlin
data class ExternalStorageInfo(
    val id: String,
    val displayName: String,
    val path: String?,
    val uri: Uri?,
    val totalSpaceGB: Double?,
    val availableSpaceGB: Double?,
    val isRemovable: Boolean,
    val isPrimary: Boolean,
    val requiresAccessRequest: Boolean = false
)
```

Información de un almacenamiento externo (SD Card, USB OTG).

### Repositorios (Interfaces)

#### BenchmarkRepository
```kotlin
interface BenchmarkRepository {
    suspend fun runBenchmark(config: BenchmarkConfig): Flow<BenchmarkProgress>
    suspend fun getBenchmarkResult(): CompleteBenchmarkResult?
    suspend fun saveResult(result: CompleteBenchmarkResult)
    suspend fun getAllResults(): Flow<List<CompleteBenchmarkResult>>
    suspend fun deleteResult(id: Long)
    suspend fun clearAllResults()
}
```

#### StorageRepository
```kotlin
interface StorageRepository {
    suspend fun getDeviceInfo(): DeviceInfo
    suspend fun hasStoragePermission(): Boolean
    suspend fun hasExternalStorage(): Boolean
    suspend fun requestStoragePermission(): Boolean
    suspend fun getStoragePath(type: StorageType): String?
    suspend fun getStoragePath(type: StorageType, externalStorageId: String?): String?
    suspend fun getAvailableExternalStorages(): List<ExternalStorageInfo>
    suspend fun createAccessIntent(storageId: String): Intent?
    suspend fun registerStorageUri(storageId: String, uri: Uri)
}
```

### Casos de Uso

Los casos de uso encapsulan operaciones de negocio específicas:

#### RunBenchmarkUseCase
**Ubicación**: `domain/usecase/RunBenchmarkUseCase.kt`

Ejecuta un benchmark completo con la configuración especificada.

```kotlin
suspend operator fun invoke(config: BenchmarkConfig): Flow<BenchmarkProgress>
```

#### SaveBenchmarkResultUseCase
Guarda un resultado de benchmark en la base de datos local.

#### GetBenchmarkResultUseCase
Obtiene el último resultado de benchmark ejecutado.

#### GetBenchmarkResultsUseCase
Obtiene todos los resultados históricos como Flow.

#### GetDeviceInfoUseCase
Obtiene información del dispositivo actual.

#### CheckStoragePermissionUseCase
Verifica si la aplicación tiene permisos de almacenamiento.

---

## Capa de Datos

La capa de datos implementa los repositorios e interactúa con fuentes de datos locales y del sistema.

### BenchmarkRepositoryImpl

**Ubicación**: `data/repository/BenchmarkRepositoryImpl.kt`

**Dependencias**:
- `BenchmarkEngine`: Motor de ejecución de benchmarks
- `StorageDataSource`: Acceso al sistema de archivos
- `BenchmarkResultDao`: Persistencia en Room

**Funcionalidades**:
- Ejecuta benchmarks usando `BenchmarkEngine`
- Transforma resultados del motor a modelos de dominio
- Persiste resultados en Room Database
- Mantiene el último resultado en memoria

### StorageRepositoryImpl

**Ubicación**: `data/repository/StorageRepositoryImpl.kt`

Implementa `StorageRepository` y delega en `StorageDataSource` para operaciones de almacenamiento.

### BenchmarkEngine

**Ubicación**: `data/benchmark/BenchmarkEngine.kt`

**Responsabilidad**: Motor central que ejecuta las 4 pruebas de benchmark.

**Pruebas implementadas**:

#### 1. Sequential Write (Escritura Secuencial)
- Crea un archivo y escribe datos secuencialmente
- Usa buffer configurable
- Sincroniza al finalizar (`fd.sync()`)
- Mide velocidad en MB/s

#### 2. Sequential Read (Lectura Secuencial)
- Lee el archivo completo secuencialmente
- Usa buffer configurable
- Mide velocidad en MB/s

#### 3. Random Write 4K (Escritura Aleatoria 4KB)
- Escribe 1000 bloques de 4KB en posiciones aleatorias
- Usa `RandomAccessFile`
- Sincroniza al finalizar
- Simula operaciones de bases de datos/caché

#### 4. Random Read 4K (Lectura Aleatoria 4KB)
- Lee 1000 bloques de 4KB en posiciones aleatorias
- Usa `RandomAccessFile`
- Simula acceso aleatorio a datos

**Características**:
- Ejecuta múltiples iteraciones por prueba
- Calcula promedios de velocidad
- Emite progreso en tiempo real mediante `Flow`
- Limpia archivos temporales automáticamente
- Ejecuta en `Dispatchers.IO`

**Flujo de ejecución**:
```
1. Sequential Write → 2. Sequential Read → 3. Random Write 4K → 4. Random Read 4K
        ↓                      ↓                      ↓                      ↓
   Emit progress          Emit progress          Emit progress          Emit progress
```

### StorageDataSource

**Ubicación**: `data/datasource/StorageDataSource.kt`

**Responsabilidad**: Abstrae el acceso al almacenamiento del dispositivo, manejando las complejidades de diferentes versiones de Android.

**Funcionalidades principales**:

#### Detección de Almacenamientos Externos
```kotlin
fun getAvailableExternalStorages(): List<ExternalStorageInfo>
```

Detecta y lista todos los almacenamientos externos:
- **Android < 11**: Usa `getExternalFilesDirs()` directamente
- **Android >= 11**: Maneja Storage Access Framework (SAF)

**Estrategias de acceso**:
1. **App-specific directory** (Android < 11 o ya configurado)
2. **SAF URI** (Android 11+ con permiso otorgado)
3. **Requiere acceso SAF** (Android 11+ sin permiso)

#### Gestión de SAF (Android 11+)
```kotlin
fun createAccessIntent(storageId: String): Intent?
suspend fun registerStorageUri(storageId: String, uri: Uri)
```

- Crea intents para solicitar acceso mediante `StorageVolume.createOpenDocumentTreeIntent()`
- Toma permisos persistentes del URI
- Guarda URIs en DataStore

#### Obtención de Directorios de Trabajo
```kotlin
fun getWorkingDirectory(type: StorageType, externalStorageId: String?): File?
```

Obtiene un directorio `File` utilizable para benchmarks:
1. **Almacenamiento interno**: `context.filesDir`
2. **Almacenamiento externo**:
   - Intenta usar path directo (si disponible)
   - Intenta obtener path real desde URI SAF
   - Crea directorio de cache como fallback

**Workaround para SAF**:
- SAF no proporciona acceso directo mediante `File` API
- `RandomAccessFile` requiere paths reales
- Solución: Intentar extraer path real desde URI o usar cache

#### Información del Dispositivo
```kotlin
fun getDeviceInfo(): DeviceInfo
```

Recopila información completa del dispositivo:
- Modelo y fabricante (`Build.MODEL`, `Build.MANUFACTURER`)
- Versión de Android
- Estadísticas de almacenamiento usando `StatFs`

### StorageUriManager

**Ubicación**: `data/manager/StorageUriManager.kt`

**Responsabilidad**: Gestiona la persistencia de URIs otorgados por SAF usando **DataStore Preferences**.

**Funcionalidades**:
```kotlin
suspend fun saveStorageUri(storageId: String, uri: Uri)
suspend fun getStorageUri(storageId: String): Uri?
fun getAllStorageUris(): Flow<Map<String, Uri>>
suspend fun removeStorageUri(storageId: String)
suspend fun clearAllUris()
```

Permite recordar permisos SAF entre sesiones de la aplicación.

### Base de Datos Local (Room)

#### BenchmarkDatabase
**Ubicación**: `data/local/database/BenchmarkDatabase.kt`

```kotlin
@Database(
    entities = [BenchmarkResultEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BenchmarkDatabase : RoomDatabase() {
    abstract fun benchmarkResultDao(): BenchmarkResultDao
}
```

#### BenchmarkResultDao
**Ubicación**: `data/local/dao/BenchmarkResultDao.kt`

```kotlin
@Dao
interface BenchmarkResultDao {
    @Query("SELECT * FROM benchmark_results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<BenchmarkResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: BenchmarkResultEntity): Long

    @Query("DELETE FROM benchmark_results WHERE id = :id")
    suspend fun deleteResult(id: Long)

    @Query("DELETE FROM benchmark_results")
    suspend fun clearAll()
}
```

#### BenchmarkResultEntity
**Ubicación**: `data/local/entity/BenchmarkResultEntity.kt`

Entidad Room que persiste resultados de benchmarks con todos los datos relevantes (configuración, resultados, información del dispositivo).

### Mappers

**Ubicación**: `data/mapper/BenchmarkMapper.kt`

Funciones de extensión para convertir entre modelos de dominio y entidades:

```kotlin
fun CompleteBenchmarkResult.toEntity(): BenchmarkResultEntity
fun BenchmarkResultEntity.toDomain(): CompleteBenchmarkResult
```

Aplica el patrón **Mapper** para mantener las capas desacopladas.

---

## Inyección de Dependencias

El proyecto utiliza **Hilt** (Dagger) para la inyección de dependencias.

### MSTestApplication
```kotlin
@HiltAndroidApp
class MSTestApplication : Application()
```

### MainActivity
```kotlin
@AndroidEntryPoint
class MainActivity : ComponentActivity()
```

### Módulos de Hilt

#### DatabaseModule
**Ubicación**: `di/DatabaseModule.kt`

Provee instancias de:
- `BenchmarkDatabase` (Singleton)
- `BenchmarkResultDao` (Singleton)

```kotlin
@Provides
@Singleton
fun provideBenchmarkDatabase(@ApplicationContext context: Context): BenchmarkDatabase
```

#### RepositoryModule
**Ubicación**: `di/RepositoryModule.kt`

Vincula implementaciones de repositorios:
```kotlin
@Binds
@Singleton
abstract fun bindBenchmarkRepository(
    impl: BenchmarkRepositoryImpl
): BenchmarkRepository

@Binds
@Singleton
abstract fun bindStorageRepository(
    impl: StorageRepositoryImpl
): StorageRepository
```

### ViewModels con Hilt
```kotlin
@HiltViewModel
class BenchmarkViewModel @Inject constructor(
    private val runBenchmarkUseCase: RunBenchmarkUseCase,
    // ...
) : ViewModel()
```

---

## Flujos Principales

### Flujo 1: Ejecutar Benchmark

```
Usuario selecciona configuración
         ↓
BenchmarkViewModel.startBenchmark()
         ↓
RunBenchmarkUseCase(config)
         ↓
BenchmarkRepository.runBenchmark(config)
         ↓
BenchmarkEngine.runBenchmark()
         ↓
4 pruebas secuenciales (Write, Read, Random Write, Random Read)
         ↓
Emisión de progreso (Flow)
         ↓
ViewModel actualiza UIState
         ↓
Compose renderiza progreso en tiempo real
         ↓
Benchmark finalizado
         ↓
SaveBenchmarkResultUseCase (automático)
         ↓
Room Database
```

### Flujo 2: Solicitar Acceso SAF (Android 11+)

```
Usuario selecciona almacenamiento externo
         ↓
ViewModel detecta requiresAccessRequest = true
         ↓
StorageRepository.createAccessIntent(storageId)
         ↓
StorageDataSource.createAccessIntent()
         ↓
StorageVolume.createOpenDocumentTreeIntent()
         ↓
Activity launcher muestra selector SAF
         ↓
Usuario otorga acceso
         ↓
ViewModel.onStorageAccessGranted(uri)
         ↓
StorageRepository.registerStorageUri(storageId, uri)
         ↓
ContentResolver.takePersistableUriPermission()
         ↓
StorageUriManager.saveStorageUri() → DataStore
         ↓
Almacenamiento ahora accesible para benchmarks
```

### Flujo 3: Visualizar Resultados Históricos

```
Usuario navega a ResultsScreen
         ↓
ResultsViewModel (init)
         ↓
GetBenchmarkResultsUseCase()
         ↓
BenchmarkRepository.getAllResults()
         ↓
BenchmarkResultDao.getAllResults() → Flow
         ↓
Mapper: Entity → Domain
         ↓
ViewModel actualiza UIState
         ↓
Compose renderiza lista de resultados
```

---

## Tecnologías y Librerías

### UI y Presentación
- **Jetpack Compose**: UI moderna y declarativa
- **Navigation Compose**: Navegación entre pantallas
- **Material 3**: Design System
- **Vico Charts**: Visualización de gráficos

### Arquitectura
- **Hilt (Dagger)**: Inyección de dependencias
- **Lifecycle**: ViewModels, StateFlow
- **Kotlin Coroutines**: Programación asíncrona
- **Kotlin Flow**: Streams reactivos

### Persistencia
- **Room**: Base de datos local SQLite
- **DataStore Preferences**: Almacenamiento key-value (URIs SAF)

### Sistema
- **DocumentFile**: Acceso a Storage Access Framework
- **Storage Access Framework (SAF)**: Permisos en Android 11+
- **StatFs**: Estadísticas del sistema de archivos

### Testing
- **JUnit**: Testing unitario
- **Kotlinx Coroutines Test**: Testing de coroutines
- **Espresso**: Testing de UI

### Configuración
- **Gradle KTS**: Build scripts
- **KSP**: Procesamiento de anotaciones (Hilt, Room)

---

## Manejo de Almacenamiento

### Almacenamiento Interno
- Usa `Context.filesDir` (app-specific directory)
- No requiere permisos desde Android 4.4
- Siempre accesible

### Almacenamiento Externo

#### Android < 11 (API < 30)
- Usa `Context.getExternalFilesDirs()` directamente
- Acceso mediante `File` API
- No requiere permisos para app-specific directories

#### Android >= 11 (API >= 30)
- **Scoped Storage** obligatorio
- Requiere **Storage Access Framework (SAF)** para almacenamiento externo
- Proceso:
  1. Detectar volúmenes con `StorageManager.getStorageVolumes()`
  2. Solicitar acceso con `StorageVolume.createOpenDocumentTreeIntent()`
  3. Tomar permisos persistentes del URI
  4. Guardar URI en DataStore
  5. Intentar obtener path real o usar cache fallback

### Workaround para RandomAccessFile
`RandomAccessFile` requiere paths reales (`File`), pero SAF proporciona URIs (`content://`).

**Solución implementada**:
1. Intentar obtener path real extrayendo UUID del URI
2. Verificar acceso a `/storage/UUID/`
3. Si falla, usar directorio de cache como fallback
4. Registrar advertencia que el benchmark mide cache, no almacenamiento real

**Limitación conocida**: En Android 11+ con almacenamiento externo, el benchmark puede ejecutarse en cache si no se puede obtener el path real.

---

## Notas de Implementación

### Buenas Prácticas Aplicadas

1. **Clean Architecture**: Separación clara de responsabilidades
2. **SOLID**: Principios aplicados en toda la arquitectura
3. **Immutability**: Estados UI inmutables
4. **Reactive Programming**: Uso de Flow y StateFlow
5. **Dependency Injection**: Testabilidad y bajo acoplamiento
6. **Repository Pattern**: Abstracción de fuentes de datos
7. **Use Case Pattern**: Lógica de negocio encapsulada
8. **Mapper Pattern**: Transformación de modelos
9. **Single Source of Truth**: Room como fuente única de verdad
10. **Unidirectional Data Flow**: Flujo predecible de datos

### Características de Android Moderno

- **Jetpack Compose**: UI moderna sin XML
- **StateFlow**: Reemplazo moderno de LiveData
- **DataStore**: Reemplazo de SharedPreferences
- **Coroutines**: Reemplazo de AsyncTask/Threads
- **Hilt**: Inyección de dependencias estándar
- **Navigation Compose**: Navegación type-safe
- **Material 3**: Último Design System

### Compatibilidad

- **minSdk**: 26 (Android 8.0 Oreo)
- **targetSdk**: 36
- **compileSdk**: 36

---

## Diagrama de Flujo de Datos

```
┌─────────────────────────────────────────────────────────────┐
│                         USER ACTIONS                         │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│                  PRESENTATION LAYER                          │
│  ┌──────────────┐           ┌──────────────┐               │
│  │  ViewModel   │◄─────────►│   UIState    │               │
│  └──────┬───────┘           └──────────────┘               │
└─────────┼───────────────────────────────────────────────────┘
          │
          ▼
┌─────────────────────────────────────────────────────────────┐
│                    DOMAIN LAYER                              │
│  ┌──────────────┐           ┌──────────────┐               │
│  │  Use Cases   │◄─────────►│  Repository  │ (interface)   │
│  └──────────────┘           │  Interface   │               │
│                              └──────────────┘               │
└─────────────────────────────────┬───────────────────────────┘
                                  │
                                  ▼
┌─────────────────────────────────────────────────────────────┐
│                     DATA LAYER                               │
│  ┌────────────────┐    ┌──────────────┐   ┌──────────────┐ │
│  │  Repository    │───►│  DataSource  │   │    Room      │ │
│  │  Implementation│    └──────────────┘   │   Database   │ │
│  └────────────────┘                       └──────────────┘ │
│         │                                                    │
│         ▼                                                    │
│  ┌────────────────┐    ┌──────────────┐                    │
│  │ BenchmarkEngine│    │StorageManager│                    │
│  └────────────────┘    └──────────────┘                    │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
                   ┌───────────────┐
                   │ ANDROID OS    │
                   │ File System   │
                   └───────────────┘
```

---

## Conclusión

MSTest es una aplicación robusta y bien arquitecturada que demuestra las mejores prácticas de desarrollo Android moderno. La implementación de Clean Architecture, junto con el uso de las últimas tecnologías de Jetpack, asegura que la aplicación sea:

- **Mantenible**: Código organizado y fácil de entender
- **Escalable**: Fácil de extender con nuevas funcionalidades
- **Testeable**: Capas desacopladas permiten testing unitario
- **Robusta**: Manejo de errores y casos edge adecuado
- **Moderna**: Uso de las últimas tecnologías y patrones recomendados

El proyecto sirve como excelente referencia para aplicaciones Android empresariales que requieren arquitectura sólida y código de calidad profesional.
