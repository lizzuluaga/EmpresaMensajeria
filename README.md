# 📦 EnviaYa — App móvil para una empresa de mensajería

Aplicación Android desarrollada con **Kotlin** y **Jetpack Compose** para la asignatura *Desarrollo de Aplicativos Móviles*. EnviaYa es una empresa de mensajería y paquetería con servicios nacionales, internacionales, bodega y entregas especiales.

**Autor:** Lizeth Paola Zuluaga
**Repositorio:** https://github.com/lizzuluaga/EmpresaMensajeria
**Video demostrativo:** https://youtu.be/ZMrfp8OwSaI?si=ILkrC_KvwbOnSn6_
**APK instalable:** [`apk/EnviaYa.apk`](apk/EnviaYa.apk)

---

## 1. Descripción, problema y propuesta de valor

**El problema.** En una empresa de mensajería pequeña, el cliente suele tener que llamar o escribir para saber cuánto cuesta un envío, cuándo llega o dónde está su paquete. Quien guarda mercancía en bodega no sabe qué tiene almacenado, y los reclamos se pierden entre llamadas y correos. Del lado de la empresa, los envíos, contratos y mensajes quedan dispersos.

**La propuesta de valor.** EnviaYa reúne todo en una sola app:

- El cliente **cotiza** cualquier servicio con el desglose de la tarifa y una **fecha estimada de entrega que tiene en cuenta los festivos de Colombia**.
- Puede **solicitar el envío** con una **foto del paquete** como evidencia y **rastrearlo** con su número de guía.
- Si contrata **bodega**, crea su cuenta y administra el **inventario** de lo que tiene guardado.
- Envía **consultas, reclamos y sugerencias**, y ve la respuesta de la empresa en la misma app.
- El **administrador** tiene un panel con estadísticas, envíos, clientes, contratos y mensajes.

## 2. Funcionalidades principales

| Funcionalidad | Qué hace |
|---|---|
| **Nuestros servicios** | Lista de servicios con buscador en vivo. |
| **Cotizar** | Formulario que cambia según el servicio (con destino, internacional, local o bodega), con validaciones, desglose y **entrega estimada en días hábiles** (omite fines de semana y festivos). |
| **Solicitar envío** | Remitente y destinatario, **foto obligatoria del paquete** con la cámara, y creación del envío con una guía nueva (`EY` + número). |
| **Contratar bodega** | Guarda o reutiliza al cliente por documento y crea un contrato ACTIVO. Luego el cliente puede crear su cuenta. |
| **Rastrea tu pedido** | Estado, barra de progreso, línea de tiempo con los movimientos reales y la foto del paquete. |
| **Iniciar sesión / Registrarse** | Cliente (documento y contraseña) o administrador (usuario y contraseña). La sesión se recuerda al cerrar la app. |
| **Mi bodega** (cliente) | Sus contratos y, en cada uno, el **inventario con CRUD de artículos**. |
| **Panel admin** | Pestañas *Resumen* (estadísticas), *Envíos*, *Clientes* y *Mensajes*, con búsqueda, filtros por estado, edición, cambio de estado y eliminación. Cambiar el estado de un envío crea un movimiento automáticamente. |
| **Contáctanos** | Canales de atención (llamada, WhatsApp, correo, mapa) y **formulario de mensajes conectado a la API propia** (crear, ver, editar y cancelar). |
| **Cámara + sensor de luz** | Foto del paquete con linterna, aviso de poca luz según el sensor de luz ambiental. |

## 3. Tecnologías y arquitectura

- **Lenguaje y UI:** Kotlin, Jetpack Compose, Material 3, tipografía Poppins, Navigation Compose con menú lateral.
- **Arquitectura MVVM:** pantallas sin estado que reciben valores y callbacks, ViewModels con `StateFlow` y repositorios que hablan con Room o con la API.
- **Persistencia local:** Room (con KSP) y DataStore para la sesión.
- **Red:** Retrofit 3 + Gson (API propia en MockAPI y API pública Nager.Date).
- **Cámara:** CameraX (preview, captura y linterna).
- **Sensor:** `SensorManager` con el sensor de luz (`TYPE_LIGHT`).
- **Pruebas unitarias:** JUnit (cálculo de entrega, nivel de luz y validación de guía).

