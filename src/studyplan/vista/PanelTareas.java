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
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import studyplan.modelo.Materia;
import studyplan.modelo.Tarea;
import studyplan.modelo.Prioridad;
import studyplan.modelo.EstadoTarea;
import studyplan.servicio.TareaServicio;
import studyplan.servicio.MateriaServicio;

/** Gestiona las tareas y vincula la materia seleccionada mediante su ID aunque la tabla muestre el nombre. */
public class PanelTareas extends JPanel {

    /** Identifica la acción que motivó la recarga para mostrar el mensaje adecuado si falla. */
    private enum Operacion {
        CARGA, GUARDADO, ELIMINACION, RESTAURACION
    }

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);

    private final TareaServicio servicio;
    private final MateriaServicio materiaServicio;
    private final JComboBox<String> campoMateria = new JComboBox<>();
    private final SelectorFecha campoFecha = new SelectorFecha();
    private final JComboBox<Prioridad> campoPrioridad = new JComboBox<>(Prioridad.values());
    private final JComboBox<EstadoTarea> campoEstado = new JComboBox<>(EstadoTarea.values());
    private final JTextField campoTitulo = new JTextField();
    private final JTextArea campoDescripcion = new JTextArea(3, 20);
    private final JButton botonAgregar = new JButton("Agregar");
    private final JButton botonActualizar = new JButton("Actualizar");
    private final JButton botonEliminar = new JButton("Eliminar");
    private final JButton botonLimpiar = new JButton("Limpiar");
    private final JButton botonRecargar = new JButton("Recargar");
    private final JLabel estado = new JLabel("Tareas pendientes de carga.");
    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new String[] {"Materia", "Título", "Fecha de entrega", "Prioridad", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final TablaAdaptable tabla = new TablaAdaptable(modeloTabla);
    private List<Materia> materias = new ArrayList<>();
    private List<Tarea> tareas = new ArrayList<>();
    private String idSeleccionado;
    private boolean cargaValida;
    private boolean edicionBloqueada;

    public PanelTareas() {
        this(new TareaServicio(), new MateriaServicio());
    }

    /**
     * Construye el panel con sus dependencias de datos.
     *
     * @param servicio servicio que guarda y carga las tareas
     * @param materiaServicio origen de las materias del formulario
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelTareas(TareaServicio servicio, MateriaServicio materiaServicio) {
        if (servicio == null || materiaServicio == null) {
            throw new IllegalArgumentException("Los servicios de tareas y materias son obligatorios.");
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
        JLabel titulo = new JLabel("Tareas");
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
        tabla.ajustarColumnas(145, 190, 150, 110, 125);
        tabla.mostrarFilas(7);
        JScrollPane desplazamientoTabla = new JScrollPane(tabla);
        // Cada fila del modelo corresponde a la misma posición en tareas.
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
        campoPrioridad.setFont(FUENTE);
        campoEstado.setFont(FUENTE);
        campoDescripcion.setFont(FUENTE);
        campoDescripcion.setLineWrap(true);
        campoDescripcion.setWrapStyleWord(true);
        String[] etiquetas = {"Materia *", "Título *", "Descripción",
            "Fecha (yyyy-MM-dd) *", "Prioridad *", "Estado"};
        java.awt.Component[] campos = {campoMateria, campoTitulo, new JScrollPane(campoDescripcion),
            campoFecha, campoPrioridad, campoEstado};
        for (int fila = 0; fila < etiquetas.length; fila++) {
            GridBagConstraints posicion = new GridBagConstraints();
            posicion.gridx = 0;
            posicion.gridy = fila;
            posicion.anchor = GridBagConstraints.NORTHWEST;
            posicion.insets = new Insets(0, 0, 8, 12);
            JLabel etiqueta = new JLabel(etiquetas[fila]);
            etiqueta.setFont(FUENTE);
            etiqueta.setForeground(COLOR_TEXTO);
            etiqueta.setLabelFor(fila == 2 ? campoDescripcion : campos[fila]);
            formulario.add(etiqueta, posicion);
            posicion.gridx = 1;
            posicion.weightx = 1;
            posicion.weighty = fila == 2 ? 1 : 0;
            posicion.fill = fila == 2 ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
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
                seleccionarTarea();
            }
        });
    }

    private void seleccionarTarea() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || !cargaValida) {
            idSeleccionado = null;
            campoEstado.setSelectedItem(EstadoTarea.PENDIENTE);
        } else {
            Tarea tarea = tareas.get(tabla.convertRowIndexToModel(fila));
            idSeleccionado = tarea.getId();
            campoMateria.setSelectedIndex(indiceMateria(tarea.getMateriaId()));
            campoTitulo.setText(tarea.getTitulo());
            campoDescripcion.setText(tarea.getDescripcion());
            campoFecha.setFecha(tarea.getFechaEntrega());
            campoPrioridad.setSelectedItem(tarea.getPrioridad());
            campoEstado.setSelectedItem(tarea.getEstado());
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
            mostrarError("Fecha de entrega obligatoria", "Selecciona la fecha de entrega con el botón Calendario.");
            return;
        }
        int indice = campoMateria.getSelectedIndex();
        String materiaId = indice < 0 ? null : materias.get(indice).getId();
        try {
            if (actualizar) {
                servicio.actualizar(idSeleccionado, materiaId, campoTitulo.getText(),
                        campoDescripcion.getText(), fecha, (Prioridad) campoPrioridad.getSelectedItem(),
                        (EstadoTarea) campoEstado.getSelectedItem());
            } else {
                servicio.agregar(materiaId, campoTitulo.getText(), campoDescripcion.getText(),
                        fecha, (Prioridad) campoPrioridad.getSelectedItem());
            }
        } catch (IllegalArgumentException excepcion) {
            mostrarError("Revisa los datos", excepcion.getMessage());
            return;
        } catch (IOException excepcion) {
            cargaValida = false;
            tabla.setEnabled(false);
            actualizarBotones();
            estado.setText("Guardado fallido. Formulario conservado; usa Recargar.");
            mostrarError("Error al guardar", "No se pudo guardar la tarea. El formulario se conserva.\n"
                    + "Usa Recargar para comprobar la lista antes de volver a guardar.\n"
                    + excepcion.getMessage());
            return;
        }
        // El guardado terminó: borrar los datos evita registrar la misma tarea dos veces.
        limpiar();
        recargar(Operacion.GUARDADO);
    }

    private void eliminar() {
        int fila = tabla.getSelectedRow();
        if (edicionBloqueada || !cargaValida || fila < 0 || idSeleccionado == null) {
            return;
        }
        Tarea tarea = tareas.get(tabla.convertRowIndexToModel(fila));
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Deseas eliminar la tarea «" + tarea.getTitulo() + "»? Esta acción no se puede deshacer.",
                "Eliminar tarea", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            servicio.eliminar(tarea.getId());
        } catch (IllegalArgumentException excepcion) {
            mostrarError("No se pudo eliminar la tarea", excepcion.getMessage());
            return;
        } catch (IOException excepcion) {
            mostrarError("Error al eliminar", "No se pudo eliminar la tarea. El formulario se conserva.\n"
                    + excepcion.getMessage());
            return;
        }
        limpiar();
        recargar(Operacion.ELIMINACION);
    }

    /** Vuelve a leer las materias y tareas y actualiza el formulario y la tabla. Se llama desde el hilo de eventos. */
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
        campoDescripcion.setEditable(false);
        campoMateria.setEnabled(false);
        campoPrioridad.setEnabled(false);
        limpiar();
    }

    private boolean recargar(Operacion operacion) {
        try {
            // Cargar ambas listas antes de modificar el contenido visible.
            List<Materia> materiasCargadas = materiaServicio.listar();
            List<Tarea> tareasCargadas = servicio.listar();
            tabla.clearSelection();
            materias = materiasCargadas;
            tareas = tareasCargadas;
            campoMateria.removeAllItems();
            for (Materia materia : materias) {
                campoMateria.addItem(etiquetaMateria(materia));
            }
            modeloTabla.setRowCount(0);
            for (Tarea tarea : tareas) {
                modeloTabla.addRow(new Object[] {nombreMateria(tarea.getMateriaId()), tarea.getTitulo(),
                    tarea.getFechaEntrega(), tarea.getPrioridad(), tarea.getEstado()});
            }
            cargaValida = true;
            tabla.setEnabled(true);
            limpiar();
            if (operacion == Operacion.ELIMINACION) {
                estado.setText("Tarea eliminada. Lista actualizada.");
            } else {
                estado.setText(materias.isEmpty() ? "Registra una materia para agregar tareas"
                        : operacion == Operacion.GUARDADO ? "Tarea guardada. Lista actualizada."
                        : "Lista actualizada: " + tareas.size() + " tareas.");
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
                estado.setText("Tarea eliminada. Recarga pendiente; usa Recargar.");
                mostrarError("Tarea eliminada", "La tarea se eliminó, pero no se pudo actualizar la vista.\n"
                        + "Usa Recargar para actualizar la lista.\n" + excepcion.getMessage());
            } else if (operacion == Operacion.GUARDADO) {
                estado.setText("Tarea guardada. Recarga pendiente; usa Recargar.");
                mostrarError("Guardado realizado; error al recargar",
                        "La tarea ya se guardó, pero no se pudo actualizar la lista.\n"
                        + "No vuelvas a agregarla. Usa Recargar.\n" + excepcion.getMessage());
            } else {
                estado.setText("Carga fallida. Lista sin verificar; usa Recargar.");
                mostrarError("Error al cargar", "No se pudieron cargar las materias o tareas.\n"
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
        campoDescripcion.setText("");
        campoFecha.limpiar();
        campoPrioridad.setSelectedItem(Prioridad.MEDIA);
        campoEstado.setSelectedItem(EstadoTarea.PENDIENTE);
        actualizarBotones();
    }

    private void actualizarBotones() {
        boolean puedeEditar = cargaValida && !edicionBloqueada;
        botonAgregar.setEnabled(puedeEditar && !materias.isEmpty() && idSeleccionado == null);
        botonActualizar.setEnabled(puedeEditar && idSeleccionado != null);
        botonEliminar.setEnabled(puedeEditar && idSeleccionado != null);
        campoFecha.setEnabled(puedeEditar);
        campoEstado.setEnabled(puedeEditar && idSeleccionado != null);
    }

    private void mostrarError(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }
}

