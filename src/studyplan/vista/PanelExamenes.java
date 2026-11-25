package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import studyplan.modelo.Materia;
import studyplan.modelo.Examen;
import studyplan.servicio.ExamenServicio;
import studyplan.servicio.MateriaServicio;

/** Gestiona los exámenes con selectores de fecha y horario y una lista de materias asociadas por ID. */
public class PanelExamenes extends JPanel {

    /** Identifica la acción que motivó la recarga para mostrar el mensaje adecuado si falla. */
    private enum Operacion {
        CARGA, GUARDADO, ELIMINACION, RESTAURACION
    }

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);

    private final ExamenServicio servicio;
    private final MateriaServicio materiaServicio;
    private final JComboBox<String> campoMateria = new JComboBox<>();
    private final SelectorFecha campoFecha = new SelectorFecha();
    private final SelectorHora campoInicio = new SelectorHora("Hora de inicio");
    private final SelectorHora campoFin = new SelectorHora("Hora de finalización");
    private final JCheckBox campoRealizado = new JCheckBox("Realizado");
    private final JTextField campoTitulo = new JTextField();
    private final JTextArea campoTemas = new JTextArea(3, 20);
    private final JButton botonAgregar = new JButton("Agregar");
    private final JButton botonActualizar = new JButton("Actualizar");
    private final JButton botonEliminar = new JButton("Eliminar");
    private final JButton botonLimpiar = new JButton("Limpiar");
    private final JButton botonRecargar = new JButton("Recargar");
    private final JLabel estado = new JLabel("Exámenes pendientes de carga.");
    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new String[] {"Materia", "Título", "Fecha", "Hora de inicio", "Hora de finalización", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final TablaAdaptable tabla = new TablaAdaptable(modeloTabla);
    private List<Materia> materias = new ArrayList<>();
    private List<Examen> examenes = new ArrayList<>();
    private String idSeleccionado;
    private boolean cargaValida;
    private boolean edicionBloqueada;

    public PanelExamenes() {
        this(new ExamenServicio(), new MateriaServicio());
    }

    /**
     * Construye el panel con sus dependencias de datos.
     *
     * @param servicio servicio que guarda y carga los exámenes
     * @param materiaServicio origen de las materias del formulario
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelExamenes(ExamenServicio servicio, MateriaServicio materiaServicio) {
        if (servicio == null || materiaServicio == null) {
            throw new IllegalArgumentException("Los servicios de exámenes y materias son obligatorios.");
        }
        this.servicio = servicio;
        this.materiaServicio = materiaServicio;
        crearContenido();
        conectarEventos();
        limpiar();
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel titulo = new JLabel("Exámenes");
        titulo.setFont(Estilos.fuente(Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        add(titulo, BorderLayout.NORTH);

        JPanel formulario = crearFormulario();
        JPanel botones = new JPanel(new GridLayout(0, 3, 8, 8));
        botones.setOpaque(false);
        for (JButton boton : new JButton[] {botonAgregar, botonActualizar, botonEliminar,
                botonLimpiar, botonRecargar}) {
            boton.setFont(Estilos.fuente(Font.PLAIN, 14));
            boton.setForeground(Color.WHITE);
            boton.setBackground(new Color(45, 85, 135));
            botones.add(boton);
        }
        JPanel edicion = new JPanel(new BorderLayout(0, 12));
        edicion.setBackground(Color.WHITE);
        edicion.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        edicion.add(ContenidoDesplazable.crear(formulario, true), BorderLayout.CENTER);
        edicion.add(botones, BorderLayout.SOUTH);

        tabla.setFont(FUENTE);
        tabla.setForeground(COLOR_TEXTO);
        tabla.getTableHeader().setFont(FUENTE);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.ajustarColumnas(145, 185, 110, 125, 155, 100);
        tabla.mostrarFilas(7);
        JScrollPane desplazamientoTabla = new JScrollPane(tabla);
        // Cada fila del modelo corresponde a la misma posición en examenes.
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                edicion, desplazamientoTabla);
        division.setResizeWeight(0);
        division.setBorder(BorderFactory.createEmptyBorder());
        edicion.setMinimumSize(new Dimension(0, botones.getPreferredSize().height + 84));
        desplazamientoTabla.setMinimumSize(new Dimension(0,
                tabla.getTableHeader().getPreferredSize().height + 2 * tabla.getRowHeight()
                        + desplazamientoTabla.getHorizontalScrollBar().getPreferredSize().height));
        division.setDividerLocation(edicion.getPreferredSize().height);
        add(division, BorderLayout.CENTER);

        estado.setFont(Estilos.fuente(Font.PLAIN, 13));
        estado.setForeground(COLOR_TEXTO);
        add(estado, BorderLayout.SOUTH);
        actualizarBotones();
    }

    private JPanel crearFormulario() {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setOpaque(false);
        campoTitulo.setFont(FUENTE);
        campoMateria.setFont(FUENTE);
        campoMateria.setPrototypeDisplayValue("Materia y profesor");
        campoRealizado.setFont(FUENTE);
        campoRealizado.setOpaque(false);
        campoTemas.setFont(FUENTE);
        campoTemas.setLineWrap(true);
        campoTemas.setWrapStyleWord(true);
        String[] etiquetas = {"Materia *", "Título *", "Fecha (yyyy-MM-dd) *",
            "Hora de inicio *", "Hora de finalización *", "Temas", "Estado"};
        java.awt.Component[] campos = {campoMateria, campoTitulo, campoFecha,
            campoInicio, campoFin, new JScrollPane(campoTemas), campoRealizado};
        int filaTemas = 5;
        for (int fila = 0; fila < etiquetas.length; fila++) {
            GridBagConstraints posicion = new GridBagConstraints();
            posicion.gridx = 0;
            posicion.gridy = fila;
            posicion.anchor = GridBagConstraints.NORTHWEST;
            posicion.insets = new Insets(0, 0, 8, 12);
            JLabel etiqueta = new JLabel(etiquetas[fila]);
            etiqueta.setFont(FUENTE);
            etiqueta.setForeground(COLOR_TEXTO);
            etiqueta.setLabelFor(fila == filaTemas ? campoTemas : campos[fila]);
            formulario.add(etiqueta, posicion);
            posicion.gridx = 1;
            posicion.weightx = 1;
            posicion.weighty = fila == filaTemas ? 1 : 0;
            posicion.fill = fila == filaTemas ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
            posicion.insets = new Insets(0, 0, 8, 0);
            formulario.add(campos[fila], posicion);
        }
        return formulario;
    }

    private void conectarEventos() {
        botonAgregar.addActionListener(evento -> guardar(false));
        botonActualizar.addActionListener(evento -> guardar(true));
        botonEliminar.addActionListener(evento -> eliminar());
        botonLimpiar.addActionListener(evento -> limpiar());
        botonRecargar.addActionListener(evento -> recargar());
        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                seleccionarExamen();
            }
        });
    }

    private void seleccionarExamen() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || !cargaValida) {
            idSeleccionado = null;
            campoRealizado.setSelected(false);
        } else {
            Examen examen = examenes.get(tabla.convertRowIndexToModel(fila));
            idSeleccionado = examen.getId();
            campoMateria.setSelectedIndex(indiceMateria(examen.getMateriaId()));
            campoTitulo.setText(examen.getTitulo());
            campoTemas.setText(examen.getTemas());
            campoFecha.setFecha(examen.getFecha());
            campoInicio.setHora(examen.getHoraInicio());
            campoFin.setHora(examen.getHoraFin());
            campoRealizado.setSelected(examen.isRealizado());
        }
        actualizarBotones();
    }

    private int indiceMateria(String id) {
        for (int indice = 0; indice < materias.size(); indice++) {
            if (materias.get(indice).getId().equals(id)) {
                return indice;
            }
        }
        return -1;
    }

    private String nombreMateria(String id) {
        int indice = indiceMateria(id);
        return indice < 0 ? "Materia no disponible (" + id + ")" : etiquetaMateria(materias.get(indice));
    }

    private String etiquetaMateria(Materia materia) {
        boolean nombreRepetido = false;
        boolean profesorRepetido = false;
        for (Materia otra : materias) {
            if (!materia.getId().equals(otra.getId()) && materia.getNombre().equals(otra.getNombre())) {
                nombreRepetido = true;
                if (materia.getProfesor().equals(otra.getProfesor())) {
                    profesorRepetido = true;
                }
            }
        }
        String etiqueta = materia.getNombre();
        if (nombreRepetido) {
            etiqueta += " — " + (materia.getProfesor().isEmpty() ? "Sin profesor" : materia.getProfesor());
        }
        if (profesorRepetido) {
            etiqueta += " (" + materia.getId() + ")";
        }
        return etiqueta;
    }

    private void guardar(boolean actualizar) {
        if (edicionBloqueada || !cargaValida || (actualizar && idSeleccionado == null)
                || (!actualizar && idSeleccionado != null)) {
            return;
        }
        LocalDate fecha = campoFecha.getFecha();
        if (fecha == null) {
            mostrarError("Fecha del examen obligatoria", "Selecciona la fecha con el botón Calendario.");
            return;
        }
        if (!campoInicio.confirmarEdicion() || !campoFin.confirmarEdicion()) {
            return;
        }
        LocalTime inicio = campoInicio.getHora();
        LocalTime fin = campoFin.getHora();
        int indice = campoMateria.getSelectedIndex();
        String materiaId = indice < 0 ? null : materias.get(indice).getId();
        try {
            if (actualizar) {
                servicio.actualizar(idSeleccionado, materiaId, campoTitulo.getText(),
                        fecha, inicio, fin, campoTemas.getText(), campoRealizado.isSelected());
            } else {
                servicio.agregar(materiaId, campoTitulo.getText(), fecha, inicio, fin, campoTemas.getText());
            }
        } catch (IllegalArgumentException excepcion) {
            mostrarError("Revisa los datos", excepcion.getMessage());
            return;
        } catch (IOException excepcion) {
            cargaValida = false;
            tabla.setEnabled(false);
            actualizarBotones();
            estado.setText("Guardado fallido. Formulario conservado; usa Recargar.");
            mostrarError("Error al guardar", "No se pudo guardar el examen. El formulario se conserva.\n"
                    + "Usa Recargar para comprobar la lista antes de volver a guardar.\n"
                    + excepcion.getMessage());
            return;
        }
        // El guardado terminó: borrar los datos evita registrar el mismo examen dos veces.
        limpiar();
        recargar(Operacion.GUARDADO);
    }

    private void eliminar() {
        int fila = tabla.getSelectedRow();
        if (edicionBloqueada || !cargaValida || fila < 0 || idSeleccionado == null) {
            return;
        }
        Examen examen = examenes.get(tabla.convertRowIndexToModel(fila));
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Deseas eliminar el examen «" + examen.getTitulo() + "»? Esta acción no se puede deshacer.",
                "Eliminar examen", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            servicio.eliminar(examen.getId());
        } catch (IllegalArgumentException excepcion) {
            mostrarError("No se pudo eliminar el examen", excepcion.getMessage());
            return;
        } catch (IOException excepcion) {
            mostrarError("Error al eliminar", "No se pudo eliminar el examen. El formulario se conserva.\n"
                    + excepcion.getMessage());
            return;
        }
        limpiar();
        recargar(Operacion.ELIMINACION);
    }

    /** Vuelve a leer las materias y los exámenes y actualiza el formulario y la tabla. Se llama desde el hilo de eventos. */
    public void recargar() {
        recargar(Operacion.CARGA);
    }

    boolean recargarTrasRestaurar() {
        limpiar();
        return recargar(Operacion.RESTAURACION);
    }

    void bloquearEdicion() {
        edicionBloqueada = true;
        campoTitulo.setEditable(false);
        campoTemas.setEditable(false);
        campoMateria.setEnabled(false);
        limpiar();
    }

    private boolean recargar(Operacion operacion) {
        try {
            // Cargar ambas listas antes de modificar el contenido visible.
            List<Materia> materiasCargadas = materiaServicio.listar();
            List<Examen> examenesCargados = servicio.listar();
            tabla.clearSelection();
            materias = materiasCargadas;
            examenes = examenesCargados;
            campoMateria.removeAllItems();
            for (Materia materia : materias) {
                campoMateria.addItem(etiquetaMateria(materia));
            }
            modeloTabla.setRowCount(0);
            for (Examen examen : examenes) {
                modeloTabla.addRow(new Object[] {nombreMateria(examen.getMateriaId()), examen.getTitulo(),
                    examen.getFecha(), HorarioExamen.formatear(examen.getHoraInicio()),
                    examen.getHoraFin() == null ? "Sin especificar" : HorarioExamen.formatear(examen.getHoraFin()),
                    examen.isRealizado() ? "Realizado" : "Pendiente"});
            }
            cargaValida = true;
            tabla.setEnabled(true);
            limpiar();
            if (operacion == Operacion.ELIMINACION) {
                estado.setText("Examen eliminado. Lista actualizada.");
            } else {
                estado.setText(materias.isEmpty() ? "Registra una materia en Materias para agregar exámenes"
                        : operacion == Operacion.GUARDADO ? "Examen guardado. Lista actualizada."
                        : "Lista actualizada: " + examenes.size() + " exámenes.");
            }
            return true;
        } catch (IOException excepcion) {
            cargaValida = false;
            tabla.setEnabled(false);
            actualizarBotones();
            if (operacion == Operacion.RESTAURACION) {
                modeloTabla.setRowCount(0);
                campoMateria.removeAllItems();
                estado.setText("No se pudo actualizar la lista. Reinicia StudyPlan.");
            } else if (operacion == Operacion.ELIMINACION) {
                estado.setText("Examen eliminado. Recarga pendiente; usa Recargar.");
                mostrarError("Examen eliminado", "El examen se eliminó, pero no se pudo actualizar la vista.\n"
                        + "Usa Recargar para actualizar la lista.\n" + excepcion.getMessage());
            } else if (operacion == Operacion.GUARDADO) {
                estado.setText("Examen guardado. Recarga pendiente; usa Recargar.");
                mostrarError("Guardado realizado; error al recargar",
                        "El examen ya se guardó, pero no se pudo actualizar la lista.\n"
                        + "No vuelvas a agregarlo. Usa Recargar.\n" + excepcion.getMessage());
            } else {
                estado.setText("Carga fallida. Lista sin verificar; usa Recargar.");
                mostrarError("Error al cargar", "No se pudieron cargar las materias o exámenes.\n"
                        + "Usa Recargar para habilitar el guardado.\n" + excepcion.getMessage());
            }
            return false;
        }
    }

    private void limpiar() {
        tabla.clearSelection();
        idSeleccionado = null;
        campoMateria.setSelectedIndex(materias.isEmpty() ? -1 : 0);
        campoTitulo.setText("");
        campoTemas.setText("");
        campoFecha.limpiar();
        campoInicio.limpiar();
        campoFin.limpiar();
        campoRealizado.setSelected(false);
        actualizarBotones();
    }

    private void actualizarBotones() {
        boolean puedeEditar = cargaValida && !edicionBloqueada;
        botonAgregar.setEnabled(puedeEditar && !materias.isEmpty() && idSeleccionado == null);
        botonActualizar.setEnabled(puedeEditar && idSeleccionado != null);
        botonEliminar.setEnabled(puedeEditar && idSeleccionado != null);
        campoFecha.setEnabled(puedeEditar);
        campoInicio.setEnabled(puedeEditar);
        campoFin.setEnabled(puedeEditar);
        campoRealizado.setEnabled(puedeEditar && idSeleccionado != null);
    }

    private void mostrarError(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }
}

