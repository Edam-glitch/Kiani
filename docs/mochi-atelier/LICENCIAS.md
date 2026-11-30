# Recursos y licencias de Atelier Mochi

| Recurso | Origen y alcance |
|---|---|
| Ilustración de Mochi, pieles, cabello, prendas, accesorios y emotes | Implementaciones propias del repositorio Kiani y sus recursos ya integrados. Se conserva el origen del proyecto. No hay extracción ni copia del arte de referencias. |
| Catálogo local | Subconjunto de `docs/catalog/mochi-v2.json` y `docs/catalog/mochi-collections-v3.json`. Incluye 40 prendas, 40 accesorios, 25 estilos de cabello, 20 colores, 15 pieles, 30 emotes, 6 muebles y 10 colecciones. No entra en el catálogo de venta por sí mismo. |
| Cama nube, escritorio, estantería, planta, telescopio y microscopio | Ilustraciones originales del módulo, editables como funciones con coordenadas normalizadas y colores en `AtelierFurniture.kt`. |
| Acciones sonoras | Se llama a `MochiAudio` de Kiani, con configuración existente. Los tres audios preexistentes de Kenney tienen atribución y hashes en `docs/mochi-asset-licenses.md`. No se agrega audio de Roblox ni Pou. |
| Jetpack Compose y dependencias | Se mantiene el conjunto declarativo de la rama base. Atelier no agrega paquetes ni requiere motor 3D, SDK de comercio o backend ajeno. |
| Godot Shop & Vendor Kit | Evaluado por catálogo, inventario, filtros y dependencias. MIT para el código revisado, con Inventory Kit y Godot 4.5 en la referencia y arte del ejemplo sujeto a sus términos propios. Kotlin y el contrato de inventario de Kiani cubren el flujo que se integra. No se incorpora. <https://github.com/BennyTheHeal/godot-shop-vendor-kit> |
| Kenney Furniture Kit | Candidato CC0 de muebles 3D; las seis piezas del módulo necesitan representación de escritorio bidimensional que acompaña al estilo de Mochi. No se incorpora. <https://kenney.nl/assets/furniture-kit> |

La distribución de fuentes y recursos de este módulo sigue los términos y la autorización del titular de Kiani. Este inventario aporta procedencia para los cambios y los recursos reutilizados en el vestidor. El inventario de licencias de toda la aplicación es una revisión independiente.
