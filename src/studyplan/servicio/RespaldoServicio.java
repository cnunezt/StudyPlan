package studyplan.servicio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import studyplan.modelo.Examen;
import studyplan.modelo.Materia;
import studyplan.modelo.Tarea;
import studyplan.persistencia.ExamenArchivo;
import studyplan.persistencia.MateriaArchivo;
import studyplan.persistencia.RutaDatos;
import studyplan.persistencia.TareaArchivo;

/** Crea y restaura copias locales de los tres CSV académicos. La preferencia de recordatorios se guarda aparte. */
public class RespaldoServicio {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd_HHmmss");
    private static final String MATERIAS = "materias.csv";
    private static final String TAREAS = "tareas.csv";
    private static final String EXAMENES = "examenes.csv";
    private static final String[] ARCHIVOS = {MATERIAS, TAREAS, EXAMENES};
    private final Path directorioDatos;

    public RespaldoServicio() {
        this(RutaDatos.directorio());
    }

    /**
     * @param directorioDatos carpeta que contiene los CSV activos
     * @throws IllegalArgumentException si la ruta es nula
     */
    public RespaldoServicio(Path directorioDatos) {
        if (directorioDatos == null) {
            throw new IllegalArgumentException("La carpeta de datos es obligatoria.");
        }
        this.directorioDatos = directorioDatos;
    }

    /**
     * Copia y valida los CSV por separado en una carpeta temporal. Si falta un CSV activo,
     * la copia incluye un archivo con solo el encabezado. Publica la carpeta cuando
     * los tres CSV se pueden leer. Durante la copia se necesitan datos sin escrituras simultáneas.
     *
     * @param directorioDestino carpeta existente donde se creará la copia
     * @return ruta de la nueva carpeta de respaldo
     * @throws IllegalArgumentException si el destino es nulo
     * @throws IOException si falla la copia, la validación de formato o el movimiento final
     */
    public Path crearRespaldo(Path directorioDestino) throws IOException {
        if (directorioDestino == null) {
            throw new IllegalArgumentException("La carpeta de destino es obligatoria.");
        }
        Path destino = directorioDestino.toAbsolutePath();
        Path temporal;
        try {
            temporal = Files.createTempDirectory(destino, ".StudyPlan-temporal-");
        } catch (IOException excepcion) {
            throw new IOException("El destino del respaldo debe ser una carpeta existente y accesible: "
                    + destino, excepcion);
        }

        try {
            Path materias = temporal.resolve(MATERIAS);
            MateriaArchivo materiaArchivo = new MateriaArchivo(materias);
            prepararCsv(materias, () -> materiaArchivo.guardar(Collections.emptyList()), materiaArchivo::cargar);

            Path tareas = temporal.resolve(TAREAS);
            TareaArchivo tareaArchivo = new TareaArchivo(tareas);
            prepararCsv(tareas, () -> tareaArchivo.guardar(Collections.emptyList()), tareaArchivo::cargar);

            Path examenes = temporal.resolve(EXAMENES);
            ExamenArchivo examenArchivo = new ExamenArchivo(examenes);
            prepararCsv(examenes, () -> examenArchivo.guardar(Collections.emptyList()), examenArchivo::cargar);

            String nombre = "StudyPlan-respaldo-" + LocalDateTime.now().format(FORMATO_FECHA) + "-" + UUID.randomUUID();
            return Files.move(temporal, destino.resolve(nombre));
        } catch (IOException | RuntimeException excepcion) {
            limpiarTemporal(temporal, excepcion);
            throw excepcion;
        }
    }

