package studyplan.persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import studyplan.modelo.Examen;

public class ExamenArchivo {

    private static final List<String> ENCABEZADO = Arrays.asList(
            "id", "materiaId", "titulo", "fecha", "hora", "temas", "realizado");
    private final Path ruta;

    public ExamenArchivo() {
        this(Paths.get("datos", "examenes.csv"));
    }

    public ExamenArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    public List<Examen> cargar() throws IOException {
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

        List<Examen> examenes = new ArrayList<>();
        for (int indice = 1; indice < registros.size(); indice++) {
            List<String> campos = registros.get(indice);
            int registro = indice + 1;
            if (campos.size() != 7) {
                throw new IOException("Registro " + registro + " inválido: se requieren siete campos.");
            }
            LocalDate fecha;
            try {
                fecha = LocalDate.parse(campos.get(3));
            } catch (DateTimeParseException excepcion) {
                throw new IOException("Registro " + registro + ": fecha inválida '"
                        + campos.get(3) + "'; se esperaba una fecha ISO como 2026-11-08.", excepcion);
            }
            LocalTime hora;
            try {
                hora = LocalTime.parse(campos.get(4));
            } catch (DateTimeParseException excepcion) {
                throw new IOException("Registro " + registro + ": hora inválida '"
                        + campos.get(4) + "'; se esperaba una hora como 09:30 o 09:30:45.", excepcion);
            }
            String textoRealizado = campos.get(6);
            if (!"true".equals(textoRealizado) && !"false".equals(textoRealizado)) {
                throw new IOException("Registro " + registro + ": realizado inválido '"
                        + textoRealizado + "'; solo se permite true o false.");
            }
            examenes.add(new Examen(campos.get(0), campos.get(1), campos.get(2), fecha,
                    hora, campos.get(5), Boolean.parseBoolean(textoRealizado)));
        }
        return examenes;
    }

    public void guardar(List<Examen> examenes) throws IOException {
        if (examenes == null) {
            throw new IOException("La lista de exámenes no puede ser null.");
        }
        List<List<String>> registros = new ArrayList<>();
        registros.add(ENCABEZADO);
        // Validar y copiar antes de crear el temporal o reemplazar datos.
        for (int indice = 0; indice < examenes.size(); indice++) {
            Examen examen = examenes.get(indice);
            if (examen == null) {
                throw new IOException("Registro " + (indice + 2) + " inválido: el examen es null.");
            }
            if (examen.getId() == null || examen.getMateriaId() == null || examen.getTitulo() == null
                    || examen.getFecha() == null || examen.getHora() == null || examen.getTemas() == null) {
                throw new IOException("Registro " + (indice + 2) + " inválido: hay atributos null.");
            }
            registros.add(Arrays.asList(examen.getId(), examen.getMateriaId(), examen.getTitulo(),
                    examen.getFecha().toString(), examen.getHora().toString(), examen.getTemas(),
                    Boolean.toString(examen.isRealizado())));
        }

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "examenes-", ".tmp");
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
