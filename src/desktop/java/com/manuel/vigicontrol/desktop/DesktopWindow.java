package com.manuel.vigicontrol.desktop;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * Ventana pequeña que indica que el servidor está en marcha.
 * Cerrarla detiene la aplicación y la base de datos de forma ordenada.
 */
final class DesktopWindow {

    private static final Color BRAND = new Color(0x2563eb);
    private static final Color MUTED = new Color(0x64748b);

    private final JFrame frame = new JFrame("VigiControl Pro");
    private final JLabel title = new JLabel("VigiControl Pro");
    private final JLabel status = new JLabel("Iniciando…");
    private final JProgressBar progress = new JProgressBar();
    private final JPanel details = new JPanel();
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final Runnable onStop;
    private volatile boolean running;

    private DesktopWindow(Runnable onStop) {
        this.onStop = onStop;
    }

    static DesktopWindow open(Runnable onStop) {
        DesktopWindow w = new DesktopWindow(onStop);
        try {
            SwingUtilities.invokeAndWait(w::build);
        } catch (Exception e) {
            return null;
        }
        return w;
    }

    private void build() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // aspecto por defecto
        }

        Image icon = loadIcon();
        if (icon != null) frame.setIconImage(icon);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));
        root.setBackground(Color.WHITE);

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        status.setForeground(MUTED);
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        progress.setIndeterminate(true);
        progress.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(status);
        header.add(Box.createVerticalStrut(12));
        header.add(progress);

        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));

        buttons.setOpaque(false);

        root.add(header, BorderLayout.NORTH);
        root.add(details, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmStop();
            }
        });
        frame.setSize(480, 250);
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    void showStep(String message) {
        SwingUtilities.invokeLater(() -> status.setText(message));
    }

    void showReady(String url, String adminPassword, Path home) {
        running = true;
        SwingUtilities.invokeLater(() -> {
            progress.setVisible(false);
            status.setText("En marcha. Puedes minimizar esta ventana; ciérrala para detener el programa.");
            details.removeAll();

            JTextField urlField = readOnly(url);
            details.add(row("Dirección:", urlField));

            if (adminPassword != null) {
                details.add(Box.createVerticalStrut(8));
                JLabel first = new JLabel("Primer acceso: usuario admin, contraseña:");
                first.setAlignmentX(Component.LEFT_ALIGNMENT);
                details.add(first);
                JTextField pass = readOnly(adminPassword);
                pass.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
                JButton copy = new JButton("Copiar");
                copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                        .setContents(new StringSelection(adminPassword), null));
                JPanel passRow = new JPanel(new BorderLayout(6, 0));
                passRow.setOpaque(false);
                passRow.setAlignmentX(Component.LEFT_ALIGNMENT);
                passRow.add(pass, BorderLayout.CENTER);
                passRow.add(copy, BorderLayout.EAST);
                details.add(passRow);
                JLabel hint = new JLabel("También está en PRIMER-ACCESO.txt (carpeta de datos). Cámbiala al entrar.");
                hint.setForeground(MUTED);
                hint.setAlignmentX(Component.LEFT_ALIGNMENT);
                details.add(hint);
                frame.setSize(520, 330);
            }

            buttons.removeAll();
            JButton folder = new JButton("Carpeta de datos");
            folder.addActionListener(e -> openFolder(home));
            JButton open = new JButton("Abrir VigiControl");
            open.addActionListener(e -> DesktopLauncher.openBrowser(url));
            JButton stop = new JButton("Detener y salir");
            stop.addActionListener(e -> confirmStop());
            buttons.add(folder);
            buttons.add(stop);
            buttons.add(open);
            frame.getRootPane().setDefaultButton(open);
            frame.revalidate();
            frame.repaint();
        });
    }

    void showAlreadyRunning(String url) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(frame,
                    "VigiControl Pro ya está en marcha.\nSe ha abierto en el navegador: " + url,
                    "VigiControl Pro", JOptionPane.INFORMATION_MESSAGE);
            frame.dispose();
            System.exit(0);
        });
    }

    void showError(Throwable e) {
        SwingUtilities.invokeLater(() -> {
            progress.setVisible(false);
            status.setText("No se ha podido iniciar.");
            status.setForeground(new Color(0xb91c1c));
            details.removeAll();
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) root = root.getCause();
            JLabel msg = new JLabel("<html><body style='width:400px'>" + escape(String.valueOf(root.getMessage()))
                    + "<br><br>Revisa el archivo logs\\vigicontrol.log de la carpeta de datos.</body></html>");
            msg.setAlignmentX(Component.LEFT_ALIGNMENT);
            details.add(msg);
            buttons.removeAll();
            JButton folder = new JButton("Carpeta de datos");
            folder.addActionListener(ev -> openFolder(DesktopSettings.defaultHome()));
            JButton close = new JButton("Cerrar");
            close.addActionListener(ev -> System.exit(1));
            buttons.add(folder);
            buttons.add(close);
            frame.setSize(520, 300);
            frame.revalidate();
            frame.repaint();
        });
    }

    private void confirmStop() {
        if (running) {
            int answer = JOptionPane.showConfirmDialog(frame,
                    "Se detendrá VigiControl Pro y nadie podrá usarlo hasta que lo vuelvas a abrir.\n¿Continuar?",
                    "Detener VigiControl Pro", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) return;
        }
        running = false;
        progress.setVisible(true);
        status.setText("Deteniendo…");
        buttons.removeAll();
        frame.revalidate();
        onStop.run();
    }

    private static JPanel row(String label, Component field) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(new JLabel(label), BorderLayout.WEST);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static JTextField readOnly(String text) {
        JTextField f = new JTextField(text);
        f.setEditable(false);
        f.setForeground(BRAND);
        f.setBackground(Color.WHITE);
        return f;
    }

    private static void openFolder(Path dir) {
        try {
            Desktop.getDesktop().open(dir.toFile());
        } catch (Exception ignored) {
            // sin explorador de archivos disponible
        }
    }

    private static Image loadIcon() {
        try (InputStream in = DesktopWindow.class.getResourceAsStream("/desktop/icon.png")) {
            return in != null ? ImageIO.read(in) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
