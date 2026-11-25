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
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import studyplan.modelo.Materia;
import studyplan.servicio.MateriaServicio;

/** Permite administrar las materias con un formulario y una tabla vinculada al catálogo. */
public class PanelMaterias extends JPanel {

    /** Identifica la acción que motivó la recarga para mostrar el mensaje adecuado si falla. */
    private enum Operacion {
        CARGA, GUARDADO, ELIMINACION, RESTAURACION
    }

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Font FUENTE = Estilos.fuente(Font.PLAIN, 16);

    private final MateriaServicio servicio;
    private final JTextField campoNombre = new JTextField();
    private final JTextField campoProfesor = new JTextField();
    private final JTextArea campoDescripcion = new JTextArea(3, 20);
    private final JButton botonAgregar = new JButton("Agregar");
    private final JButton botonActualizar = new JButton("Actualizar");
    private final JButton botonEliminar = new JButton("Eliminar");
    private final JButton botonLimpiar = new JButton("Limpiar");
    private final JButton botonRecargar = new JButton("Recargar");
    private final JLabel estado = new JLabel("Materias pendientes de carga.");
    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new String[] {"Nombre", "Profesor", "Descripción"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private final TablaAdaptable tabla = new TablaAdaptable(modeloTabla);
    private List<Materia> materias = new ArrayList<>();
    private String idSeleccionado;
    private boolean cargaValida;
    private boolean edicionBloqueada;

    public PanelMaterias() {
        this(new MateriaServicio());
    }

    /**
     * Construye el formulario y carga el catálogo de inmediato.
     *
     * @param servicio servicio que carga y guarda las materias
     * @throws IllegalArgumentException si falta alguna dependencia
     */
    public PanelMaterias(MateriaServicio servicio) {
        if (servicio == null) {
            throw new IllegalArgumentException("El servicio de materias no puede ser null.");
        }
        this.servicio = servicio;
        crearContenido();
        conectarEventos();
        recargar(Operacion.CARGA);
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel titulo = new JLabel("Materias");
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
        tabla.ajustarColumnas(175, 175, 245);
        tabla.mostrarFilas(7);
        JScrollPane desplazamientoTabla = new JScrollPane(tabla);
        // Cada fila del modelo corresponde a la misma posición en materias.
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
        campoNombre.setFont(FUENTE);
        campoProfesor.setFont(FUENTE);
        campoDescripcion.setFont(FUENTE);
        campoDescripcion.setLineWrap(true);
        campoDescripcion.setWrapStyleWord(true);
        String[] etiquetas = {"Nombre *", "Profesor", "Descripción"};
        java.awt.Component[] campos = {campoNombre, campoProfesor, new JScrollPane(campoDescripcion)};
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
        botonRecargar.addActionListener(evento -> recargar(Operacion.CARGA));
        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                seleccionarMateria();
            }
        });
    }

    private void seleccionarMateria() {
        int fila = tabla.getSelectedRow();
        if (fila < 0 || !cargaValida) {
            idSeleccionado = null;
        } else {
            Materia materia = materias.get(tabla.convertRowIndexToModel(fila));
            idSeleccionado = materia.getId();
            campoNombre.setText(materia.getNombre());
            campoProfesor.setText(materia.getProfesor());
            campoDescripcion.setText(materia.getDescripcion());
        }
        actualizarBotones();
    }

    private void guardar(boolean actualizar) {
        if (edicionBloqueada || !cargaValida || (actualizar && idSeleccionado == null)) {
            return;
        }
        try {
            if (actualizar) {
                servicio.actualizar(idSeleccionado, campoNombre.getText(),
                        campoProfesor.getText(), campoDescripcion.getText());
            } else {
                servicio.agregar(campoNombre.getText(), campoProfesor.getText(), campoDescripcion.getText());
            }
        } catch (IllegalArgumentException excepcion) {
            mostrarError("Revisa los datos", excepcion.getMessage());
            return;
        } catch (IOException excepcion) {
            // Conservar el formulario para corregir el problema o reintentar.
            cargaValida = false;
            tabla.setEnabled(false);
            actualizarBotones();
            estado.setText("Guardado fallido. Formulario conservado; usa Recargar.");
            mostrarError("Error al guardar", "No se pudo guardar la materia. El formulario se conserva.\n"
                    + "Usa Recargar para comprobar la lista antes de volver a guardar.\n"
                    + excepcion.getMessage());
            return;
        }
        recargar(Operacion.GUARDADO);
    }

    private void eliminar() {
        int fila = tabla.getSelectedRow();
        if (edicionBloqueada || !cargaValida || fila < 0 || idSeleccionado == null) {
            return;
        }
        Materia materia = materias.get(tabla.convertRowIndexToModel(fila));
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Deseas eliminar la materia «" + materia.getNombre() + "»? Esta acción no se puede deshacer.",
                "Eliminar materia", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            servicio.eliminar(materia.getId());
        } catch (IllegalArgumentException excepcion) {
            mostrarError("No se pudo eliminar la materia", excepcion.getMessage());
            return;
        } catch (IOException excepcion) {
            mostrarError("Error al eliminar", "No se pudo eliminar la materia. El formulario se conserva.\n"
                    + excepcion.getMessage());
            return;
        }
        recargar(Operacion.ELIMINACION);
    }

    boolean recargarTrasRestaurar() {
        limpiar();
        return recargar(Operacion.RESTAURACION);
    }

    void bloquearEdicion() {
        edicionBloqueada = true;
        campoNombre.setEditable(false);
        campoProfesor.setEditable(false);
        campoDescripcion.setEditable(false);
        limpiar();
    }

    private boolean recargar(Operacion operacion) {
        try {
            List<Materia> cargadas = servicio.listar();
            tabla.clearSelection();
            materias = cargadas;
            modeloTabla.setRowCount(0);
            for (Materia materia : materias) {
                modeloTabla.addRow(new Object[] {
                    materia.getNombre(), materia.getProfesor(), materia.getDescripcion()
                });
            }
            cargaValida = true;
            tabla.setEnabled(true);
            limpiar();
            if (operacion == Operacion.ELIMINACION) {
                estado.setText("Materia eliminada. Lista actualizada.");
            } else {
                estado.setText(operacion == Operacion.GUARDADO ? "Materia guardada. Lista actualizada."
                        : "Lista actualizada: " + materias.size() + " materias.");
            }
            return true;
        } catch (IOException excepcion) {
            cargaValida = false;
            tabla.setEnabled(false);
            tabla.clearSelection();
            idSeleccionado = null;
            actualizarBotones();
            if (operacion == Operacion.RESTAURACION) {
                modeloTabla.setRowCount(0);
                estado.setText("No se pudo actualizar la lista. Reinicia StudyPlan.");
            } else if (operacion == Operacion.ELIMINACION) {
                limpiar();
                estado.setText("Materia eliminada. Recarga pendiente; usa Recargar.");
                mostrarError("Materia eliminada", "La materia se eliminó, pero no se pudo actualizar la vista.\n"
                        + "Usa Recargar para actualizar la lista.\n" + excepcion.getMessage());
            } else if (operacion == Operacion.GUARDADO) {
                limpiar();
                estado.setText("Materia guardada. Recarga pendiente; usa Recargar.");
                mostrarError("Guardado realizado; error al recargar",
                        "La materia se guardó, pero no se pudo actualizar la lista.\n"
                        + "No vuelvas a agregarla. Usa Recargar.\n" + excepcion.getMessage());
            } else {
                estado.setText("Carga fallida. Lista sin verificar; usa Recargar.");
                mostrarError("Error al cargar", "No se pudo cargar la lista de materias.\n"
                        + "Agregar, Actualizar y Eliminar estarán bloqueados hasta recargar correctamente.\n"
                        + excepcion.getMessage());
            }
            return false;
        }
    }

    private void limpiar() {
        tabla.clearSelection();
        idSeleccionado = null;
        campoNombre.setText("");
        campoProfesor.setText("");
        campoDescripcion.setText("");
        actualizarBotones();
    }

    private void actualizarBotones() {
        boolean puedeEditar = cargaValida && !edicionBloqueada;
        botonAgregar.setEnabled(puedeEditar && idSeleccionado == null);
        botonActualizar.setEnabled(puedeEditar && idSeleccionado != null);
        botonEliminar.setEnabled(puedeEditar && idSeleccionado != null);
    }

    private void mostrarError(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }
}
