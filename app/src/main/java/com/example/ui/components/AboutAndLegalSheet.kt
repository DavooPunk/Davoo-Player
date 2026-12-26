package com.example.ui.components

import com.example.R
import androidx.compose.ui.res.stringResource
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig

private enum class AboutSheetSection(val labelRes: Int, val tag: String) {
    ABOUT(R.string.label_about, "about_tab_about"),
    LEGAL(R.string.label_legal, "about_tab_legal"),
    LICENSES(R.string.label_licenses, "about_tab_licenses"),
    CHANGELOG(R.string.label_changelog, "about_tab_changelog")
}

@Immutable
private data class OpenSourceNotice(
    val libraryRes: Int,
    val authorRes: Int,
    val licenseRes: Int,
    val purposeRes: Int
)

@Immutable
private data class ChangelogRelease(
    val version: String,
    val tag: String,
    val items: List<String>,
    val versionRes: Int? = null,
    val itemResources: List<Int> = emptyList()
)

private const val SUPPORT_EMAIL = "davidmarin2704@gmail.com"

private val openSourceNotices = listOf(
    OpenSourceNotice(
        libraryRes = R.string.oss_media3_library,
        authorRes = R.string.oss_android_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_media3_purpose
    ),
    OpenSourceNotice(
        libraryRes = R.string.oss_compose_library,
        authorRes = R.string.oss_android_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_compose_purpose
    ),
    OpenSourceNotice(
        libraryRes = R.string.oss_room_library,
        authorRes = R.string.oss_android_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_room_purpose
    ),
    OpenSourceNotice(
        libraryRes = R.string.oss_material_icons_library,
        authorRes = R.string.oss_google_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_material_icons_purpose
    ),
    OpenSourceNotice(
        libraryRes = R.string.oss_coil_library,
        authorRes = R.string.oss_coil_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_coil_purpose
    ),
    OpenSourceNotice(
        libraryRes = R.string.oss_okhttp_library,
        authorRes = R.string.oss_square_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_okhttp_purpose
    ),
    OpenSourceNotice(
        libraryRes = R.string.oss_kotlin_library,
        authorRes = R.string.oss_jetbrains_author,
        licenseRes = R.string.oss_apache_license,
        purposeRes = R.string.oss_kotlin_purpose
    )
)