    /**
     * Valida los tres CSV y sus relaciones por ID antes de crear una copia previa de los datos.
     * Luego reemplaza los archivos uno a uno. Si falla un movimiento, intenta revertir
     * los cambios con la copia preparada. Un corte de energía o el cierre del proceso
     * puede interrumpir la secuencia. Se necesitan datos y respaldo sin escrituras simultáneas.
     *
     * @param carpetaRespaldo carpeta existente con los tres CSV que se quieren restaurar
     * @param destinoCopiaPrevia carpeta existente, fuera del respaldo seleccionado, para guardar la copia previa
     * @return ruta de la carpeta que se creó para la copia previa
     * @throws IllegalArgumentException si falta alguna ruta
     * @throws IOException si falla la validación, la copia previa o el reemplazo
     * @throws RestauracionConCambiosException si la reversión queda incompleta o falla la limpieza
     *         después de restaurar
     */
    public Path restaurarRespaldo(Path carpetaRespaldo, Path destinoCopiaPrevia) throws IOException {
        if (carpetaRespaldo == null || destinoCopiaPrevia == null) {
            throw new IllegalArgumentException("La carpeta del respaldo y el destino de la copia previa son obligatorios.");
        }
        Path respaldo = carpetaReal(carpetaRespaldo, "del respaldo");
        Path datos = carpetaReal(directorioDatos, "de datos activos");
        Path destinoPrevio = carpetaReal(destinoCopiaPrevia, "para la copia previa");
        if (Files.isSameFile(respaldo, datos) || datos.startsWith(respaldo)) {
            throw new IOException("La carpeta del respaldo debe estar separada de los datos activos.");
        }
        if (Files.isSameFile(respaldo, destinoPrevio) || destinoPrevio.startsWith(respaldo)) {
            throw new IOException("Guarda la copia previa fuera de la carpeta del respaldo seleccionado.");
        }

        Path temporal = Files.createTempDirectory(datos, ".StudyPlan-restauracion-");
        Path copiaPrevia;
        try {
            for (String nombre : ARCHIVOS) {
                Path origen = respaldo.resolve(nombre);
                if (!existeCsvRegular(origen)) {
                    throw new IOException("Falta " + nombre + " en el respaldo seleccionado.");
                }
                copiarCsv(origen, temporal.resolve(nombre));
            }
            validarRespaldo(temporal);

            Set<String> existentes = new HashSet<>();
            for (String nombre : ARCHIVOS) {
                if (existeCsvRegular(datos.resolve(nombre))) {
                    existentes.add(nombre);
                }
            }
            // La copia previa tiene los tres CSV. Guardar cuáles existían permite recuperar también su ausencia.
            copiaPrevia = crearRespaldo(destinoPrevio);
            for (String nombre : existentes) {
                copiarCsv(copiaPrevia.resolve(nombre), temporal.resolve("anterior-" + nombre));
            }
            restaurarArchivos(datos, temporal, existentes, copiaPrevia);
        } catch (IOException | RuntimeException excepcion) {
            limpiarTemporal(temporal, excepcion);
            throw excepcion;
        }

        IOException errorLimpieza = new RestauracionConCambiosException("Los datos se restauraron, pero no se pudo "
                + "limpiar la carpeta temporal. Copia previa: " + copiaPrevia, null);
        limpiarTemporal(temporal, errorLimpieza);
        if (errorLimpieza.getSuppressed().length > 0) {
            throw errorLimpieza;
        }
        return copiaPrevia;
    }

    private Path carpetaReal(Path ruta, String descripcion) throws IOException {
        try {
            Path real = ruta.toRealPath();
            if (!Files.isDirectory(real)) {
                throw new IOException("La ruta no es una carpeta.");
            }
            return real;
        } catch (IOException excepcion) {
            throw new IOException("No se puede acceder a la carpeta " + descripcion + ": " + ruta, excepcion);
        }
    }

