# Paridad funcional de Atelier Mochi

La referencia documentada es el catálogo Roblox y los procedimientos públicos de edición de avatar. El taller conserva la anatomía y el arte de Mochi junto con una pantalla propia. Los procedimientos de Pou aportan una referencia secundaria de la relación entre mascota y personalización. Las acciones se prueban sobre Kiani y las referencias se estudian a través de sus flujos públicos.

| Función de referencia | Comportamiento esperado | Implementación Kiani | Evidencia y prueba | Diferencia pendiente |
|---|---|---|---|---|
| Catálogo con exploración de artículos | Buscar por nombre, delimitar el catálogo y ver miniatura | Búsqueda insensible a tildes, categoría anatómica, colección, adquiridos, orden por nombre, miniatura dibujada en el propio Mochi | `AtelierModelTest`; prueba Compose de búsqueda y ficha | El catálogo local no incluye todo el catálogo planeado de Kiani. Algunos diseños heredados comparten construcción y se usan de manera explícita veinte colores como opciones de color. |
| Editor de avatar | Agregar, ver y quitar accesorios, estilo y color | Ranuras de cuerpo, cabello, prenda, cabeza, cara, cuello, espalda, escenografía y emote. Orden de capas y regla para cascos opacos. | `AtelierModelTest`; prueba de render de seis capas | La vista previa acepta una prenda completa por conjunto. No hay ranuras independientes de parte superior, inferior y calzado, ni un rig de vértices por prenda. |
| Ver el avatar con poses y expresiones | Probar cómo se compone la indumentaria | Reutiliza el avatar animado de Mochi y el tiempo de animación de emotes. Las capas de espalda se componen detrás de la silueta. | Captura de prueba de render con vista estática; código de animación existente | Queda inspección en dispositivo físico de cruces y deformaciones en todas las combinaciones, etapas y movimientos. |
| Artículos de colección | Mostrar artículos vinculados por tema | Diez colecciones validan IDs del catálogo. Seis muebles pintados en Canvas como atrezo del set. | Test de carga y render con telescopio | La escenografía del vestidor es una capa y no un editor de habitaciones. |
| Inventario y adquisición | Ver propiedad, solicitar compra oficial y equipar | Usa el inventario filtrado por perfil y precio existente. Busca, abre una ficha, muestra el precio y exige confirmación antes de delegar el evento de compra. | Prueba Compose de confirmación y callback. El flujo se prueba sin dinero ni servidores. | La persistencia de la compra/equipamiento completo depende del contrato de negocio previo. No se simula compra real ni se validan transacciones con dinero. |
| Vestuarios recuperables | Guardar y volver a abrir combinaciones | Ocho conjuntos por perfil con escritura local, eliminación y validación de IDs | Prueba de guardado, recuperación y separación de perfiles | Sin sincronización entre dispositivos. El equipamiento canónico sigue con el accesorio actual de Kiani. |
| Soporte offline | Explorar y conservar un conjunto sin conexión | Catálogo empaquetado, miniaturas Compose con scroll perezoso, SharedPreferences y audio reutilizado | Prueba Android en host sin backend del juego | Falta prueba en modo avión tras instalación completa y reinicio de una compilación firmada. |

## Fuentes de comportamiento

- Categorías y exploración pública del catálogo de Roblox. <https://www.roblox.com/catalog>
- Procedimiento oficial de colocar o retirar artículos y cambiar el tono de piel del avatar. <https://en.help.roblox.com/hc/en-us/articles/203313600-Browser-Customizing-Your-Avatar>
- Experiencia con mascota de Pou. <https://www.pou.me/>
