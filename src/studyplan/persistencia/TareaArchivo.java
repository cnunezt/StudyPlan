package studyplan.persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import studyplan.modelo.EstadoTarea;
import studyplan.modelo.Prioridad;
import studyplan.modelo.Tarea;

/** Convierte entre objetos de tareas y el CSV local en UTF-8. */
public class TareaArchivo {

    private static final List<String> ENCABEZADO = Arrays.asList(
            "id", "materiaId", "titulo", "descripcion", "fechaEntrega", "prioridad", "estado");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private final Path ruta;

    /** Usa {@code tareas.csv} dentro de {@link RutaDatos#directorio()}. */
    public TareaArchivo() {
        this(RutaDatos.directorio().resolve("tareas.csv"));
    }

    /**
     * Usa un archivo CSV en una ruta explícita.
     *
     * @param ruta CSV de tareas
     * @throws IllegalArgumentException si la ruta es {@code null}
     */
    public TareaArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    /**
     * Lee los registros en el orden del archivo.
     * Lee fechas estrictas con formato {@code uuuu-MM-dd} y los nombres exactos de prioridad y estado.
     *
     * @return registros leídos o una lista vacía si el archivo no existe
     * @throws IOException si el archivo no se puede leer o su contenido es inválido
     */
    public List<Tarea> cargar() throws IOException {
        BufferedReader lector;
        try {
            lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
        } catch (NoSuchFileException excepcion) {
            return new ArrayList<>();
        }

        List<List<String>> registros;
        try (BufferedReader entrada = lector) {
            registros = CsvUtil.leer(entrada);
        }
        if (registros.isEmpty()) {
            throw new IOException("Registro 1 inválido: el archivo está vacío; falta el encabezado.");
        }
        if (!ENCABEZADO.equals(registros.get(0))) {
            throw new IOException("Registro 1 inválido: se esperaba "
                    + String.join(",", ENCABEZADO) + ".");
        }

        List<Tarea> tareas = new ArrayList<>();
        for (int indice = 1; indice < registros.size(); indice++) {
            List<String> campos = registros.get(indice);
            int registro = indice + 1;
            if (campos.size() != 7) {
                throw new IOException("Registro " + registro + " inválido: se requieren siete campos.");
            }
            LocalDate fechaEntrega;
            try {
                fechaEntrega = LocalDate.parse(campos.get(4), FORMATO_FECHA);
            } catch (DateTimeParseException excepcion) {
                throw new IOException("Registro " + registro + ": fechaEntrega inválida '"
                        + campos.get(4) + "'; se esperaba una fecha válida con formato yyyy-MM-dd.", excepcion);
            }
            Prioridad prioridad;
            try {
                prioridad = Prioridad.valueOf(campos.get(5));
            } catch (IllegalArgumentException excepcion) {
                throw new IOException("Registro " + registro + ": prioridad inválida '"
                        + campos.get(5) + "'; valores permitidos: " + Arrays.toString(Prioridad.values())
                        + ".", excepcion);
            }
            EstadoTarea estado;
            try {
                estado = EstadoTarea.valueOf(campos.get(6));
            } catch (IllegalArgumentException excepcion) {
                throw new IOException("Registro " + registro + ": estado inválido '"
                        + campos.get(6) + "'; valores permitidos: " + Arrays.toString(EstadoTarea.values())
                        + ".", excepcion);
            }
            tareas.add(new Tarea(campos.get(0), campos.get(1), campos.get(2), campos.get(3),
                    fechaEntrega, prioridad, estado));
        }
        return tareas;
    }

    /**
     * Valida los datos, crea el directorio padre si hace falta y escribe el CSV completo
     * en un temporal junto al destino. Si el sistema no admite el movimiento atómico,
     * intenta un reemplazo ordinario, que puede dejar el destino en estado indefinido si falla.
     *
     * @param tareas registros que reemplazarán el contenido del CSV
     * @throws IOException si hay atributos nulos, o si falla la escritura o el reemplazo
     */
    public void guardar(List<Tarea> tareas) throws IOException {
        if (tareas == null) {
            throw new IOException("La lista de tareas no puede ser null.");
        }
        List<List<String>> registros = new ArrayList<>();
        registros.add(ENCABEZADO);
        // Validar y copiar antes de crear el temporal o reemplazar datos.
        for (int indice = 0; indice < tareas.size(); indice++) {
            Tarea tarea = tareas.get(indice);
            if (tarea == null) {
                throw new IOException("Registro " + (indice + 2) + " inválido: la tarea es null.");
            }
            if (tarea.getId() == null || tarea.getMateriaId() == null || tarea.getTitulo() == null
                    || tarea.getDescripcion() == null || tarea.getFechaEntrega() == null
                    || tarea.getPrioridad() == null || tarea.getEstado() == null) {
                throw new IOException("Registro " + (indice + 2) + " inválido: hay atributos null.");
            }
            registros.add(Arrays.asList(tarea.getId(), tarea.getMateriaId(), tarea.getTitulo(),
                    tarea.getDescripcion(), tarea.getFechaEntrega().format(FORMATO_FECHA),
                    tarea.getPrioridad().name(), tarea.getEstado().name()));
        }

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "tareas-", ".tmp");
        try {
            try (BufferedWriter escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                CsvUtil.escribir(escritor, registros);
            }
            // El archivo completo se cierra antes de intentar el reemplazo.
            try {
                Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException excepcion) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException excepcion) {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException errorLimpieza) {
                excepcion.addSuppressed(errorLimpieza);
            }
            throw excepcion;
        }
    }
}