### Estructura de carpetas

```
com.example.empresamensajeria
├── MainActivity.kt          # crea repositorios y factories de ViewModel
├── EnviaYaApplication.kt    # base de datos y repositorios de la app
├── camera/                  # panel de cámara (CameraX + linterna + aviso de luz)
├── sensors/                 # lectura del sensor de luz y umbrales
├── data/
│   ├── local/               # Room: entity/, dao/, relation/ y EnviaYaDatabase
│   ├── remote/              # Retrofit: RetrofitClient, ApiService y DTOs
│   ├── repository/          # repositorios (Room y API)
│   ├── model/               # modelos de dominio (Mensaje, Festivo, validación de guía)
│   ├── entrega/             # cálculo de la fecha estimada de entrega
│   └── session/             # sesión guardada con DataStore
├── navigation/              # rutas y NavHost
└── ui/
    ├── components/          # componentes reutilizables
    ├── screens/             # una pantalla por archivo
    ├── viewmodel/           # ViewModels y sus factories
    └── theme/               # colores, tema y tipografía
```

## 4. API propia (MockAPI)

**URL:** https://6b124b87346a7b14ea74cbdf.mockapi.io/mensajes

Guarda los mensajes de *Contáctanos* (consultas, reclamos y sugerencias). Cada registro tiene:

| Campo | Descripción |
|---|---|
| `id` | Lo asigna MockAPI |
| `tipo` | `CONSULTA`, `RECLAMO` o `SUGERENCIA` |
| `guia` | Guía del envío relacionado (obligatoria en reclamos y cuando no hay sesión) |
| `usuarioId` | Documento del cliente con sesión (vacío si se envió sin sesión) |
| `nombre` | Nombre de quien escribe |
| `contacto` | Correo o teléfono |
| `mensaje` | Texto del mensaje |
| `estado` | `ABIERTO`, `EN_REVISION` o `RESUELTO` |
| `respuesta` | Respuesta de EnviaYa (la escribe el administrador) |
| `fecha` | Fecha de creación en milisegundos |

**Quién hace cada operación:**

| Operación | Dónde |
|---|---|
| **GET** `/mensajes?usuarioId=` | Contáctanos → "Mis mensajes" del cliente con sesión |
| **GET** `/mensajes?guia=` | Contáctanos sin sesión → consultar mensajes por número de guía |
| **GET** `/mensajes` | Panel admin → pestaña *Mensajes* (con filtro por estado) |
| **POST** `/mensajes` | Contáctanos → enviar un mensaje nuevo |
| **PUT** `/mensajes/{id}` | Cliente: editar su mensaje mientras está *Abierto*. Admin: cambiar el estado y escribir la respuesta |
| **DELETE** `/mensajes/{id}` | Cliente: cancelar su mensaje mientras está *Abierto*. Admin: eliminar un mensaje |

Antes de enviar, la guía se valida contra Room: debe existir y, si ya fue entregada, no pueden haber pasado más de 15 días. Si la API falla, la pantalla muestra el error con un botón **Reintentar**.

## 5. API pública Nager.Date (festivos de Colombia)

**Endpoint:** `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CO`

Se usa en **Cotizar** para calcular la **fecha estimada de entrega en días hábiles**. Se saltan los sábados, los domingos y los festivos de Colombia que devuelve la API, y cuando la fecha se corre por un festivo la tarjeta lo indica ("Se omitió el festivo…"). Los festivos de cada año se guardan en una caché en memoria, así no se piden de nuevo en cada cotización. Si no hay internet, la cotización **no se bloquea**: la tarjeta de entrega muestra el error con el botón **Reintentar**, y el resto del formulario sigue funcionando.

## 6. Qué guarda Room

Base de datos `enviaya.db` (versión 2, con migración de la 1 a la 2 que conserva los datos):

