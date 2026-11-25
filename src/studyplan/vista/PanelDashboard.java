package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import studyplan.modelo.Examen;
import studyplan.modelo.Materia;
import studyplan.modelo.ResumenTareas;
import studyplan.modelo.Tarea;
import studyplan.persistencia.ConfiguracionArchivo;
import studyplan.servicio.AgendaServicio;
import studyplan.servicio.EstadisticaServicio;
import studyplan.servicio.MateriaServicio;

/** Resume el avance de las tareas y los próximos compromisos en la pantalla de inicio. */
public class PanelDashboard extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_ACENTO = new Color(45, 85, 135);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final EstadisticaServicio estadisticaServicio;
    private final AgendaServicio agendaServicio;
    private final MateriaServicio materiaServicio;
    private final ConfiguracionArchivo configuracionArchivo;
    private final JLabel detalle = new JLabel();
    private final JProgressBar progreso = new JProgressBar(0, 10000);
    private final JPanel avance = new JPanel(new BorderLayout(0, 12));
    private final JTextArea estadoAvance = crearTexto(2);
    private final Seccion entregas = new Seccion("Próximas entregas", "Título", "Materia", "Fecha");
    private final Seccion examenes = new Seccion("Próximos exámenes", "Título", "Materia", "Fecha", "Horario");
    private final DecimalFormat porcentaje =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    public PanelDashboard() {
        this(new EstadisticaServicio(), new AgendaServicio(), new MateriaServicio());
    }

    public PanelDashboard(EstadisticaServicio estadisticaServicio, AgendaServicio agendaServicio,
            MateriaServicio materiaServicio) {
        this(estadisticaServicio, agendaServicio, materiaServicio, new ConfiguracionArchivo());
    }

    /**
     * Construye la vista con las dependencias indicadas.
     *
     * @param estadisticaServicio servicio que calcula el avance
     * @param agendaServicio origen de próximos compromisos
     * @param materiaServicio origen de los nombres de materia
     * @param configuracionArchivo origen de la duración del periodo
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelDashboard(EstadisticaServicio estadisticaServicio, AgendaServicio agendaServicio,
            MateriaServicio materiaServicio, ConfiguracionArchivo configuracionArchivo) {
        if (estadisticaServicio == null || agendaServicio == null || materiaServicio == null) {
            throw new IllegalArgumentException("Los servicios de estadísticas, agenda y materias son obligatorios.");
        }
        if (configuracionArchivo == null) {
            throw new IllegalArgumentException("El archivo de configuración es obligatorio.");
        }
        this.estadisticaServicio = estadisticaServicio;
        this.agendaServicio = agendaServicio;
        this.materiaServicio = materiaServicio;
        this.configuracionArchivo = configuracionArchivo;
        crearContenido();
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel cabecera = new JPanel(new BorderLayout(8, 0));
        cabecera.setOpaque(false);
        JLabel titulo = crearTitulo("Inicio", 28);
        cabecera.add(titulo, BorderLayout.CENTER);
        JButton actualizar = new JButton("Actualizar / Reintentar");
        actualizar.setFont(Estilos.fuente(Font.PLAIN, 14));
        actualizar.setBackground(COLOR_ACENTO);
        actualizar.setForeground(Color.WHITE);
        actualizar.addActionListener(evento -> recargar());
        cabecera.add(actualizar, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        JPanel tarjetaAvance = crearTarjeta();
        tarjetaAvance.add(crearTitulo("Avance de tareas", 20), BorderLayout.NORTH);
        avance.setOpaque(false);
        detalle.setFont(FUENTE);
        detalle.setForeground(COLOR_TEXTO);
        progreso.setFont(FUENTE);
        progreso.setForeground(COLOR_ACENTO);
        progreso.setStringPainted(true);
        avance.add(detalle, BorderLayout.NORTH);
        avance.add(progreso, BorderLayout.CENTER);
        avance.setVisible(false);
        tarjetaAvance.add(avance, BorderLayout.CENTER);
        estadoAvance.setText("Pulsa Actualizar para consultar.");
        tarjetaAvance.add(Estilos.desplazarTexto(estadoAvance), BorderLayout.SOUTH);

        // Una sola columna conserva el espacio de lectura al reducir la ventana.
        JPanel tarjetas = new JPanel(new GridBagLayout());
        tarjetas.setOpaque(false);
        GridBagConstraints restricciones = new GridBagConstraints();
        restricciones.gridwidth = GridBagConstraints.REMAINDER;
        restricciones.weightx = 1;
        restricciones.fill = GridBagConstraints.HORIZONTAL;
        restricciones.insets = new Insets(0, 0, 16, 0);
        tarjetas.add(tarjetaAvance, restricciones);
        restricciones.weighty = 1;
        restricciones.fill = GridBagConstraints.BOTH;
        tarjetas.add(entregas, restricciones);
        tarjetas.add(examenes, restricciones);
        add(ContenidoDesplazable.crear(tarjetas, true), BorderLayout.CENTER);
    }

    /** Actualiza el avance y los compromisos con los datos y la preferencia guardados. Se llama desde el hilo de eventos. */
    public void recargar() {
        cargarDatos();
    }

    boolean cargarDatos() {
        boolean cargaCorrecta = true;
        avance.setVisible(false);
        entregas.limpiar();
        examenes.limpiar();

        try {
            ResumenTareas resumen = estadisticaServicio.calcularResumen();
            detalle.setText(resumen.getCompletadas() + " de " + resumen.getTotal() + " tareas completadas");
            double valor = resumen.getPorcentajeCompletado();
            progreso.setValue((int) Math.round(valor * 100));
            progreso.setString(porcentaje.format(valor) + " %");
            estadoAvance.setText(resumen.getTotal() == 0 ? "Aún no hay tareas registradas." : "Avance actualizado.");
            avance.setVisible(true);
        } catch (IOException excepcion) {
            cargaCorrecta = false;
            estadoAvance.setText(mensajeError("el avance de tareas", excepcion));
        }
        estadoAvance.setCaretPosition(0);

        cargaCorrecta &= cargarCompromisos();
        revalidate();
        repaint();
        return cargaCorrecta;
    }

    private boolean cargarCompromisos() {
        int dias;
        try {
            dias = configuracionArchivo.cargar().getDiasRecordatorios();
        } catch (IOException excepcion) {
            String mensaje = mensajeError("la configuración de próximos compromisos", excepcion);
            entregas.mostrarMensaje(mensaje);
            examenes.mostrarMensaje(mensaje);
            // La recarga tras restaurar solo comprueba la lectura de los datos académicos.
            return true;
        }

        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();
        LocalDate hasta = agendaServicio.ultimoDiaPeriodo(hoy, dias);
        String periodo = "Del " + hoy.format(FECHA) + " al " + hasta.format(FECHA)
                + " (ambas fechas incluidas).";
        entregas.periodo.setText(periodo);
        examenes.periodo.setText(periodo + " Desde la hora actual de hoy.");

        Map<String, String> nombres = new HashMap<>();
        try {
            for (Materia materia : materiaServicio.listar()) {
                nombres.put(materia.getId(), materia.getNombre());
            }
        } catch (IOException excepcion) {
            String mensaje = mensajeError("las materias", excepcion);
            entregas.mostrarMensaje(mensaje);
            examenes.mostrarMensaje(mensaje);
            return false;
        }
        boolean entregasCargadas = cargarEntregas(hoy, dias, nombres);
        boolean examenesCargados = cargarExamenes(ahora, dias, nombres);
        return entregasCargadas && examenesCargados;
    }

    private boolean cargarEntregas(LocalDate hoy, int dias, Map<String, String> nombres) {
        try {
            List<Tarea> tareas = agendaServicio.tareasProximas(hoy, dias);
            for (Tarea tarea : tareas.subList(0, Math.min(5, tareas.size()))) {
                entregas.modelo.addRow(new Object[] {tarea.getTitulo(),
                    nombreMateria(nombres, tarea.getMateriaId()), tarea.getFechaEntrega().format(FECHA)});
            }
            entregas.mostrarMensaje(tareas.isEmpty() ? "Sin entregas en este periodo."
                    : "Mostrando " + Math.min(5, tareas.size()) + " de " + tareas.size() + " entregas.");
            return true;
        } catch (IOException excepcion) {
            entregas.mostrarMensaje(mensajeError("las próximas entregas", excepcion));
            return false;
        }
    }

    private boolean cargarExamenes(LocalDateTime ahora, int dias, Map<String, String> nombres) {
        try {
            List<Examen> lista = agendaServicio.examenesProximos(ahora, dias);
            for (Examen examen : lista.subList(0, Math.min(5, lista.size()))) {
                examenes.modelo.addRow(new Object[] {examen.getTitulo(),
                    nombreMateria(nombres, examen.getMateriaId()), examen.getFecha().format(FECHA),
                    HorarioExamen.formatear(examen)});
            }
            examenes.mostrarMensaje(lista.isEmpty() ? "Sin exámenes en este periodo."
                    : "Mostrando " + Math.min(5, lista.size()) + " de " + lista.size() + " exámenes.");
            return true;
        } catch (IOException excepcion) {
            examenes.mostrarMensaje(mensajeError("los próximos exámenes", excepcion));
            return false;
        }
    }

    private static String nombreMateria(Map<String, String> nombres, String id) {
        return nombres.getOrDefault(id, "Materia no disponible (" + id + ")");
    }

    private static String mensajeError(String consulta, IOException excepcion) {
        return "No se pudo leer " + consulta + ". Pulsa Actualizar / Reintentar.\n" + excepcion.getMessage();
    }

    private static JPanel crearTarjeta() {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 12));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        return tarjeta;
    }

    private static JLabel crearTitulo(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Estilos.fuente(Font.BOLD, tamano));
        etiqueta.setForeground(COLOR_TEXTO);
        return etiqueta;
    }

    private static JTextArea crearTexto(int filas) {
        JTextArea texto = new JTextArea(filas, 20);
        texto.setFont(Estilos.fuente(Font.PLAIN, 13));
        texto.setForeground(COLOR_TEXTO);
        texto.setOpaque(false);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        return texto;
    }

    /** Agrupa una tabla de compromisos con su mensaje de estado. */
    private static class Seccion extends JPanel {
        private final JTextArea periodo = crearTexto(2);
        private final JTextArea estado = crearTexto(2);
        private final DefaultTableModel modelo;

        Seccion(String titulo, String... columnas) {
            super(new BorderLayout(0, 8));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
            JPanel cabecera = new JPanel(new BorderLayout(0, 8));
            cabecera.setOpaque(false);
            cabecera.add(crearTitulo(titulo, 20), BorderLayout.NORTH);
            cabecera.add(Estilos.desplazarTexto(periodo), BorderLayout.CENTER);
            add(cabecera, BorderLayout.NORTH);
            modelo = new DefaultTableModel(columnas, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };
            TablaAdaptable tabla = new TablaAdaptable(modelo);
            tabla.setFont(FUENTE);
            tabla.setForeground(COLOR_TEXTO);
            tabla.getTableHeader().setFont(FUENTE);
            int[] anchos = new int[columnas.length];
            for (int i = 0; i < columnas.length; i++) {
                anchos[i] = columnas[i].equals("Horario") ? 160 : i < 2 ? 160 : 105;
            }
            tabla.ajustarColumnas(anchos);
            tabla.mostrarFilas(2);
            add(new JScrollPane(tabla), BorderLayout.CENTER);
            add(Estilos.desplazarTexto(estado), BorderLayout.SOUTH);
            mostrarMensaje("Pulsa Actualizar para consultar.");
        }

        void limpiar() {
            modelo.setRowCount(0);
            periodo.setText("");
            mostrarMensaje("");
        }

        void mostrarMensaje(String mensaje) {
            estado.setText(mensaje);
            estado.setCaretPosition(0);
        }
    }
}