private val changelogReleases = listOf(
    ChangelogRelease(
        version = "v2.3.2",
        tag = "Actual",
        items = emptyList(),
        versionRes = R.string.changelog_232_version,
        itemResources = listOf(
            R.string.changelog_232_visual_parity,
            R.string.changelog_232_options_menus,
            R.string.changelog_232_lyrics_mini,
            R.string.changelog_232_performance
        )
    ),
    ChangelogRelease(
        version = "v2.3.1",
        tag = "Anterior",
        items = emptyList(),
        versionRes = R.string.changelog_231_version,
        itemResources = listOf(
            R.string.changelog_231_categories,
            R.string.changelog_231_shuffle,
            R.string.changelog_231_artists,
            R.string.changelog_231_artist_split,
            R.string.changelog_231_byok,
            R.string.changelog_231_interface
        )
    ),
    ChangelogRelease(
        version = "v2.3.0",
        tag = "Anterior",
        items = listOf(
            "Motor de Personalización Total (UiCustomizationConfig): modo AMOLED negro puro, Material You, presets, editor HSV/HEX por token (primario, secundario, fondo, tarjetas, texto, minireproductor y barra de progreso), tipografías, escala de texto, formas e iconos.",
            "Interfaz editable por pantalla: lista compacta/detallada o cuadrícula de 2–4 columnas en Tu Música, reordenamiento y visibilidad de pestañas inferiores, estilo de carátula (incluso vinilo giratorio) y barra de progreso en Reproduciendo ahora, además de exportar/importar perfiles JSON.",
            "Compartir Letra mejorado: vista previa responsiva sin cortes con selecciones largas o bilingües, posición de reproducción continua sin reinicios al añadir/quitar líneas, slider libre para recorrer la vista previa y RangeSlider continuo de inicio/fin en video.",
            "Ecualizador Pro de 10 bandas: curva táctil interactiva editable al tocar o deslizar, calibración automática anti-clipping (Preamp Auto), reinicio de balance L/R y perfiles personalizados con guardado, renombrado y eliminación persistente.",
            "Auto-scroll de playlists más suave con corte inmediato al cambiar de dirección/borde y auditoría general de rendimiento en Compose (@Immutable, remember, derivedStateOf y claves estables)."
        )
    ),
    ChangelogRelease(
        version = "v2.2.4",
        tag = "Anterior",
        items = listOf(
            "Reordenamiento continuo en playlists con seguimiento directo 1:1 al dedo, auto-scroll progresivo en bordes con freno instantáneo al salir del borde o soltar el gesto, asentamiento suave sin rebote y guardado seguro en Room.",
            "Visualizador Analógico / VU estrictamente en una sola línea horizontal compacta con indicador de pico, bloques cuadrados definidos para Cuadradas y trazos ajustados a la densidad en Onda y Puntos.",
            "Avisos automáticos de nuevas versiones más fiables al iniciar y volver a primer plano, con reintento automático tras errores de red y respaldo por redirección de GitHub Releases.",
            "Visor y pestaña de Letras persistentes al rotar la pantalla (conservando vista dividida horizontal, desplazamiento, modo bilingüe y editor/traducción) junto a transiciones visuales más fluidas.",
            "Ajuste de márgenes en Actividad y minireproductor flotante: retira el doble relleno superior, habilita desplazamiento horizontal en los filtros y delimita el área inferior sobre la barra flotante para evitar tarjetas cortadas."
        )
    ),
    ChangelogRelease(
        version = "v2.2.3",
        tag = "Anterior",
        items = listOf(
            "Nueva pestaña Estadísticas con reproducciones e historial locales persistentes, periodos configurables y limpieza del historial sin modificar la cola.",
            "Listas personalizadas con entradas duplicadas independientes, reordenamiento por arrastre en modo selección y filas compactas para duración y formato.",
            "Personalización de colores más estable al editar varios tonos seguidos, con contraste reforzado para texto secundario y bordes.",
            "Búsqueda de letras con Genius como último respaldo cuando NetEase y LRCLIB no encuentran resultados."
        )
    ),
    ChangelogRelease(
        version = "v2.2.2",
        tag = "Anterior",
        items = listOf(
            "Paridad estricta de colores adaptables por álbum: todas las canciones de un mismo disco utilizan exactamente la misma paleta y acentos en Reproduciendo ahora, minireproductor, visor de letras, compartir y badges de calidad, conservando el cálculo individual solo cuando no hay álbum o la pista incluye una carátula distinta.",
            "Caché en disco acotada para miniaturas locales (50–96 MB): evita extraer portadas repetidamente al reiniciar manteniendo la carga ágil y con invalidación inmediata al editar etiquetas o carátulas.",
            "Fluidez mejorada y menor consumo: cliente HTTP unificado con caché aislada solo para consultas públicas de Deezer y LRCLIB, guardado rápido de la posición exacta sin re-serializar la cola completa y degradados o barras animadas optimizados en fase de dibujo.",
            "Seguridad e integridad en archivos y cuentas: credenciales aisladas fuera de copias de seguridad automáticas, comprobación estructural con respaldo ante fallos al guardar etiquetas MP3/FLAC y eliminación total de accesos nulos forzados."
        )
    ),
    ChangelogRelease(
        version = "v2.2.1",
        tag = "Anterior",
        items = listOf(
            "Compartir letras horizontal (16:9) y recorte manual de video: nueva plantilla fiel al reproductor horizontal de letras, ajuste manual fino de inicio y fin en clips .mp4, previsualización en bucle, modo Solo letra sobre foto personalizada con brillo ajustable, tipografías, alineación y marca de agua opcional.",
            "Visualizador de audio y modo horizontal dividido: espectro configurable (barras, píldoras y onda) en Reproduciendo ahora, vista horizontal dividida para letras y estilos de colección en cuadrícula, círculos o lista.",
            "Limpieza del visor y proveedor de letras: retira QQ Music, el barrido palabra por palabra y las pausas con icono musical para priorizar un desplazamiento más fluido por línea activa y el botón Sincronizar."
        )
    ),
    ChangelogRelease(
        version = "v2.2.0",
        tag = "Anterior",
        items = listOf(
            "Extracción inteligente del color dominante real: combina Palette (24 colores) con muestreo ponderado del perímetro de la carátula, filtrando blancos y negros extremos para reflejar siempre el color visual predominante en Reproduciendo ahora y Letras con contraste calibrado.",
            "Reproduciendo ahora con jerarquía vertical limpia en 3 niveles (Título → Artista → Álbum sin año): elimina las cápsulas anteriores y aplica marquee continuo con acceso directo independiente al artista y al álbum.",
            "Separación inteligente de artistas múltiples (opcional, desactivada por defecto): divide feat./ft., /, ;, , y & en la pestaña Artistas respetando excepciones integradas y personalizadas (AC/DC, Simon & Garfunkel, Earth, Wind & Fire, etc.) desde Opciones > Memoria y biblioteca.",
            "Modo Karaoke fluido estilo Apple Music (Enhanced LRC y LRC estándar): analiza marcas <mm:ss.xx> o interpola automáticamente cada palabra en archivos .lrc estándar ajustando el canto efectivo al 85% del verso (1.2s–4.2s según caracteres) sin congelarse en pausas instrumentales, con interruptor (desactivado por defecto) en Opciones > Letras y en el menú rápido.",
            "Editor integrado de letras y Sincronizador en vivo (Tap-to-Sync): edita el texto completo o sincroniza línea por línea en vivo con botón «Marcar línea actual (⏱)», retroceso -3s y «Reajustar línea anterior», guardando en Room y archivo .lrc adjunto.",
            "Auditoría general de estabilidad y batería: animaciones vinculadas al ciclo de vida (STARTED), limpieza de comprobaciones nulas en exportación MP4 y cero modales deslizables."
        )
    ),
    ChangelogRelease(
        version = "v2.1.1",
        tag = "Anterior",
        items = listOf(
            "Reproduciendo ahora mejorado con barra inferior fija estilo YT Music (Cola, Letras, Info): elimina gestos accidentales en paneles modales migrando toda la app a vistas fijas a pantalla completa o diálogos centrados, incorpora títulos deslizantes (marquee) y quita la cápsula intermedia sobre la carátula.",
            "Clips de letra estilo Spotify sin límite de versos (hasta 1:30) y guardado en el dispositivo: selecciona cualquier cantidad de versos dentro de 90 segundos con scroll vertical continuo suavizado, botón directo «Guardar» en Películas o Imágenes vía Scoped Storage y botón «Compartir» sin perder el archivo generado.",
            "Traductor DeepSeek AI multiidioma estricto: traduce íntegramente canciones con mezclas de idiomas (español/inglés, japonés/inglés, etc.) sin omitir frases extranjeras, sobrescribiendo la caché local al regenerar.",
            "Catálogo AutoEq ampliado e importador GraphicEQ .txt: más de 30 perfiles calibrados (incluyendo línea KZ EDX/Castor/ZS10/D-Fi/PR2, Moondrop Chu II, Tangzu Wan'er y Truthear Zero) más botón «Importar .txt» con interpolación logarítmica de 10 bandas y preamp seguro.",
            "Preamp de ReplayGain dedicado en Opciones (3.5 mm / DAC): deslizador independiente de Preamp (+3 dB por defecto, -6 a +12 dB) y pistas sin etiqueta (-4 dB por defecto, -12 a 0 dB) con persistencia, respaldo .json y aprovechamiento dinámico de rango para auriculares exigentes."
        )
    ),
    ChangelogRelease(
        version = "v2.1.0",
        tag = "Anterior",
        items = listOf(
            "Integración de DeepSeek AI como motor de traducción de letras: añade DeepSeek junto a DeepL y Google Traductor en Opciones > Traductor de letras y en el menú rápido del visor de letras, enviando los versos en una sola petición JSON estructurada para preservar contexto poético, modismos y marcas de tiempo .lrc (con prueba de conexión y caché offline).",
            "Auto-etiquetado desde la API pública de Deezer (sin ARL ni descargas de audio): autocompleta carátulas HD (1000×1000), álbum, artista, año y número de pista en el editor de etiquetas o por lotes para archivos MP3/FLAC locales.",
            "Descarga de letras sincronizadas (.lrc) por lotes desde LRCLIB: obtén letras con marcas de tiempo para toda tu biblioteca existente y expórtalas a carpeta si lo deseas.",
            "Compartir letras mejorado hasta 10 líneas, límite ampliado de hasta 1:30 (90 segundos), texto más grande y video 1080p: selecciona hasta 10 líneas .lrc o un fragmento de hasta 1:30 (90s), elige el tamaño de letra (Compacto a Muy grande) en imágenes y videos, y exporta MP4 en 1080p Full HD (con respaldo automático a 720p en hardware ligero).",
            "Orden de biblioteca persistente: Davoo Player recuerda automáticamente el criterio de ordenamiento elegido (título, artista, álbum, duración o más reciente) entre sesiones.",
            "Escáner de sonoridad ReplayGain (-18 dBFS) y fade suave al pausar: analiza tu música local bajo demanda desde Opciones para normalizar volumen sin modificar archivos y activa un fade suave (~180 ms) al pausar o reanudar.",
            "Telemetría de salida de audio y DAC USB: muestra en vivo la ruta activa (DAC USB, Audífonos, Bluetooth, Altavoz), frecuencias soportadas y profundidad de bits en Reproduciendo ahora y Metadatos sin permisos adicionales.",
            "Explorador jerárquico de carpetas físicas: navega por subcarpetas reales con ruta superior interactiva, reproducción completa por subcarpeta y botón Atrás en Colección > Carpetas."
        )
    ),
    ChangelogRelease(
        version = "v2.0.6",
        tag = "Anterior",
        items = listOf(
            "Compartir letras y fragmentos en Video 9:16 (.mp4) e Imagen (.png): exporta clips verticales listos para Estados de WhatsApp e Historias directamente desde el icono de compartir en la esquina superior derecha del visor inmersivo de letras.",
            "Selección inteligente de versos y tiempos: toca de 1 a 6 líneas consecutivas en letras .lrc (con offset calibrado, tope de 30s y modo Original o Bilingüe) o ajusta un fragmento de 15s a 30s con visualizador animado en pistas sin letra sincronizada.",
            "Vista previa en bucle y 3 estilos visuales: previsualiza en tiempo real con reproducción en bucle (pausando/restaurando la música principal) y elige entre Color dinámico, Oscuro ámbar o Carátula difuminada.",
            "Motor nativo compatible con FLAC Hi-Res: usa MediaCodec/MediaExtractor/MediaMuxer (H.264 720x1280 30fps + AAC 192 kbps) con conversión automática de 24/32-bit/float y 88.2/96 kHz, fade-in/fade-out suave, progreso real cancelable y limpieza de caché shared_clips.",
            "Indicador musical en interludios instrumentales: las introducciones largas, pausas instrumentales (> 8s) o líneas vacías/con puntos en archivos .lrc muestran un icono animado de nota musical (♪) interactivo para saltar al instante.",
            "Acerca de, Legal y Cambios a pantalla completa y actualizaciones por defecto: vista inmersiva sin cierres accidentales al deslizar y avisos automáticos de nuevas versiones activados de fábrica (desactivables en Opciones).",
            "Tema Oscuro, Claro y Automático + Personalización total de colores: elige entre Oscuro (por defecto), Claro o Automático del sistema con adaptación dinámica de barras del sistema, 6 paletas predefinidas y selector manual interactivo (RGB/Hex) con verificación de contraste WCAG para primario, secundario, fondo, superficie y texto.",
            "Copia de seguridad completa (.json): exporta e importa desde Opciones toda tu configuración de apariencia, colores personalizados, preferencias de audio y listas de reproducción en un archivo .json.",
            "Opciones organizadas y optimización general: controles de reproducción de audio (Crossfade, Normalizar volumen y Gapless) centralizados en Ecualizador y DSP, ajuste de colores dinámicos unificado en Apariencia y mayor fluidez en toda la interfaz."
        )
    ),
    ChangelogRelease(
        version = "v2.0.5",
        tag = "Anterior",
        items = listOf(
            "Visor de letras inmersivo a pantalla completa (estilo Spotify): elimina cierres accidentales al deslizar, añade cabecera limpia con flecha para cerrar y título/artista centrados sobre el fondo degradado dinámico sin cajas contenedoras.",
            "Navegación libre en letras: al tocar o deslizar la letra se pausa el auto-scroll por 4.5 segundos manteniendo el resaltado de la línea actual y mostrando el botón flotante «Sincronizar» para volver al instante.",
            "Ajuste fino de sincronización (±0.5s) y exportación .lrc: calibra el adelanto o retraso por canción persistente en Room y exporta/comparte archivos .lrc (original o bilingüe) con timestamps corregidos mediante SAF y FileProvider.",
            "Reanudación exacta de sesión al abrir la app: restaura en segundo plano la última canción, cola completa ordenada y milisegundo exacto siempre en estado pausado para continuar sin reproducción automática indeseada.",
            "Interfaz de reproducción más limpia y proporcionada: elimina los botones de salto de 10 segundos y ajusta la carátula y controles al alto disponible de pantalla, con gestos de deslizado en el mini reproductor y enlaces directos a Artista y Álbum.",
            "Optimización de fluidez y respuesta: desacopla el reloj de progreso de la raíz de la interfaz para evitar recomposiciones globales cada 350 ms, añade caché en memoria de sesión e IPC, limita hilos de decodificación de carátulas/duración y optimiza animaciones en GPU para eliminar tirones."
        )
    ),
    ChangelogRelease(
        version = "v2.0.4",
        tag = "Anterior",
        items = listOf(
            "Crossfade real entre canciones (0 a 12 s): transición solapada de doble canal con curva equal-power para mantener volumen constante, ecualizador/balance independientes, soporte ReplayGain y control continuo desde Ajustes y Ecualizador.",
            "Colores adaptativos en Letras y Traducción: el menú de letras, su degradado de fondo, la línea traducida activa, la barra de progreso y los menús flotantes de traducción (DeepL/Google e idiomas) y gestión .lrc ahora usan el color dinámico extraído de la carátula de la canción en reproducción.",
            "Ir a la canción actual y cola reorganizada: nuevo botón de ubicación en Tu Música para saltar directo a la pista en reproducción; la cola ahora fija siempre la canción actual arriba («Sonando ahora»), muestra solo las siguientes con reordenamiento arrastrando y botón rápido para volver arriba.",
            "Eliminación física real de canciones del dispositivo (individual y por lotes) compatible con Android 10–15+ (MediaStore y tarjetas SD / SAF), limpiando automáticamente la cola, listas, letras, estadísticas y biblioteca sin re-escanear.",
            "Renombrado físico y escritura real de etiquetas: edita el nombre del archivo conservando la extensión y guarda etiquetas ID3v2 (MP3), Vorbis Comment (FLAC) y MediaStore directamente en disco con refresco vía MediaScannerConnection."
        )
    ),
    ChangelogRelease(
        version = "v2.0.3",
        tag = "Anterior",
        items = listOf(
            "Enriquecimiento con API pública de Deezer: carga carátulas en alta resolución (cover_xl) y reproduce vistas previas de 30 segundos directamente en Davoo Player con caché LRU y control de concurrencia.",
            "Scrobbling en vivo automático: envía updateNowPlaying al iniciar, registra track.scrobble al superar el 50% (o 15s en previews) con aviso discreto y sincroniza Favoritas (track.love / track.unlove).",
            "Protección de memoria y batería: consultas diferidas durante el scroll y liberación automática de caché remota ante avisos de baja memoria.",
            "Corrección crítica en el buscador global: estado local síncrono en el campo de texto para evitar saltos de cursor o inversión de letras con Gboard, y filtrado asíncrono en segundo plano (Dispatchers.Default) con debounce de 150 ms y collectLatest para bibliotecas de miles de canciones."
        )
    ),
    ChangelogRelease(
        version = "v2.0.2",
        tag = "Anterior",
        items = listOf(
            "Intercambio de botones en Tu Música: botón de búsqueda (lupa) a la izquierda y botón de Opciones (tuerca) en el extremo derecho de la cabecera.",
            "Nuevo preset Hip-Hop en el ecualizador de 10 bandas con realce calibrado en subgraves/bajos (31–125 Hz) y Preamp compensado (-4.8 dB) anti-saturación.",
            "Vista de letras minimalista estilo Spotify: oculta controles superiores al cargar letra, añade menú compacto de traducción (DeepL/Google e idiomas) abajo a la izquierda, gestión LRCLIB/.lrc abajo a la derecha y barra de progreso integrada.",
            "Comprobador opcional de actualizaciones en GitHub con aviso dentro de la app, notificación nativa opcional y redirección directa al navegador externo.",
            "Optimización de memoria y CPU: visualizador de espectro con escalado GPU sin relayouts, limpieza de caché de colores de carátula ante baja memoria, bypass rápido del ecualizador y limpieza de Ajustes."
        )
    ),
    ChangelogRelease(
        version = "v2.0.1",
        tag = "Anterior",
        items = listOf(
            "Buscador global fijo en cabecera: botón de lupa siempre visible arriba a la derecha en Biblioteca, Álbumes y Playlists para filtrar canciones, álbumes, artistas y listas en tiempo real desde un único lugar.",
            "Ecualizador avanzado de 10 bandas (31 Hz a 16 kHz) con Preamp dedicado (-12 a +12 dB) y limitador suave en tiempo real mediante procesamiento PCM bicuádrico.",
            "Perfiles calibrados AutoEq para audífonos populares (Sony WH-1000XM4/XM5, AirPods Pro 2, Galaxy Buds2 Pro, Sennheiser HD 600, ATH-M50x, KZ ZSN Pro, JBL Tune, Bose QC Ultra) con buscador rápido y guardado de perfiles personalizados.",
            "Optimización al quitar carpetas: eliminación instantánea en pantalla con indicador sutil, borrado por lotes en Room sin re-escanear el resto de carpetas y limpieza asíncrona de caché de carátulas."
        )
    ),
    ChangelogRelease(
        version = "v2.0.0",
        tag = "Anterior",
        items = listOf(
            "Interfaz rediseñada y limpia: biblioteca unificada sin menús de MP3/FLAC y nuevo submenú de Opciones (icono de tuerca) para memoria, actualización, ecualizador, personalización y créditos.",
            "Traductor dual seleccionable: elige entre DeepL API v2 (con contexto musical) y Google Traductor (con limpieza de modismos), además de .lrc bilingües y traducciones humanas guardadas offline.",
            "Rendimiento ultraligero para teléfonos de bajos recursos: barra de desplazamiento lateral reescrita con aceleración GPU sin lag, carga limitada de carátulas y eliminación de librerías pesadas.",
            "Licencia de Código Abierto (MIT) y nuevo canal oficial de contacto: davidmarin2704@gmail.com."
        )
    ),
    ChangelogRelease(
        version = "v1.3.0",
        tag = "Anterior",
        items = listOf(
            "Normalizar volumen integrado directamente en el menú de Ecualizador y DSP (ReplayGain + nivelador automático activable/desactivable).",
            "Detección nativa de archivos .lrc bilingües y editor offline para traducciones humanas (Letras.com / LyricsTranslate).",
            "Soporte completo para tarjetas SD y blindaje del ecualizador contra cierres inesperados.",
            "Nueva sección Acerca de, Política de Privacidad, Términos de Uso, Descargo DMCA, Licencias Open Source y Registro de Cambios."
        )
    ),
    ChangelogRelease(
        version = "v1.2.0",
        tag = "Anterior",
        items = listOf(
            "Botón flotante de búsqueda rápida al desplazarse en bibliotecas extensas.",
            "Barra lateral con indicador alfabético para desplazamiento veloz en canciones y playlists.",
            "Selección múltiple para añadir a listas, encolar o eliminar varias canciones a la vez."
        )
    ),
    ChangelogRelease(
        version = "v1.1.0",
        tag = "Anterior",
        items = listOf(
            "Descarga y almacenamiento offline de letras sincronizadas .lrc.",
            "Optimización de batería y RAM al cerrar desde multitarea.",
            "Créditos de autoría para DavooPunk y mejoras en favoritos."
        )
    ),
    ChangelogRelease(
        version = "v1.0.0",
        tag = "Inicial",
        items = listOf(
            "Reproductor local offline MP3, FLAC, WAV, AAC y OGG basado en ExoPlayer.",
            "Ecualizador de 5 bandas, Bass Boost, Virtualizador 3D, ReplayGain y reproducción sin pausas.",
            "Editor de etiquetas, listas inteligentes y exportación/importación .m3u."
        )
    )
)