| Tabla | Contenido |
|---|---|
| `clientes` | Documento (clave), nombre, teléfono y contraseña (vacía hasta que el cliente se registra) |
| `contratos_bodega` | Contratos de bodega: espacio, días, valor, fecha de inicio y estado (ACTIVO, FINALIZADO, CANCELADO) |
| `articulos` | Inventario de cada contrato: nombre, descripción, cantidad y fecha de ingreso |
| `envios` | Envíos con su guía, remitente, destinatario, origen, destino, servicio, peso, valor y estado |
| `movimientos` | Línea de tiempo de cada envío (fecha, ubicación y descripción) |
| `administradores` | Usuarios administradores |
| `fotos_envio` | Ruta de la foto del paquete de cada guía |

La sesión iniciada (rol, identificador y nombre) se guarda con **DataStore** y se recuerda hasta que se cierra la sesión.

## 7. Cámara y sensor de luz

**Cámara.** Al solicitar un envío, la app pide una **foto del paquete** como evidencia de cómo se entregó. La cámara usa **CameraX** con vista previa a pantalla completa, botón de captura y **linterna**. El botón de linterna se oculta si el teléfono no tiene flash. El permiso de cámara se pide al abrirla; si se niega definitivamente, se ofrece el botón **"Abrir ajustes"**. Después de tomar la foto se elige **"Usar foto"** o **"Repetir"**. La foto se guarda en la carpeta de imágenes privada de la app (`EnviaYa_<fecha>.jpg`) y su ruta queda en Room, asociada a la guía. Por eso **se puede recuperar** después: aparece en *Rastrea tu pedido* y en el panel del administrador, y se puede ampliar al tocarla. Las fotos que quedan sin envío (por ejemplo, si se cerró la app a mitad de la cotización) se borran solas. Al eliminar un envío también se borra su foto.

**Sensor de luz.** Mientras la cámara está abierta, la app lee el **sensor de luz ambiental** y muestra la lectura en vivo ("Luz: N lx"):

- Por debajo de **15 lux** aparece el aviso naranja **"Iluminación baja"**, que recuerda que el sensor está en la parte superior frontal del teléfono, y el botón de linterna parpadea para sugerir encenderla.
- El aviso se quita cuando la luz supera los **30 lux**. Los dos umbrales distintos evitan que el aviso parpadee cuando la luz está justo en el límite.
- Con la linterna encendida se muestra **"Flash encendido · listo para la foto"**.

El sensor se registra solo mientras la pantalla está visible (`ON_START` / `ON_STOP`) para no gastar batería. Si el teléfono no tiene sensor de luz, se informa con "Sensor de luz no disponible".

## 8. Usuarios de prueba

Se crean automáticamente la primera vez que se abre la app (al crearse la base de datos):

| Usuario | Contraseña | Rol | Datos |
|---|---|---|---|
| `admin` | `admin123` | Administrador | Pestaña *Administrador* del inicio de sesión. Ve todos los clientes, contratos, envíos y mensajes. |
| `1012345678` | `maria123` | Cliente (María Rodríguez) | Cuenta ya creada. Bodega *Pequeño* por 60 días (ACTIVO) con 3 artículos: cajas de libros, bicicleta y ropa de temporada. |
| `1001234567` | *(se crea con "Registrarse")* | Cliente (Cliente Prueba) | Habilitado pero **sin cuenta**: sirve para probar el registro. Bodega *Mediano* por 30 días (ACTIVO), sin artículos. |

> Si la app ya estaba instalada de una versión anterior, la base de datos no se vuelve a crear. Para tener estos usuarios, borra los datos de la app (*Ajustes → Apps → EnviaYa → Almacenamiento → Borrar datos*) o desinstálala e instala de nuevo el APK.

## 9. Guías de ejemplo

