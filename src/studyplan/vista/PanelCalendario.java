package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import studyplan.modelo.Examen;
import studyplan.modelo.Materia;
import studyplan.modelo.Tarea;
import studyplan.servicio.AgendaServicio;
import studyplan.servicio.MateriaServicio;

/** Presenta el mes en una cuadrícula, destaca los días con pendientes y muestra el detalle de la fecha seleccionada. */
public class PanelCalendario extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_SELECCION = new Color(45, 85, 135);
    private static final Color COLOR_PENDIENTE = new Color(255, 235, 186);
    private static final Color COLOR_HOY = new Color(20, 108, 99);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);
    private static final Locale ESPANOL = Locale.forLanguageTag("es-MX");
    private static final DateTimeFormatter FORMATO_MES =
            DateTimeFormatter.ofPattern("MMMM 'de' uuuu", ESPANOL);
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' uuuu", ESPANOL);

    private final AgendaServicio agendaServicio;
    private final MateriaServicio materiaServicio;
    private final JLabel etiquetaMes = new JLabel("", SwingConstants.CENTER);
    private final JLabel etiquetaFecha = new JLabel();
    private final JLabel leyenda = new JLabel("● Día con pendientes");
    private final JPanel cuadricula = new JPanel(new GridLayout(7, 7, 4, 4));
    private final JTextArea estado = new JTextArea(2, 20);
    private final DefaultTableModel modeloTareas = crearModelo(
            new String[] {"Título", "Materia", "Prioridad", "Estado"});
    private final DefaultTableModel modeloExamenes = crearModelo(
            new String[] {"Horario", "Título", "Materia", "Estado"});
    private LocalDate fechaSeleccionada;

    public PanelCalendario() {
        this(new AgendaServicio(), new MateriaServicio());
    }

    /**
     * Construye el panel con sus dependencias de datos.
     *
     * @param agendaServicio consulta del mes y de las actividades del día
     * @param materiaServicio origen de los nombres de materia
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelCalendario(AgendaServicio agendaServicio, MateriaServicio materiaServicio) {
        if (agendaServicio == null || materiaServicio == null) {
            throw new IllegalArgumentException("Los servicios de agenda y materias son obligatorios.");
        }
        this.agendaServicio = agendaServicio;
        this.materiaServicio = materiaServicio;
        crearContenido();
    }

    private static DefaultTableModel crearModelo(String[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel titulo = new JLabel("Calendario");
        titulo.setFont(Estilos.fuente(Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        add(titulo, BorderLayout.NORTH);

        JPanel navegacion = new JPanel(new BorderLayout(8, 8));
        navegacion.setOpaque(false);
        navegacion.add(crearBoton("Anterior", () -> cambiarMes(-1)), BorderLayout.WEST);
        etiquetaMes.setFont(Estilos.fuente(Font.BOLD, 18));
        etiquetaMes.setForeground(COLOR_TEXTO);
        navegacion.add(etiquetaMes, BorderLayout.CENTER);
        navegacion.add(crearBoton("Siguiente", () -> cambiarMes(1)), BorderLayout.EAST);
        navegacion.add(crearBoton("Hoy", () -> seleccionarFecha(LocalDate.now())), BorderLayout.SOUTH);

        JPanel calendario = new JPanel(new BorderLayout(0, 12));
        calendario.setBackground(Color.WHITE);
        calendario.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        calendario.add(navegacion, BorderLayout.NORTH);
        cuadricula.setOpaque(false);
        calendario.add(cuadricula, BorderLayout.CENTER);
        leyenda.setFont(FUENTE.deriveFont(13f));
        leyenda.setForeground(COLOR_TEXTO);
        calendario.add(leyenda, BorderLayout.SOUTH);

        JPanel actividades = new JPanel(new BorderLayout(0, 8));
        actividades.setOpaque(false);
        etiquetaFecha.setFont(FUENTE);
        etiquetaFecha.setForeground(COLOR_TEXTO);
        actividades.add(etiquetaFecha, BorderLayout.NORTH);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(FUENTE);
        pestanas.addTab("Tareas", crearTabla(modeloTareas));
        pestanas.addTab("Exámenes", crearTabla(modeloExamenes));
        actividades.add(pestanas, BorderLayout.CENTER);
        actividades.setMinimumSize(new Dimension(0, 108));
        actividades.setPreferredSize(new Dimension(0, 165));

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, calendario, actividades);
        division.setResizeWeight(0.6);
        division.setBorder(BorderFactory.createEmptyBorder());
        // En ventanas pequeñas se puede desplazar el contenido sin ocultar los controles.
        add(ContenidoDesplazable.crear(division, true), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.setOpaque(false);
        estado.setFont(Estilos.fuente(Font.PLAIN, 13));
        estado.setForeground(COLOR_TEXTO);
        estado.setOpaque(false);
        estado.setEditable(false);
        estado.setLineWrap(true);
        estado.setWrapStyleWord(true);
        pie.add(new JScrollPane(estado), BorderLayout.CENTER);
        pie.add(crearBoton("Reintentar", () -> recargar()), BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);
    }

    private JButton crearBoton(String texto, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.setFont(Estilos.fuente(Font.PLAIN, 14));
        boton.setBackground(COLOR_SELECCION);
        boton.setForeground(Color.WHITE);
        boton.addActionListener(evento -> accion.run());
        return boton;
    }

    private JScrollPane crearTabla(DefaultTableModel modelo) {
        TablaAdaptable tabla = new TablaAdaptable(modelo);
        tabla.setFont(FUENTE);
        tabla.setForeground(COLOR_TEXTO);
        tabla.getTableHeader().setFont(FUENTE);
        if (modelo == modeloExamenes) {
            tabla.ajustarColumnas(175, 180, 145, 105);
        } else {
            tabla.ajustarColumnas(190, 155, 105, 110);
        }
        tabla.mostrarFilas(3);
        return new JScrollPane(tabla);
    }

    private void cambiarMes(int meses) {
        YearMonth mes = YearMonth.from(fechaSeleccionada).plusMonths(meses);
        seleccionarFecha(mes.atDay(1));
    }

    private void seleccionarFecha(LocalDate fecha) {
        fechaSeleccionada = fecha;
        recargar();
    }

    private void mostrarMes(Set<LocalDate> diasConPendientes) {
        YearMonth mes = YearMonth.from(fechaSeleccionada);
        LocalDate hoy = LocalDate.now();
        etiquetaMes.setText(mes.format(FORMATO_MES));
        cuadricula.removeAll();
        for (String dia : new String[] {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"}) {
            JLabel etiqueta = new JLabel(dia, SwingConstants.CENTER);
            etiqueta.setFont(FUENTE);
            etiqueta.setForeground(COLOR_TEXTO);
            cuadricula.add(etiqueta);
        }
        int espacios = mes.atDay(1).getDayOfWeek().getValue() - 1;
        // Seis semanas permiten mostrar cualquier mes, empezando por lunes.
        for (int celda = 0; celda < 42; celda++) {
            int dia = celda - espacios + 1;
            if (dia < 1 || dia > mes.lengthOfMonth()) {
                cuadricula.add(new JLabel());
            } else {
                LocalDate fecha = mes.atDay(dia);
                cuadricula.add(crearBotonDia(fecha, hoy, diasConPendientes.contains(fecha)));
            }
        }
        cuadricula.revalidate();
        cuadricula.repaint();
    }

    private JButton crearBotonDia(LocalDate fecha, LocalDate hoy, boolean pendiente) {
        String texto = String.valueOf(fecha.getDayOfMonth());
        JButton boton = crearBoton(pendiente ? texto + " ●" : texto, () -> seleccionarFecha(fecha));
        boton.setMargin(new Insets(2, 2, 2, 2));
        boolean seleccionado = fecha.equals(fechaSeleccionada);
        boolean fondoAzul = seleccionado && !pendiente;
        boton.setBackground(pendiente ? COLOR_PENDIENTE : fondoAzul ? COLOR_SELECCION : COLOR_FONDO);
        boton.setForeground(fondoAzul ? Color.WHITE : COLOR_TEXTO);
        boton.setOpaque(true);
        boton.setToolTipText(fecha.format(FORMATO_FECHA) + (pendiente ? " · Día con pendientes" : ""));

        if (fecha.equals(hoy)) {
            boton.setFont(boton.getFont().deriveFont(Font.BOLD));
            Border bordeHoy = BorderFactory.createLineBorder(fondoAzul ? Color.WHITE : COLOR_HOY);
            boton.setBorder(bordeHoy);
        }
        if (seleccionado) {
            Border bordeSeleccion = BorderFactory.createLineBorder(COLOR_SELECCION, 2);
            boton.setBorder(BorderFactory.createCompoundBorder(bordeSeleccion, boton.getBorder()));
        }
        return boton;
    }

    /** Recarga el calendario y el detalle del día seleccionado, o informa si falla la lectura. Se llama desde el hilo de eventos. */
    public void recargar() {
        cargarDatos();
    }

    boolean cargarDatos() {
        if (fechaSeleccionada == null) {
            fechaSeleccionada = LocalDate.now();
        }
        etiquetaFecha.setText(fechaSeleccionada.format(FORMATO_FECHA));
        // Borrar antes de leer evita mostrar actividades de otra fecha si hay un error.
        modeloTareas.setRowCount(0);
        modeloExamenes.setRowCount(0);
        try {
            List<Materia> materias = materiaServicio.listar();
            AgendaServicio.ConsultaMes consulta = agendaServicio.consultarMes(fechaSeleccionada);
            List<Tarea> tareas = consulta.getTareasDelDia();
            List<Examen> examenes = consulta.getExamenesDelDia();
            mostrarMes(consulta.getDiasConPendientes());
            leyenda.setText("● Día con pendientes");
            Map<String, String> nombres = new HashMap<>();
            for (Materia materia : materias) {
                nombres.put(materia.getId(), materia.getNombre());
            }
            for (Tarea tarea : tareas) {
                modeloTareas.addRow(new Object[] {tarea.getTitulo(),
                    nombreMateria(nombres, tarea.getMateriaId()), tarea.getPrioridad(), tarea.getEstado()});
            }
            for (Examen examen : examenes) {
                modeloExamenes.addRow(new Object[] {HorarioExamen.formatear(examen), examen.getTitulo(),
                    nombreMateria(nombres, examen.getMateriaId()),
                    examen.isRealizado() ? "Realizado" : "Pendiente"});
            }
            estado.setText(tareas.isEmpty() && examenes.isEmpty()
                    ? "Sin actividades para este día"
                    : tareas.size() + " tareas y " + examenes.size() + " exámenes.");
        } catch (IOException excepcion) {
            mostrarMes(Collections.emptySet());
            leyenda.setText("Marcas de pendientes no disponibles.");
            estado.setText("No se pudo actualizar el calendario. Usa Reintentar.\n"
                    + excepcion.getMessage());
            estado.setCaretPosition(0);
            return false;
        }
        estado.setCaretPosition(0);
        return true;
    }

    private String nombreMateria(Map<String, String> nombres, String id) {
        return nombres.getOrDefault(id, "Materia no disponible (" + id + ")");
    }
}