@Composable
fun CreditsBottomSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val contentListState = rememberLazyListState()
    var selectedSection by remember { mutableStateOf(AboutSheetSection.ABOUT) }
    var supportFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedSection) {
        contentListState.scrollToItem(0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .testTag("credits_bottom_sheet")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_credits_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.label_close_credits_legal),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(
                                R.string.label_build_version,
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = AboutSheetSection.entries,
                        key = { it.name },
                        contentType = { "about_tab" }
                    ) { section ->
                        val selected = selectedSection == section
                        SonoraFilterPill(
                            selected = selected,
                            onClick = { selectedSection = section },
                            label = stringResource(section.labelRes),
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag(section.tag)
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )

                LazyColumn(
                    state = contentListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("about_content_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedSection) {
                        AboutSheetSection.ABOUT -> {
                            item(key = "about_overview", contentType = "about_overview") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AboutOverviewSection(
                                        supportFeedback = supportFeedback,
                                        onSendSupportEmail = {
                                            val launched = openSupportEmail(context)
                                            supportFeedback = if (launched) {
                                                context.getString(R.string.message_opening_email_app)
                                            } else {
                                                copyEmailToClipboard(context)
                                                context.getString(R.string.message_email_app_missing_copied)
                                            }
                                        },
                                        onCopySupportEmail = {
                                            copyEmailToClipboard(context)
                                            supportFeedback = context.getString(R.string.message_email_copied, SUPPORT_EMAIL)
                                        },
                                        onNavigateSection = { selectedSection = it }
                                    )
                                }
                            }
                        }
                        AboutSheetSection.LEGAL -> {
                            item(key = "legal_docs", contentType = "legal_docs") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LegalDocumentsSection()
                                }
                            }
                        }
                        AboutSheetSection.LICENSES -> {
                            item(key = "ip_section", contentType = "ip_section") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    IntellectualPropertySection()
                                }
                            }
                        }
                        AboutSheetSection.CHANGELOG -> {
                            item(key = "changelog_header", contentType = "changelog_header") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(stringResource(R.string.label_changelog), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                            items(
                                items = changelogReleases,
                                key = { it.version },
                                contentType = { "changelog_release" }
                            ) { release ->
                                ChangelogReleaseCard(release = release)
                            }
                        }
                    }
                    item(key = "about_bottom_inset_spacer", contentType = "spacer") {
                        Spacer(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .height(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutOverviewSection(
    supportFeedback: String?,
    onSendSupportEmail: () -> Unit,
    onCopySupportEmail: () -> Unit,
    onNavigateSection: (AboutSheetSection) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("credits_davoopunk")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(11.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_developed_by),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.label_branded_track),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.label_about_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.label_contact_support), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = stringResource(R.string.label_report_contact),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = SUPPORT_EMAIL,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSendSupportEmail,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("support_email_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.label_send_email))
                }
                FilledTonalButton(
                    onClick = onCopySupportEmail,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("copy_support_email_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.label_copy_support_email), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.label_copy))
                }
            }
            if (supportFeedback != null) {
                Text(
                    text = supportFeedback,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.label_legal_shortcuts), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = stringResource(R.string.label_about_installed_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onNavigateSection(AboutSheetSection.LEGAL) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.label_privacy_dmca))
                }
                FilledTonalButton(
                    onClick = { onNavigateSection(AboutSheetSection.LICENSES) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.label_oss_licenses))
                }
            }
        }
    }
}

