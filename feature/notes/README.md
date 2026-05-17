# Arquitectura del Módulo Feature

## Estructura de Módulos

```
:app                          → Aplicación principal (Compose + Material3)
:core:domain                  → Entidades y contratos (Kotlin puro, sin Android)
:core:ui                      → Componentes UI compartidos (Android Library + Compose)
:feature:notes                → Funcionalidad de notas (listado, creación, eliminación)
```

## Arquitectura Reactiva

### Separación Estado / Eventos

El ViewModel expone dos flujos diferenciados:

| Flujo | Tipo | Propósito |
|-------|------|-----------|
| `uiState` | `StateFlow<NotesUiState>` | Estado de pantalla recuperable tras rotación |
| `events` | `SharedFlow<NotesEvent>` | Eventos one-shot (navegación, snackbar) |

**Decisión**: `SharedFlow` para eventos evita que se reemitan al reconstruir la UI (a diferencia de `Channel`), y `StateFlow` para estado garantiza que la UI siempre reciba el último valor activo.

### Inversión de Dependencias

`:feature:notes` depende de la interfaz `NoteRepository` definida en `:core:domain`, nunca de una implementación concreta. Esto permite:

- Testear el ViewModel con repositorios fake
- Cambiar la fuente de datos sin modificar el módulo feature
- Mantener `:core:domain` como módulo Kotlin puro (sin dependencias Android)

### Inyección con Hilt

`NotesViewModel` usa `@HiltViewModel` + `@Inject constructor`. Hilt gestiona el scope del ViewModel ligado al `ViewModelStoreOwner` y resuelve `NoteRepository` del grafo de dependencias.

### Recolección Lifecycle-Aware

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```

Usa `collectAsStateWithLifecycle()` en lugar de `collectAsState()` para que la recolección se detenga cuando el ciclo de vida pasa a `STOPPED`, liberando recursos.

### Estados Sellados

```kotlin
sealed class NotesUiState {
    object Loading : NotesUiState()
    data class Success(val notes: List<Note>) : NotesUiState()
    data class Error(val message: String) : NotesUiState()
}
```

Usar `sealed class` en lugar de `enum` permite transportar datos en cada estado (`notes` en `Success`, `message` en `Error`). El `when` exhaustivo garantiza que todos los estados se manejan en la UI.

## Dependencias Clave

- **Hilt**: `hilt-android` + `hilt-compiler` (kapt)
- **Coroutines**: `kotlinx-coroutines-android` + `kotlinx-coroutines-core`
- **Lifecycle**: `lifecycle-viewmodel-compose` + `lifecycle-runtime-compose`
- **Compose**: BOM 2024.09.00 + Material3