| Guía | Ruta | Servicio | Estado | Útil para probar |
|---|---|---|---|---|
| `EY1001` | Pereira → Bogotá | Envío nacional | En tránsito | Rastreo con varios movimientos |
| `EY1002` | Medellín → España | Envío internacional | Recibido | Rastreo internacional |
| `EY1003` | Bogotá → Cali | Entrega especial | Entregado (hace más de 15 días) | Contáctanos rechaza un reclamo con esta guía (vencida) |
| `EY1004` | Manizales | Recolección a domicilio | Pendiente | Cambiar estados desde el panel admin |
| `EY1005` | Cali → Barranquilla | Envío nacional | En tránsito | Rastreo y mensajes con guía válida |

Una guía inventada (por ejemplo `EY9999`) sirve para ver el mensaje de guía inexistente.

## 10. Cómo probar cada requisito

### CRUD remoto (API propia)
1. Inicia sesión como `1012345678` / `maria123` y abre **Contáctanos** desde el menú lateral.
2. **POST:** elige *Consulta*, escribe un mensaje (la guía es opcional con sesión) y envíalo. Aparece la confirmación y el mensaje en **"Mis mensajes"** (**GET**).
3. **PUT:** toca **Editar** en ese mensaje, cambia el texto y guarda.
4. **DELETE:** toca **Cancelar** en otro mensaje y confirma.
5. Cierra sesión, entra como `admin` / `admin123` → **Panel admin → Mensajes**. Filtra por estado, abre el mensaje, cámbialo a *En revisión* o *Resuelto*, escribe una respuesta y guarda (**PUT**). También puedes eliminar un mensaje (**DELETE**).
6. Vuelve a entrar como María: en "Mis mensajes" se ve el nuevo estado y la **respuesta de EnviaYa**. El mensaje ya no se puede editar ni cancelar.
7. Sin sesión, en Contáctanos se puede consultar por guía (por ejemplo `EY1005`). Un *Reclamo* con `EY1003` se rechaza porque la entrega tiene más de 15 días.
8. Puedes comprobar los cambios abriendo la URL de la API en el navegador.

### Festivos (Nager.Date)
1. Abre **Nuestros servicios → Envío nacional**, completa origen, destino, tamaño y peso, y toca **Calcular tarifa**.
2. La tarjeta **Entrega estimada** muestra la fecha en días hábiles. Si en el rango hay un fin de semana o un festivo, se salta y se indica ("Se omitió el festivo…").
3. Prueba con *Envío internacional* (8 días hábiles) para ver un rango más largo, que suele cruzar festivos.

### Persistencia con Room
1. Solicita un envío desde Cotizar (con su foto) y anota la guía nueva.
2. Contrata una bodega con un documento nuevo, o agrega artículos en Mi bodega.
3. **Cierra la app por completo** (quítala de recientes) y vuelve a abrirla.
4. La guía aparece en **Rastrea tu pedido**, y el contrato y los artículos siguen en Mi bodega y en el panel admin.
5. En el panel admin, cambia el estado de un envío: en Rastrear aparece un **movimiento nuevo** en la línea de tiempo.

### Inicio de sesión y cambio de usuario
1. **Registro:** Iniciar sesión → **Registrarse** con `1001234567` y una contraseña de 6 o más caracteres (con confirmación). Con un documento que no existe sale *"Tu documento no está habilitado…"*, y con `1012345678` sale *"Este documento ya tiene una cuenta. Inicia sesión."*
2. Entra como `1001234567`: **Mi bodega** muestra solo su contrato *Mediano*, sin artículos. Agrega un artículo y envía un mensaje en Contáctanos.
3. Cierra la app y ábrela: la sesión sigue iniciada (DataStore).
4. **Cerrar sesión** y entrar como `1012345678`: Mi bodega muestra solo el contrato *Pequeño* con sus 3 artículos, y en "Mis mensajes" solo aparecen los de María. No queda nada del usuario anterior.
5. Cierra sesión y entra como `admin`: se abre el **Panel admin**. Mi bodega, Inventario y Panel admin no aparecen en el menú lateral sin sesión.

