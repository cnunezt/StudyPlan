package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Font;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import studyplan.servicio.RespaldoServicio;

public class PanelConfiguracion extends JPanel {

    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_ACENTO = new Color(45, 85, 135);
    private static final String EXITO = "Respaldo creado correctamente";

    private final RespaldoServicio respaldoServicio;
    private final JButton botonCrear = new JButton("Crear respaldo");

    public PanelConfiguracion() {
        this(new RespaldoServicio());
    }

    public PanelConfiguracion(RespaldoServicio respaldoServicio) {
        if (respaldoServicio == null) {
            throw new IllegalArgumentException("El servicio de respaldos es obligatorio.");
        }
        this.respaldoServicio = respaldoServicio;
        crearContenido();
    }

    private void crearContenido() {
        setLayout(new BorderLayout(0, 16));
        setBackground(COLOR_FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel titulo = new JLabel("Configuración y respaldos");
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        add(titulo, BorderLayout.NORTH);

        JTextArea explicacion = new JTextArea("El respaldo guarda tus materias, tareas y exámenes.");
        explicacion.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        explicacion.setForeground(COLOR_TEXTO);
        explicacion.setOpaque(false);
        explicacion.setEditable(false);
        explicacion.setLineWrap(true);
        explicacion.setWrapStyleWord(true);

        botonCrear.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        botonCrear.setBackground(COLOR_ACENTO);
        botonCrear.setForeground(Color.WHITE);
        botonCrear.addActionListener(evento -> elegirDestino());

        JPanel acciones = new JPanel(new BorderLayout());
        acciones.setOpaque(false);
        acciones.add(botonCrear, BorderLayout.WEST);

        JPanel tarjeta = new JPanel(new BorderLayout(0, 12));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        tarjeta.add(explicacion, BorderLayout.CENTER);
        tarjeta.add(acciones, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setOpaque(false);
        contenido.add(tarjeta, BorderLayout.NORTH);
        add(contenido, BorderLayout.CENTER);
    }

    private void elegirDestino() {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Elige la carpeta del respaldo");
        selector.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        selector.setAcceptAllFileFilterUsed(false);
        if (selector.showDialog(this, "Seleccionar carpeta") != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File carpeta = selector.getSelectedFile();
        if (carpeta == null || !carpeta.isDirectory()) {
            mostrarError("Selecciona una carpeta existente para guardar el respaldo.");
            return;
        }
        crearRespaldo(carpeta.toPath());
    }

    private void crearRespaldo(Path destino) {
        JDialog progreso = crearDialogoProgreso();
        SwingWorker<Path, Void> trabajo = new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws Exception {
                return respaldoServicio.crearRespaldo(destino);
            }

            @Override
            protected void done() {
                progreso.dispose();
                botonCrear.setEnabled(true);
                try {
                    mostrarExito(get());
                } catch (ExecutionException excepcion) {
                    Throwable causa = excepcion.getCause();
                    String detalle = causa.getMessage();
                    mostrarError(detalle == null || detalle.trim().isEmpty()
                            ? "Ocurrió un error al crear el respaldo." : detalle);
                } catch (InterruptedException excepcion) {
                    Thread.currentThread().interrupt();
                    mostrarError("No se pudo obtener el resultado del respaldo.");
                }
            }
        };
        trabajo.execute();
        botonCrear.setEnabled(false);
        progreso.setVisible(true);
    }

    private JDialog crearDialogoProgreso() {
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), "Creando respaldo",
                Dialog.ModalityType.DOCUMENT_MODAL);
        dialogo.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialogo.setResizable(false);

        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel mensaje = new JLabel("Copiando materias, tareas y exámenes…");
        JProgressBar barra = new JProgressBar();
        barra.setIndeterminate(true);
        contenido.add(mensaje, BorderLayout.NORTH);
        contenido.add(barra, BorderLayout.CENTER);
        dialogo.setContentPane(contenido);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        return dialogo;
    }

    private void mostrarExito(Path carpeta) {
        JTextArea ruta = new JTextArea(carpeta.toAbsolutePath().toString(), 3, 44);
        ruta.setEditable(false);
        ruta.setLineWrap(true);
        ruta.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new Object[] {EXITO, new JScrollPane(ruta)},
                "Respaldo", JOptionPane.INFORMATION_MESSAGE);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error al crear el respaldo", JOptionPane.ERROR_MESSAGE);
    }
}
