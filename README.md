# Copiloto (TEA)

App Android para acompañar el día a día de una persona autista: qué está pasando ahora,
qué sigue, rutinas paso a paso, tareas divididas en pasos pequeños y un espacio para
tomarse una pausa. Los padres administran el calendario desde su propia sección.

Todo se guarda en el teléfono. No necesita internet ni cuenta.

## Qué tiene

**Bienvenida (primera vez)**
- Cuatro preguntas, una por pantalla: nombre, a qué hora se despierta, a qué hora se duerme y edad.
- El horario de *Mi día* va de la hora en que se despierta a la hora en que se duerme.

**Mi día**
- Tarjetas *Ahora / Después* con la actividad actual y la siguiente (y en cuántos minutos empieza).
- La rutina que toca según la hora (mañana, tarde o noche), mostrando solo el siguiente paso.
- **Hora por hora**: de la hora en que se despierta a la hora en que se duerme (o más si hay actividades fuera de ese horario), con la hora
  actual resaltada. Las horas que ya pasaron se esconden y se pueden volver a mostrar.
- Pendientes del día y los que se quedaron atrasados.
- Botón grande de **Tomarme una pausa**.

**Tareas**
- Crear, editar y borrar tareas con fecha opcional.
- Horario opcional (hora de inicio y de fin) y cuatro preguntas para preparar la tarea:
  *¿Dónde es?*, *¿Qué tengo que llevar?*, *¿Qué va a pasar?* y *¿Con quién voy a ir?*.
  Las respuestas se ven al abrir la tarea, y las tareas de hoy con hora aparecen en *Mi día → Hora por hora*.
- Cada tarea se divide en pasos. El modo *Un paso a la vez* muestra solo el paso actual a pantalla completa.

**Rutinas**
- Rutinas de mañana, tarde y noche con sus pasos en orden. Se desmarcan solas cada día.
- Vienen dos de ejemplo la primera vez; se pueden editar o borrar.

**Padres (calendario)**
- Vista mensual. Tocar un día muestra sus actividades.
- **Agregar, modificar y eliminar** actividades: tipo (escuela, terapia, médico, familia, otro),
  hora de inicio y fin, lugar, "qué necesita saber o llevar" y aviso previo.
- Al crear se puede repetir cada semana (4, 8 o 12 semanas). Cada repetición queda independiente.
- PIN opcional de 4 números (en Ajustes, el engrane de arriba).
- Las actividades llegan como notificación antes de empezar, para anticipar el cambio.

**Pausa**
- Ejercicios: *Oler la flor, soplar la vela*, *Respiración de globo*, *Respiración cuadrada* y *Solo descansar*.
- Duración de 1, 2, 3 o 5 minutos. Círculo que crece y se encoge al ritmo de la respiración.
- Vibración suave al cambiar de fase (se puede apagar en Ajustes).
- Al final pregunta cómo se siente la persona.

## Cómo abrirlo

1. Instalar [Android Studio](https://developer.android.com/studio) (Ladybug o más nuevo).
2. *File → Open* y elegir la carpeta `CopilotoTEA`.
3. Esperar a que termine de sincronizar Gradle (la primera vez descarga dependencias).
4. Conectar el teléfono y presionar *Run*.

Requisitos: Android 8.0 o más nuevo (minSdk 26).

### Instalar en un Samsung

1. *Ajustes → Acerca del teléfono → Información de software* y tocar 7 veces *Número de compilación*.
2. *Ajustes → Opciones de desarrollador →* activar *Depuración USB*.
3. Conectar por cable, aceptar el aviso en el teléfono y darle *Run* en Android Studio.

Para generar un APK y pasarlo directo: *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.

### Para que los avisos lleguen a tiempo en Samsung

Samsung es agresivo cerrando apps en segundo plano. Conviene:

- *Ajustes → Batería → Límites de uso en segundo plano* → agregar Copiloto a **Apps que nunca entran en suspensión**.
- *Ajustes → Aplicaciones → Copiloto → Batería* → **Sin restricciones**.
- Si en Ajustes de la app aparece el aviso de "Alarmas y recordatorios", activarlo.

**Más → Configuración**
- Cambiar nombre, edad, "me despierto", "me duermo" y el tamaño del texto (Normal, Grande, Muy grande),
  con vista previa. El tamaño se aplica a toda la app.
- Tipo de aviso (sonido y vibración, o solo vibración) y avisos al empezar y al terminar.

**Avisos**
- Unos minutos antes (solo calendario, opcional por actividad), **al empezar** y **al terminar**
  cada actividad del calendario o tarea con hora. El de "terminó" dice qué sigue después.
- En *Más → Configuración* se elige **Sonido y vibración** o **Solo vibración**, y si se avisa al
  empezar y/o al terminar. Hay un botón para probar el aviso.
- Usa dos canales de notificación (con sonido y sin sonido), porque Android no deja cambiar el
  sonido de un canal ya creado.

**Más → Mi semana**
- Resumen de lunes a domingo: tareas terminadas, rutinas completas, actividades del calendario
  que ya pasaron y pausas tomadas.
- Barras por día y la lista de lo que se hizo cada día. Con las flechas se ven semanas anteriores.
- Se guarda un año de historial.

## Estructura

```
app/src/main/java/com/copiloto/tea/
├── CopilotoApp.kt, MainActivity.kt
├── data/       Modelos, guardado en JSON (Almacen) y serialización
├── avisos/     Alarmas y notificaciones antes de cada actividad
└── ui/
    ├── bienvenida/  midia/  tareas/  rutinas/  padres/  pausa/  mas/
    ├── comun/  componentes y formatos de fecha compartidos
    └── theme/  colores tranquilos, claro y oscuro
```

Kotlin + Jetpack Compose + Material 3. Sin base de datos: un archivo `copiloto.json` en el
almacenamiento interno de la app, escrito de forma atómica.

## Pendiente / siguientes pasos

Comparado con el plan original de 4 meses, esta versión cubre la parte local (rutinas, tareas,
calendario, recordatorios, pausa). Falta:

- El asistente con IA (conversación, reorganizar el día, resumen diario y semanal).
- Sincronización entre dispositivos y versión web.
- Exportar/importar respaldo del JSON.
- Pictogramas o fotos en los pasos de las rutinas.

Esta app es una herramienta de apoyo y organización. No sustituye la orientación de
profesionales de la salud ni de terapeutas.
