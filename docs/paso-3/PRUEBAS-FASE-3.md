# Registro de pruebas de fase 3 · Code 2

12 de diciembre de 2026. Base [c97cd2bd6d8ac61960762631564e71f5cbb59eb6](https://github.com/Edam-glitch/Kiani/commit/c97cd2bd6d8ac61960762631564e71f5cbb59eb6). Commit probado de código y pruebas [99f5dc4817286da4fd6341234a28cac2c1584bbf](https://github.com/Edam-glitch/Kiani/commit/99f5dc4817286da4fd6341234a28cac2c1584bbf), árbol Git `dca677c9660295378bb59934015e139766ffac8c`. El siguiente commit solo incorpora estas seis guías. Registro de rama independiente de `DEVELOPMENT_LOG.md`.

## Resultados observados

| Ejecución | Aprobadas | Fallidas | Errores | Omitidas |
|---|---:|---:|---:|---:|
| Pruebas de aplicación previas al perfil | 164 | 0 | 0 | 0 |
| Fases 1 y 2 del perfil, sin sustituir pruebas | 33 | 0 | 0 | 0 |
| [AsyncProfileSessionTest](../../app/src/test/java/com/example/ui/pedagogy/profile/AsyncProfileSessionTest.kt) | 12 | 0 | 0 | 0 |
| [AsyncProfileExperienceTest](../../app/src/test/java/com/example/ui/pedagogy/profile/AsyncProfileExperienceTest.kt) | 2 | 0 | 0 | 0 |
| [ProfileEntryPolicyTest](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileEntryPolicyTest.kt) | 2 | 0 | 0 | 0 |
| [LearningProfileOutputTest](../../app/src/test/java/com/example/domain/pedagogy/profile/LearningProfileOutputTest.kt) | 4 | 0 | 0 | 0 |
| **Gradle, 55 clases** | **217** | **0** | **0** | **0** |
| Reglas en emulador local con Node | 33 | 0 | 0 | 0 |

**250 casos distintos aprobados**. De ellos, 20 son nuevos. Las 46 pruebas repetidas sin permiso de red, las 16 situaciones de la [matriz](MATRIZ-INTERRUPCIONES.md) y los recorridos generados dentro de una prueba no se suman otra vez.

- La ejecución de Gradle terminó con `BUILD SUCCESSFUL` y 33 tareas ejecutadas. Se contaron los XML de JUnit. Hay 53 casos del perfil en diez clases, siete de ellos de interacción Compose.
- Se verificaron las 105 tarjetas, las 24 preguntas en 12 posiciones históricas, los 3.456 patrones de recorrido en el núcleo y su proyección E1, las quince estrategias existentes, los checkpoints P1, las omisiones, el historial y la comparación. Se conservaron las pruebas de contraste, teclado y texto ampliado.
- [SimulatedProfileStore](../../app/src/test/java/com/example/ui/pedagogy/profile/SimulatedProfileStore.kt) contiene el único almacén asíncrono de ensayo. Los puntos de espera permiten observar antes y después del compromiso. Para 12 envíos simultáneos del mismo marco se obtuvo una respuesta confirmada.
- El emulador local de reglas se ejecutó sin credenciales contra `demo-kiani` en `127.0.0.1:8185`, con copias de las reglas y pruebas del repositorio sin cambios. El proceso se detuvo. Como en fase 2, hubo denegaciones que mencionan el límite de 1.000 expresiones. El rechazo esperado pasó, pero el motivo concreto de cada rechazo requiere revisión del responsable de reglas.

## Reproducción

Entorno de trabajo temporal fuera del repositorio. JDK 21, Gradle 9.3.1, Android SDK 36.1, build-tools 36.0.0, Robolectric 4.16.1 con API 36 y JUnit 4.13.2. La preparación descargó herramientas y dependencias de compilación. El comando de la suite completa no impuso aislamiento de red.

```bash
gradle :app:testDebugUnitTest --max-workers=3 --no-configuration-cache --no-build-cache
python3 - <<'PY'
from pathlib import Path
from xml.etree import ElementTree as ET
files = list(Path("app/build/test-results/testDebugUnitTest").glob("TEST-*.xml"))
for group in (files,[f for f in files if '.pedagogy.profile.' in f.name]):
    print(len(group), {k: sum(int(ET.parse(f).getroot().get(k, 0)) for f in group)
                       for k in ("tests", "errors", "failures", "skipped")})
for f in group:
    print(f.stem.split('.')[-1], ET.parse(f).getroot().get('tests'))
PY
```

Con el classpath de pruebas ya compilado, se lanzaron en otra JVM las ocho clases de dominio y presentación lógica mediante `org.junit.runner.JUnitCore`. Se usaron `-Djava.security.manager` y `-Djava.security.policy==file:/ruta/local.policy`. La política concedió lectura del directorio de trabajo y propiedades, acceso a miembros declarados, reflexión, acceso y asignación del cargador de clases y control de hilos y grupos. Ningún permiso de socket. Pasaron **46 de 46**. Security Manager está deprecado y solo fue un instrumento temporal de prueba. [Reproducción del emulador local](VERIFICACION.md).

## Incidencias, comprobaciones estáticas y límites

- El primer arranque no reconoció la plataforma del SDK extraída. Se verificó el checksum de la distribución y se incorporaron sus metadatos oficiales de paquete en el SDK temporal. Gradle advirtió de la ausencia de Platform-Tools y de `google-services.json`. La configuración existente permitió completar las pruebas locales. No se crearon credenciales.
- La primera ejecución aislada se interrumpió al impedir la política de prueba asignar el cargador de clases a las corrutinas. Se permitió `setContextClassLoader` en esa JVM y se completó la ejecución todavía sin sockets. No quedaron pruebas fallidas.
- Se comprobó el alcance del diferencial y `git diff --check`. No se cambiaron el banco, la codificación P1, las permutaciones E1, los archivos compartidos, los workflows ni Gradle. Se revisaron los filtros de ramas de envío. No se generó APK.
- `compile_applet` no está disponible. No se ejecutó instrumentación ni prueba en un dispositivo. Quedan pendientes Room real, proveedor criptográfico, manipulación del cifrado, muerte del proceso Android, sincronización, registro y navegación integrados, TalkBack, voz, giro real y rendimiento en hardware. No se ha probado una clase generada por IA ni se ha implementado el siguiente paso.

## Inventario de los 19 archivos del diferencial

| Directorio | Nuevos | Actualizados |
|---|---|---|
| [Dominio](../../app/src/main/java/com/example/domain/pedagogy/profile/) | `LearningProfileOutput.kt` | Ninguno |
| [Presentación](../../app/src/main/java/com/example/ui/pedagogy/profile/) | `ProfilePersistence.kt`, `ProfileEntryPolicy.kt` | `ProfileSession.kt`, `ProfileExperience.kt`, `ProfileQuestions.kt`, `ProfileContent.kt`, `ProfileResults.kt` |
| [Pruebas de dominio](../../app/src/test/java/com/example/domain/pedagogy/profile/) | `LearningProfileOutputTest.kt` | Ninguno |
| [Pruebas de presentación](../../app/src/test/java/com/example/ui/pedagogy/profile/) | `AsyncProfileSessionTest.kt`, `AsyncProfileExperienceTest.kt`, `SimulatedProfileStore.kt`, `ProfileEntryPolicyTest.kt` | Ninguno |
| [Documentación](./) | [PREINTEGRACION-FASE-3.md](PREINTEGRACION-FASE-3.md), [CONTRATO-PERSISTENCIA.md](CONTRATO-PERSISTENCIA.md), [CONTRATO-SALIDA-KALE.md](CONTRATO-SALIDA-KALE.md), [MATRIZ-INTERRUPCIONES.md](MATRIZ-INTERRUPCIONES.md), `PRUEBAS-FASE-3.md`, [PLAN-INTEGRACION-FINAL.md](PLAN-INTEGRACION-FINAL.md) | Ninguno |

**Estado del plan** — Pasos 1 y 2 certificados, 10 restantes. El paso 2.5 sigue con Code Prime. Paso 3 en preintegración, sin certificar. La prioridad es acordar una integración reversible y sus pruebas. Continuar con paso 3.