    private boolean existeCsvRegular(Path ruta) throws IOException {
        try {
            if (!Files.readAttributes(ruta, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isRegularFile()) {
                throw new IOException("Se esperaba un archivo CSV regular: " + ruta);
            }
            return true;
        } catch (NoSuchFileException excepcion) {
            return false;
        }
    }

    private void validarRespaldo(Path temporal) throws IOException {
        Set<String> idsMaterias = new HashSet<>();
        Set<String> idsTareas = new HashSet<>();
        Set<String> idsExamenes = new HashSet<>();
        String archivo = MATERIAS;
        try {
            for (Materia materia : new MateriaArchivo(temporal.resolve(MATERIAS)).cargar()) {
                validarId(idsMaterias, materia.getId(), MATERIAS);
            }
            archivo = TAREAS;
            for (Tarea tarea : new TareaArchivo(temporal.resolve(TAREAS)).cargar()) {
                validarId(idsTareas, tarea.getId(), TAREAS);
                validarMateria(idsMaterias, tarea.getMateriaId(), tarea.getId(), TAREAS);
            }
            archivo = EXAMENES;
            for (Examen examen : new ExamenArchivo(temporal.resolve(EXAMENES)).cargar()) {
                validarId(idsExamenes, examen.getId(), EXAMENES);
                validarMateria(idsMaterias, examen.getMateriaId(), examen.getId(), EXAMENES);
            }
        } catch (IOException excepcion) {
            throw new IOException("El respaldo no es válido (" + archivo + "): " + excepcion.getMessage(), excepcion);
        }
    }

    private void validarId(Set<String> ids, String id, String archivo) throws IOException {
        if (id.trim().isEmpty()) {
            throw new IOException(archivo + " contiene un ID vacío.");
        }
        if (!ids.add(id)) {
            throw new IOException(archivo + " contiene un ID duplicado: " + id);
        }
    }

    private void validarMateria(Set<String> idsMaterias, String materiaId, String id, String archivo) throws IOException {
        if (!idsMaterias.contains(materiaId)) {
            throw new IOException(archivo + " contiene un registro (" + id + ") con una materia inexistente: " + materiaId);
        }
    }

    private void restaurarArchivos(Path datos, Path temporal, Set<String> existentes, Path copiaPrevia) throws IOException {
        int indice = 0;
        try {
            for (; indice < ARCHIVOS.length; indice++) {
                String nombre = ARCHIVOS[indice];
                reemplazarCsv(temporal.resolve(nombre), datos.resolve(nombre));
            }
        } catch (IOException | RuntimeException causa) {
            IOException erroresReversion = new IOException("Fallos al recuperar los datos anteriores.");
            for (int anterior = indice; anterior >= 0; anterior--) {
                String nombre = ARCHIVOS[anterior];
                Path activo = datos.resolve(nombre);
                try {
                    if (existentes.contains(nombre)) {
                        Path original = temporal.resolve("anterior-" + nombre);
                        // Un reemplazo fallido puede haber dejado intacto el archivo bloqueado.
                        if (anterior != indice || !mismoContenido(original, activo)) {
                            reemplazarCsv(original, activo);
                        }
                    } else {
                        Files.deleteIfExists(activo);
                    }
                } catch (IOException | RuntimeException error) {
                    erroresReversion.addSuppressed(new IOException("No se pudo recuperar " + nombre, error));
                }
            }
            String mensaje = "No se pudo reemplazar " + ARCHIVOS[indice] + ". ";
            if (erroresReversion.getSuppressed().length == 0) {
                throw new IOException(mensaje + "Se recuperó el estado anterior. Copia previa: " + copiaPrevia, causa);
            }
            IOException incompleta = new RestauracionConCambiosException(mensaje
                    + "La recuperación quedó incompleta. Copia previa: " + copiaPrevia, causa);
            incompleta.addSuppressed(erroresReversion);
            throw incompleta;
        }
    }

    void reemplazarCsv(Path preparado, Path activo) throws IOException {
        try {
            Files.move(preparado, activo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException excepcion) {
            Files.move(preparado, activo, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private boolean mismoContenido(Path original, Path activo) {
        try (InputStream anterior = new BufferedInputStream(Files.newInputStream(original));
                InputStream actual = new BufferedInputStream(Files.newInputStream(activo))) {
            int dato;
            while ((dato = anterior.read()) != -1) {
                if (dato != actual.read()) {
                    return false;
                }
            }
            return actual.read() == -1;
        } catch (IOException excepcion) {
            // Si no puede verificarse el contenido, se intentará recuperar el original.
            return false;
        }
    }

    private void prepararCsv(Path copia, OperacionCsv crearVacio, OperacionCsv validar) throws IOException {
        Path origen = directorioDatos.resolve(copia.getFileName().toString());
        try {
            if (Files.notExists(origen, LinkOption.NOFOLLOW_LINKS)) {
                crearVacio.ejecutar();
            } else {
                if (!Files.readAttributes(origen, BasicFileAttributes.class).isRegularFile()) {
                    throw new IOException("La ruta de origen no corresponde a un archivo normal.");
                }
                copiarCsv(origen, copia);
            }
            validar.ejecutar();
        } catch (IOException excepcion) {
            throw new IOException("No se pudo copiar o validar " + copia.getFileName() + ": "
                    + excepcion.getMessage(), excepcion);
        }
    }

    private void copiarCsv(Path origen, Path copia) throws IOException {
        try (InputStream entrada = Files.newInputStream(origen)) {
            Files.copy(entrada, copia);
        }
    }

    private void limpiarTemporal(Path temporal, Exception error) {
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(temporal)) {
            for (Path archivo : archivos) {
                borrarTemporal(archivo, error);
            }
        } catch (IOException | RuntimeException excepcion) {
            error.addSuppressed(excepcion);
        }
        borrarTemporal(temporal, error);
    }

    private void borrarTemporal(Path ruta, Exception error) {
        try {
            Files.deleteIfExists(ruta);
        } catch (IOException | RuntimeException excepcion) {
            error.addSuppressed(excepcion);
        }
    }

    /** El estado anterior no pudo recuperarse por completo o los datos ya se reemplazaron. */
    public static final class RestauracionConCambiosException extends IOException {
        private RestauracionConCambiosException(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }

    @FunctionalInterface
    private interface OperacionCsv {
        void ejecutar() throws IOException;
    }
}
