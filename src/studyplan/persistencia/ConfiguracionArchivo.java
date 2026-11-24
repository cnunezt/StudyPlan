package studyplan.persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import studyplan.modelo.Configuracion;

public class ConfiguracionArchivo {

    private static final String DIAS_RECORDATORIOS = "diasRecordatorios";
    private final Path ruta;

    public ConfiguracionArchivo() {
        this(Paths.get("datos", "configuracion.txt"));
    }

    public ConfiguracionArchivo(Path ruta) {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta no puede ser null.");
        }
        this.ruta = ruta;
    }

    public Configuracion cargar() throws IOException {
        BufferedReader lector;
        try {
            lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8);
        } catch (NoSuchFileException excepcion) {
            return new Configuracion();
        }

        Properties propiedades = new Properties();
        try (BufferedReader entrada = lector) {
            propiedades.load(entrada);
        } catch (IllegalArgumentException excepcion) {
            throw new IOException("El archivo de configuración tiene un formato inválido.", excepcion);
        }

        String valor = propiedades.getProperty(DIAS_RECORDATORIOS);
        if (valor == null) {
            throw new IOException("Falta la propiedad diasRecordatorios en el archivo de configuración.");
        }

        try {
            return new Configuracion(Integer.parseInt(valor.trim()));
        } catch (NumberFormatException excepcion) {
            throw new IOException("diasRecordatorios debe ser un número entero.", excepcion);
        } catch (IllegalArgumentException excepcion) {
            throw new IOException(excepcion.getMessage(), excepcion);
        }
    }

    public void guardar(Configuracion configuracion) throws IOException {
        if (configuracion == null) {
            throw new IOException("La configuración no puede ser null.");
        }
        // Si ya existe una configuración, comprobar que se puede leer antes de reemplazarla.
        cargar();

        Path destino = ruta.toAbsolutePath();
        Files.createDirectories(destino.getParent());
        Path temporal = Files.createTempFile(destino.getParent(), "configuracion-", ".tmp");
        try {
            try (BufferedWriter escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                escritor.write(DIAS_RECORDATORIOS + "=" + configuracion.getDiasRecordatorios());
                escritor.newLine();
            }
            // El reemplazo atómico protege el archivo anterior si falla el movimiento.
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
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
