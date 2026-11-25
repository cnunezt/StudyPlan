package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import studyplan.modelo.Examen;
import studyplan.modelo.Materia;
import studyplan.modelo.Tarea;
import studyplan.persistencia.ConfiguracionArchivo;
import studyplan.servicio.AgendaServicio;
import studyplan.servicio.MateriaServicio;

/** Agrupa tareas vencidas, próximas entregas y próximos exámenes en pestañas de consulta. */
public class PanelRecordatorios extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final AgendaServicio agendaServicio;
    private final MateriaServicio materiaServicio;
    private final ConfiguracionArchivo configuracionArchivo;
    private final JTextArea intervalo = crearTexto(3);
    private final Seccion vencidas = new Seccion("Materia", "Título", "Fecha de entrega", "Prioridad");
    private final Seccion proximas = new Seccion("Materia", "Título", "Fecha de entrega", "Prioridad");
    private final Seccion examenes = new Seccion("Materia", "Título", "Fecha", "Horario");

    public PanelRecordatorios() {
        this(new AgendaServicio(), new MateriaServicio());
    }

    public PanelRecordatorios(AgendaServicio agendaServicio, MateriaServicio materiaServicio) {
        this(agendaServicio, materiaServicio, new ConfiguracionArchivo());
    }

    /**
     * Construye el panel con las dependencias indicadas.
     *
     * @param agendaServicio servicio de consultas por fecha
     * @param materiaServicio origen de los nombres de materia
     * @param configuracionArchivo origen de la duración del periodo
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelRecordatorios(AgendaServicio agendaServicio, MateriaServicio materiaServicio,
            ConfiguracionArchivo configuracionArchivo) {
        if (agendaServicio == null || materiaServicio == null) {
            throw new IllegalArgumentException("Los servicios de agenda y materias son obligatorios.");
        }
        if (configuracionArchivo == null) {
            throw new IllegalArgumentException("El archivo de configuración es obligatorio.");
        }
        this.agendaServicio = agendaServicio;
        this.materiaServicio = materiaServicio;
        this.configuracionArchivo = configuracionArchivo;
        crearContenido();
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel cabecera = new JPanel(new BorderLayout(8, 12));
        cabecera.setOpaque(false);
        JLabel titulo = new JLabel("Recordatorios");
        titulo.setFont(Estilos.fuente(Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        cabecera.add(titulo, BorderLayout.CENTER);
        JButton actualizar = new JButton("Actualizar");
        actualizar.setFont(Estilos.fuente(Font.PLAIN, 14));
        actualizar.setBackground(new Color(45, 85, 135));
        actualizar.setForeground(Color.WHITE);
        actualizar.addActionListener(evento -> recargar());
        cabecera.add(actualizar, BorderLayout.EAST);
        cabecera.add(Estilos.desplazarTexto(intervalo), BorderLayout.SOUTH);
        add(cabecera, BorderLayout.NORTH);

        // Las pestañas se distribuyen en varias filas si se reduce la ventana.
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(FUENTE);
        pestanas.addTab("Tareas vencidas", vencidas);
        pestanas.addTab("Tareas por entregar", proximas);
        pestanas.addTab("Exámenes próximos", examenes);
        add(ContenidoDesplazable.crear(pestanas, true), BorderLayout.CENTER);
    }

    /** Actualiza los compromisos y el intervalo de fechas con la hora local y la preferencia guardada. Se llama desde el hilo de eventos. */
    public void recargar() {
        cargarDatos();
    }

    boolean cargarDatos() {
        boolean cargaCorrecta = true;
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate hoy = ahora.toLocalDate();
        vencidas.limpiar();
        proximas.limpiar();
        examenes.limpiar();
        Integer dias = cargarPeriodo(ahora);

        Map<String, String> nombres = new HashMap<>();
        try {
            for (Materia materia : materiaServicio.listar()) {
                nombres.put(materia.getId(), materia.getNombre());
            }
        } catch (IOException excepcion) {
            String mensaje = "No se pudieron leer las materias. Pulsa Actualizar para reintentar.\n"
                    + excepcion.getMessage();
            vencidas.mostrarMensaje(mensaje);
            if (dias != null) {
                proximas.mostrarMensaje(mensaje);
                examenes.mostrarMensaje(mensaje);
            }
            return false;
        }

        try {
            mostrarTareas(vencidas, agendaServicio.tareasVencidas(hoy), nombres, "Sin tareas vencidas");
        } catch (IOException excepcion) {
            cargaCorrecta = false;
            vencidas.mostrarError("las tareas vencidas", excepcion);
        }
        if (dias == null) {
            // La recarga tras restaurar solo comprueba la lectura de los datos académicos.
            return cargaCorrecta;
        }
        try {
            mostrarTareas(proximas, agendaServicio.tareasProximas(hoy, dias), nombres, "Sin tareas por entregar");
        } catch (IOException excepcion) {
            cargaCorrecta = false;
            proximas.mostrarError("las tareas por entregar", excepcion);
        }
        try {
            List<Examen> lista = agendaServicio.examenesProximos(ahora, dias);
            for (Examen examen : lista) {
                examenes.modelo.addRow(new Object[] {nombreMateria(nombres, examen.getMateriaId()),
                    examen.getTitulo(), examen.getFecha().format(FORMATO_FECHA), HorarioExamen.formatear(examen)});
            }
            examenes.mostrarMensaje(lista.isEmpty() ? "Sin exámenes próximos" : lista.size() + " exámenes próximos.");
        } catch (IOException excepcion) {
            cargaCorrecta = false;
            examenes.mostrarError("los exámenes próximos", excepcion);
        }
        return cargaCorrecta;
    }

    private Integer cargarPeriodo(LocalDateTime ahora) {
        try {
            int dias = configuracionArchivo.cargar().getDiasRecordatorios();
            LocalDate hoy = ahora.toLocalDate();
            LocalDate hasta = agendaServicio.ultimoDiaPeriodo(hoy, dias);
            intervalo.setText("Actividades próximas: del " + hoy.format(FORMATO_FECHA)
                    + " al " + hasta.format(FORMATO_FECHA) + " (ambas fechas incluidas).\n"
                    + "Exámenes desde las " + HorarioExamen.formatear(ahora.toLocalTime())
                    + " de hoy. Las tareas vencidas son anteriores a hoy.");
            intervalo.setCaretPosition(0);
            return dias;
        } catch (IOException excepcion) {
            String mensaje = "No se pudo leer la configuración. Pulsa Actualizar para reintentar.";
            intervalo.setText(mensaje);
            intervalo.setCaretPosition(0);
            String detalle = mensaje + "\n" + excepcion.getMessage();
            proximas.mostrarMensaje(detalle);
            examenes.mostrarMensaje(detalle);
            return null;
        }
    }

    private void mostrarTareas(Seccion seccion, List<Tarea> tareas, Map<String, String> nombres,
            String mensajeVacio) {
        for (Tarea tarea : tareas) {
            seccion.modelo.addRow(new Object[] {nombreMateria(nombres, tarea.getMateriaId()),
                tarea.getTitulo(), tarea.getFechaEntrega().format(FORMATO_FECHA), tarea.getPrioridad()});
        }
        seccion.mostrarMensaje(tareas.isEmpty() ? mensajeVacio : tareas.size() + " tareas.");
    }

    private String nombreMateria(Map<String, String> nombres, String id) {
        return nombres.getOrDefault(id, "Materia no disponible (" + id + ")");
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
        private final DefaultTableModel modelo;
        private final JTextArea estado = crearTexto(3);

        Seccion(String... columnas) {
            super(new BorderLayout(0, 8));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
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
            for (int columna = 0; columna < columnas.length; columna++) {
                anchos[columna] = columnas[columna].equals("Horario") ? 165 : columna < 2 ? 175 : 145;
            }
            tabla.ajustarColumnas(anchos);
            tabla.mostrarFilas(4);
            add(new JScrollPane(tabla), BorderLayout.CENTER);
            add(Estilos.desplazarTexto(estado), BorderLayout.SOUTH);
            mostrarMensaje("Pulsa Actualizar para consultar.");
        }

        void limpiar() {
            modelo.setRowCount(0);
            mostrarMensaje("");
        }

        void mostrarMensaje(String mensaje) {
            estado.setText(mensaje);
            estado.setCaretPosition(0);
        }

        void mostrarError(String consulta, IOException excepcion) {
            mostrarMensaje("No se pudieron leer " + consulta + ". Pulsa Actualizar para reintentar.\n"
                    + excepcion.getMessage());
        }
    }
}
