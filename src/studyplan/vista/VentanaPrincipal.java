package studyplan.vista;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class VentanaPrincipal extends JFrame {

    private static final Color COLOR_MENU = new Color(25, 45, 75);
    private static final Color COLOR_SELECCION = new Color(45, 85, 135);
    private static final Color COLOR_FONDO = new Color(244, 247, 251);
    private static final Color COLOR_TEXTO = new Color(35, 50, 70);
    private static final Color COLOR_TEXTO_SECUNDARIO = new Color(85, 100, 120);
    private static final Color COLOR_BLANCO = Color.WHITE;

    private final CardLayout distribucion = new CardLayout();
    private final JPanel contenido = new JPanel(distribucion);
    private JButton botonSeleccionado;
    private PanelTareas panelTareas;
    private PanelExamenes panelExamenes;
    private PanelCalendario panelCalendario;
    private PanelRecordatorios panelRecordatorios;
    private PanelEstadisticas panelEstadisticas;

    public VentanaPrincipal() {
        super("StudyPlan — Organizador Académico");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        setSize(1000, 650);
        setMinimumSize(new Dimension(700, 480));
        setResizable(true);

        contenido.setBackground(COLOR_FONDO);
        add(contenido, BorderLayout.CENTER);
        add(crearMenu(), BorderLayout.WEST);

        setLocationRelativeTo(null);
    }

    private JPanel crearMenu() {
        JPanel menu = new JPanel(new BorderLayout(0, 28));
        menu.setBackground(COLOR_MENU);
        menu.setPreferredSize(new Dimension(220, 0));
        menu.setBorder(BorderFactory.createEmptyBorder(28, 18, 24, 18));

        JLabel marca = new JLabel("StudyPlan");
        marca.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        marca.setForeground(COLOR_BLANCO);
        menu.add(marca, BorderLayout.NORTH);

        JPanel botones = new JPanel(new GridLayout(7, 1, 0, 10));
        botones.setOpaque(false);
        String[] secciones = {
            "Inicio", "Materias", "Tareas", "Exámenes",
            "Calendario", "Recordatorios", "Estadísticas"
        };

        for (String seccion : secciones) {
            contenido.add(crearPanel(seccion), seccion);
            JButton boton = crearBoton(seccion);
            botones.add(boton);
            if (seccion.equals("Inicio")) {
                seleccionarSeccion(seccion, boton);
            }
        }

        menu.add(botones, BorderLayout.CENTER);
        return menu;
    }

    private JButton crearBoton(String seccion) {
        JButton boton = new JButton(seccion);
        boton.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        boton.setForeground(COLOR_BLANCO);
        boton.setBackground(COLOR_MENU);
        boton.setOpaque(true);
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        boton.addActionListener(evento -> seleccionarSeccion(seccion, boton));
        return boton;
    }

    private void seleccionarSeccion(String seccion, JButton boton) {
        if (botonSeleccionado != null) {
            botonSeleccionado.setBackground(COLOR_MENU);
        }
        botonSeleccionado = boton;
        botonSeleccionado.setBackground(COLOR_SELECCION);
        // Se cambia la tarjeta visible dentro de la misma ventana.
        distribucion.show(contenido, seccion);
        if (seccion.equals("Calendario")) {
            panelCalendario.recargar();
        }
        if (seccion.equals("Recordatorios")) {
            panelRecordatorios.recargar();
        }
        if (seccion.equals("Estadísticas")) {
            panelEstadisticas.recargar();
        }
        if (seccion.equals("Tareas")) {
            panelTareas.recargar();
        }
        if (seccion.equals("Exámenes")) {
            panelExamenes.recargar();
        }
    }

    private JPanel crearPanel(String seccion) {
        if (seccion.equals("Estadísticas")) {
            panelEstadisticas = new PanelEstadisticas();
            return panelEstadisticas;
        }
        if (seccion.equals("Recordatorios")) {
            panelRecordatorios = new PanelRecordatorios();
            return panelRecordatorios;
        }
        if (seccion.equals("Calendario")) {
            panelCalendario = new PanelCalendario();
            return panelCalendario;
        }
        if (seccion.equals("Materias")) {
            return new PanelMaterias();
        }
        if (seccion.equals("Tareas")) {
            panelTareas = new PanelTareas();
            return panelTareas;
        }
        if (seccion.equals("Exámenes")) {
            panelExamenes = new PanelExamenes();
            return panelExamenes;
        }
        JPanel panel = new JPanel(new BorderLayout(0, 24));
        panel.setBackground(COLOR_FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(36, 32, 36, 32));

        JLabel titulo = new JLabel(seccion);
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        titulo.setForeground(COLOR_TEXTO);
        panel.add(titulo, BorderLayout.NORTH);

        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(COLOR_BLANCO);
        tarjeta.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel mensaje = new JLabel(crearMensaje(seccion));
        mensaje.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        mensaje.setForeground(COLOR_TEXTO_SECUNDARIO);
        mensaje.setVerticalAlignment(SwingConstants.TOP);
        tarjeta.add(mensaje, BorderLayout.CENTER);
        panel.add(tarjeta, BorderLayout.CENTER);
        return panel;
    }

    private String crearMensaje(String seccion) {
        if (seccion.equals("Inicio")) {
            // HTML permite separar párrafos y ajustar el texto al espacio disponible.
            return "<html><h2>¡Bienvenido a StudyPlan!</h2>"
                    + "<p>Tu organizador académico universitario.</p>"
                    + "<p>StudyPlan está pensado para organizar tus materias, tareas, "
                    + "exámenes y fechas importantes en un solo lugar.</p>"
                    + "<p>Selecciona una sección del menú para explorar la aplicación. "
                    + "Los módulos están pendientes de implementación.</p></html>";
        }
        return "<html>Módulo pendiente de implementación</html>";
    }
}