@Composable
private fun LegalDocumentsSection() {
    ExpandableLegalCard(
        icon = Icons.Rounded.Lock,
        title = stringResource(R.string.label_privacy_policy),
        summary = stringResource(R.string.label_privacy_summary),
        testTag = "legal_privacy_card",
        initiallyExpanded = true,
        body = stringResource(R.string.label_privacy_body)
    )

    ExpandableLegalCard(
        icon = Icons.Rounded.Gavel,
        title = stringResource(R.string.label_terms),
        summary = stringResource(R.string.label_terms_summary),
        testTag = "legal_terms_card",
        initiallyExpanded = false,
        body = stringResource(R.string.label_terms_body)
    )

    ExpandableLegalCard(
        icon = Icons.Rounded.Shield,
        title = stringResource(R.string.label_disclaimer),
        summary = stringResource(R.string.label_disclaimer_summary),
        testTag = "legal_dmca_card",
        initiallyExpanded = false,
        body = stringResource(R.string.label_disclaimer_body, SUPPORT_EMAIL)
    )
}

@Composable
private fun IntellectualPropertySection() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth().testTag("license_proprietary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Copyright, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.label_open_source_license), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = stringResource(R.string.label_license_copyright, SUPPORT_EMAIL),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.label_license_mit_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag("license_visual_assets_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.label_visual_rights), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = stringResource(R.string.label_artwork_rights_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.label_third_party_notices),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag("open_source_notices_list")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            openSourceNotices.forEachIndexed { index, notice ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(notice.libraryRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(notice.licenseRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(notice.authorRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(notice.purposeRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChangelogReleaseCard(release: ChangelogRelease) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (release.tag == "Actual") {
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f))
        } else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = release.versionRes?.let { stringResource(it) } ?: release.version,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (release.tag == "Actual") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        when (release.tag) {
                            "Actual" -> R.string.label_release_current
                            "Inicial" -> R.string.label_release_initial
                            else -> R.string.label_release_previous
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (release.tag == "Actual") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            release.items.forEach { line ->
                Text(
                    text = stringResource(R.string.label_changelog_bullet, line),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            release.itemResources.forEach { resource ->
                Text(
                    text = stringResource(R.string.label_changelog_bullet, stringResource(resource)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExpandableLegalCard(
    icon: ImageVector,
    title: String,
    summary: String,
    testTag: String,
    initiallyExpanded: Boolean,
    body: String
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_collapse else R.string.action_expand
                    )
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(stringResource(R.string.label_full_document), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun openSupportEmail(context: Context): Boolean {
    return runCatching {
        val uri = Uri.parse(
            "mailto:$SUPPORT_EMAIL?subject=${Uri.encode(context.getString(R.string.label_support_email_subject, BuildConfig.VERSION_NAME))}"
        )
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private fun copyEmailToClipboard(context: Context) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newPlainText(context.getString(R.string.label_copy_support), SUPPORT_EMAIL)
        )
    }
}