### Sensor de luz
1. Cotiza un envío con destino (por ejemplo, Envío nacional) y, en la tarjeta *Foto del paquete*, toca **Tomar foto del paquete**.
2. Tapa con el dedo la parte superior frontal del teléfono (donde está el sensor): la lectura baja de 15 lux, sale el aviso **"Iluminación baja"** y el botón de linterna parpadea.
3. Enciende la linterna: aparece **"Flash encendido · listo para la foto"**.
4. Destapa el sensor: el aviso desaparece cuando la luz pasa de 30 lux.
   *(En el emulador: Extended controls → Virtual sensors → Additional sensors → Light.)*

### Cámara y foto recuperable
1. En la misma pantalla, acepta el permiso, toma la foto y elige **Usar foto** (o **Repetir**).
2. Completa remitente y destinatario y solicita el envío. Anota la guía.
3. Cierra la app y vuelve a abrirla. En **Rastrea tu pedido** busca esa guía: aparece la sección **"Foto del paquete"**, que se puede ampliar.
4. Como `admin`, en **Panel admin → Envíos** la tarjeta del envío muestra la miniatura de la foto.

### Pruebas sin conexión
1. Activa el **modo avión**.
2. **Contáctanos:** al cargar o enviar mensajes aparece el error con **Reintentar**. Desactiva el modo avión, toca **Reintentar** y se carga.
3. **Cotizar:** la tarifa se calcula igual. La tarjeta de entrega estimada muestra el error con **Reintentar** y no bloquea la solicitud del envío. Si ese año ya se había consultado, usa los festivos en caché.
4. **Room y cámara funcionan sin internet:** rastrear guías, iniciar sesión, Mi bodega, inventario, panel admin y tomar fotos siguen funcionando.

### Pruebas unitarias
En Android Studio: clic derecho en `app/src/test` → **Run 'Tests in test'**, o en la terminal:
```
gradlew.bat testDebugUnitTest
```

## 11. Instalación

### Opción A — Instalar el APK
1. Descarga [`apk/EnviaYa.apk`](apk/EnviaYa.apk) en el teléfono (o cópialo por USB).
2. Ábrelo y, si Android lo pide, permite **instalar apps de origen desconocido** para el navegador o el administrador de archivos.
3. Pulsa **Instalar** y abre **EnviaYa**. Requiere Android 7.0 (API 24) o superior.
4. Con el emulador también puedes arrastrar el APK a la ventana, o usar `adb install apk/EnviaYa.apk`.

### Opción B — Ejecutar el proyecto en Android Studio
1. Clona el repositorio:
   ```bash
   git clone https://github.com/lizzuluaga/EmpresaMensajeria.git
   ```
2. Abre la carpeta en **Android Studio** (versión reciente, con el SDK de Android instalado).
3. Espera a que termine la sincronización de Gradle (*Sync*).
4. Selecciona un emulador o un teléfono con depuración USB y pulsa **Run ▶**.
5. Para generar el APK: **Build → Generate App Bundles or APKs → Generate APKs**, o `gradlew.bat assembleDebug`. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`.

## 12. Capturas de pantalla (primera versión)

| Servicios | Menú lateral | Buscador |
|---|---|---|
| ![Servicios](capturas/01-servicios.png) | ![Menú](capturas/02-menu.png) | ![Buscador](capturas/03-buscador.png) |

| Cotizar | Resultado | Rastreo |
|---|---|---|
| ![Cotizar](capturas/04-cotizar.png) | ![Resultado](capturas/05-resultado.png) | ![Rastreo](capturas/06-rastreo.png) |

| Contáctanos | Iniciar sesión | Modo oscuro |
|---|---|---|
| ![Contacto](capturas/07-contacto.png) | ![Login](capturas/08-login.png) | ![Oscuro](capturas/09-oscuro.png) |

## 13. Créditos

- Tipografía **Poppins** (Google Fonts, licencia SIL OFL).
- Festivos de Colombia: [Nager.Date](https://date.nager.at).
- El logo y las ilustraciones de los servicios fueron generados con herramientas de inteligencia artificial (Gemini).
- Se usó asistencia de inteligencia artificial como apoyo en el desarrollo; el código fue revisado y probado por la autora del proyecto.
