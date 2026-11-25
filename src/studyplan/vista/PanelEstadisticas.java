package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextArea;
import studyplan.modelo.ResumenTareas;
import studyplan.servicio.EstadisticaServicio;

/** Muestra el conteo por estado y una barra de avance de las tareas guardadas. */
public class PanelEstadisticas extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);

    private final EstadisticaServicio estadisticaServicio;
    private final JPanel resultados = new JPanel(new BorderLayout(0, 24));
    private final JLabel total = crearEtiqueta();
    private final JLabel pendientes = crearEtiqueta();
    private final JLabel enProceso = crearEtiqueta();
    private final JLabel completadas = crearEtiqueta();
    private final JLabel detalle = crearEtiqueta();
    private final JProgressBar progreso = new JProgressBar(0, 10000);
    private final JTextArea estado = new JTextArea(3, 20);
    private final DecimalFormat formatoPorcentaje =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    public PanelEstadisticas() {
        this(new EstadisticaServicio());
    }

    /**
     * Construye el panel con sus dependencias de datos.
     *
     * @param estadisticaServicio servicio que calcula el resumen de tareas
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelEstadisticas(EstadisticaServicio estadisticaServicio) {
        if (estadisticaServicio == null) {
            throw new IllegalArgumentException("El servicio de estadísticas no puede ser null.");
        }
        this.estadisticaServicio = estadisticaServicio;
        crearContenido();
    }

    private static JLabel crearEtiqueta() {
        JLabel etiqueta = new JLabel();
        etiqueta.setFont(FUENTE);
        etiqueta.setForeground(COLOR_TEXTO);
        return etiqueta;
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel cabecera = new JPanel(new BorderLayout(8, 0));
        cabecera.setOpaque(false);
        JLabel titulo = crearEtiqueta();
        titulo.setText("Estadísticas");
        titulo.setFont(Estilos.fuente(Font.BOLD, 28));
        cabecera.add(titulo, BorderLayout.CENTER);
        JButton actualizar = new JButton("Actualizar");
        actualizar.setFont(Estilos.fuente(Font.PLAIN, 14));
        actualizar.setBackground(new Color(45, 85, 135));
        actualizar.setForeground(Color.WHITE);
        actualizar.addActionListener(evento -> recargar());
        cabecera.add(actualizar, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        resultados.setBackground(Color.WHITE);
        resultados.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JPanel conteos = new JPanel(new GridLayout(4, 1, 0, 16));
        conteos.setOpaque(false);
        conteos.add(total);
        conteos.add(pendientes);
        conteos.add(enProceso);
        conteos.add(completadas);
        resultados.add(conteos, BorderLayout.NORTH);

        JPanel avance = new JPanel(new BorderLayout(0, 12));
        avance.setOpaque(false);
        progreso.setFont(FUENTE);
        progreso.setStringPainted(true);
        progreso.setForeground(new Color(45, 85, 135));
        avance.add(progreso, BorderLayout.NORTH);
        avance.add(detalle, BorderLayout.SOUTH);
        resultados.add(avance, BorderLayout.SOUTH);
        JPanel contenedor = new JPanel(new BorderLayout(0, 16));
        contenedor.setOpaque(false);
        contenedor.add(resultados, BorderLayout.NORTH);
        add(ContenidoDesplazable.crear(contenedor, false), BorderLayout.CENTER);
        resultados.setVisible(false);

        estado.setFont(Estilos.fuente(Font.PLAIN, 13));
        estado.setForeground(COLOR_TEXTO);
        estado.setOpaque(false);
        estado.setEditable(false);
        estado.setLineWrap(true);
        estado.setWrapStyleWord(true);
        estado.setText("Pulsa Actualizar para consultar.");
        contenedor.add(Estilos.desplazarTexto(estado), BorderLayout.CENTER);
    }

    /** Recalcula el avance a partir de los datos guardados y actualiza los indicadores. Se llama desde el hilo de eventos. */
    public void recargar() {
        cargarDatos();
    }

    boolean cargarDatos() {
        boolean cargaCorrecta = true;
        resultados.setVisible(false);
        try {
            ResumenTareas resumen = estadisticaServicio.calcularResumen();
            total.setText("Total de tareas: " + resumen.getTotal());
            pendientes.setText("Pendientes: " + resumen.getPendientes());
            enProceso.setText("En proceso: " + resumen.getEnProceso());
            completadas.setText("Completadas: " + resumen.getCompletadas());
            double porcentaje = resumen.getPorcentajeCompletado();
            // La barra usa centésimas de porcentaje; el resumen conserva su precisión.
            progreso.setValue((int) Math.round(porcentaje * 100));
            progreso.setString(formatoPorcentaje.format(porcentaje) + " %");
            detalle.setText(resumen.getCompletadas() + " de " + resumen.getTotal() + " tareas completadas");
            estado.setText(resumen.getTotal() == 0 ? "Sin tareas registradas" : "Estadísticas actualizadas.");
            resultados.setVisible(true);
        } catch (IOException excepcion) {
            cargaCorrecta = false;
            estado.setText("No se pudieron cargar las estadísticas. Pulsa Actualizar para reintentar.\n"
                    + excepcion.getMessage());
        }
        estado.setCaretPosition(0);
        revalidate();
        repaint();
        return cargaCorrecta;
    }
}
