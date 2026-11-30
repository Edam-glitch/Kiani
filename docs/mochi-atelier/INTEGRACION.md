# Integración de Atelier Mochi

La rama `rea/mochi-customization-v1` parte de `88c78f0aac6955246260bbc965ea9f5f08c6cbe4`. El código usa Kotlin, Compose y el renderizador original de Mochi. El módulo alcanza la pantalla `MochiAtelier` desde **Habitación → Atelier Mochi**, en la compilación de depuración con un perfil cuyo inventario usa el piloto local (`localLedger`).

## Compilación y pruebas

Con el JDK, SDK Android y Gradle indicados por el proyecto, ejecutar desde la raíz:

```sh
bash ./gradlew :app:compileDebugKotlin
bash ./gradlew :app:testDebugUnitTest --tests 'com.example.atelier.*'
KIANI_ATELIER_EVIDENCE="$PWD/evidencia-atelier" bash ./gradlew :app:testDebugUnitTest --tests 'com.example.atelier.*' --rerun-tasks
```

La variable de entorno solicita una captura desde una vista Android dibujada por Robolectric. El conjunto principal de pruebas del repositorio se ejecuta con `bash ./gradlew :app:testDebugUnitTest`.

## Contratos

| Contrato | Contenido |
|---|---|
| `assets/mochi/atelier_catalog.json` | Documento local v1. `items` exige `id`, `name`, `category`, `slot`, `rarity`; `collections` exige `id`, `name`, `itemIds`. El lector rechaza versiones, categorías y slots desconocidos, IDs duplicados y referencias a diseños ausentes. |
| `AtelierCatalog` | Se combina con `List<ShopItem>` no consumibles. El catálogo de demostración carece de precios. Usa los precios que provee Kiani. Los tres aliases históricos enlazan con sus IDs canónicos si existen en la lista oficial. |
| `MochiAtelier` | `profileId`, `balance`, `official`, `inventory`, `onBuy(ShopItem)` y `onEquip(InventoryItem)` vienen de `PetWorldScreen`. `onBuy` se invoca tras confirmación explícita del usuario para una oferta vigente y un saldo suficiente. `onEquip` requiere cantidad positiva del perfil activo. Las validaciones de negocio siguen en el llamador. |
| `AtelierLooksStore` | Almacén privado de dispositivo por hash del perfil. JSON v1 con hasta ocho combinaciones, clave por capa y `id` del diseño. Limpia IDs obsoletos y conflictos durante la carga. Guardar una combinación registra una previsualización y no concede propiedad. |
| `PetAvatarView.previewAccessories` | Parámetro opcional de render. Las capas de espalda se dibujan detrás del cuerpo. Las demás comparten la pose y transformación animada del cuerpo. La ruta habitual del avatar sigue usando su accesorio canónico. |

Quedan fuera del modelo de equipamiento canónico las combinaciones de varias piezas de ropa, varios accesorios a la vez en otras pantallas y una habitación equipada y compartida. Su activación requeriría introducir un contrato explícito para validar propiedad, compatibilidad y persistencia de cada capa. Los conjuntos actuales se recuperan desde el mismo dispositivo y perfil.

## Aplicar los cambios

Desde la rama de integración indicada, aplicar el parche entregado después de comprobarlo con `git apply --check cambios.patch`, o crear una rama independiente y seleccionar los commits de esta rama del más antiguo al más reciente. Si se integran los tres proyectos en conjunto, resolver las entradas anexas de `DEVELOPMENT_LOG.md` preservándolas y revisar el diff final de navegación.
