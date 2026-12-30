package ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ItemEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;

public class MainWindow extends JFrame {
    public MainWindow() {
        super("Crypt \u2014 Encryption & Decryption");
        installTheme();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setContentPane(buildContent());
        setMinimumSize(new Dimension(640, 600));
        setSize(740, 680);
        setLocationRelativeTo(null);
    }

    // Kept separate from the JFrame so the whole layout can be previewed off-screen.
    static JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(createHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setBackground(Theme.BG);
        body.setBorder(BorderFactory.createEmptyBorder(14, 24, 18, 24));

        CardLayout operationCards = new CardLayout();
        JPanel operations = new JPanel(operationCards);
        operations.setOpaque(false);
        operations.add(new OperationPanel(true), "encryption");
        operations.add(new OperationPanel(false), "decryption");

        Theme.Toggle encryptionTab = new Theme.Toggle("Encryption", 14, 20, 8);
        Theme.Toggle decryptionTab = new Theme.Toggle("Decryption", 14, 20, 8);
        encryptionTab.setSelected(true);
        ButtonGroup tabs = new ButtonGroup();
        tabs.add(encryptionTab);
        tabs.add(decryptionTab);
        encryptionTab.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                operationCards.show(operations, "encryption");
            }
        });
        decryptionTab.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                operationCards.show(operations, "decryption");
            }
        });

        Theme.RoundedPanel tabTrack = Theme.tinted(
                new FlowLayout(FlowLayout.LEFT, 4, 3), Theme.TRACK, 16);
        tabTrack.add(encryptionTab);
        tabTrack.add(decryptionTab);

        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabRow.setOpaque(false);
        tabRow.add(tabTrack);

        body.add(tabRow, BorderLayout.NORTH);
        body.add(operations, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        return root;
    }

    static void installTheme() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The cross-platform default remains available.
            }
        }
        // Keep dialogs and file choosers close to the rest of the interface.
        UIManager.put("OptionPane.messageFont", Theme.font(13));
        UIManager.put("OptionPane.buttonFont", Theme.font(13));
        UIManager.put("FileChooser.font", Theme.font(13));
        UIManager.put("ToolTip.font", Theme.font(12));
        Object[] keys = UIManager.getDefaults().keySet().toArray();
        for (Object key : keys) {
            if (key.toString().endsWith(".font")) {
                Font font = UIManager.getFont(key);
                if (font != null) {
                    UIManager.put(key,
                            new Font(Theme.FONT_FAMILY, font.getStyle(), font.getSize()));
                }
            }
        }
    }

    private static JPanel createHeader() {
        Theme.GradientPanel header = new Theme.GradientPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Theme.label("Crypt", 26, true, Color.WHITE);
        JLabel subtitle = Theme.label("AES-256-GCM encryption for text and files",
                12, false, new Color(255, 255, 255, 210));
        title.setAlignmentX(LEFT_ALIGNMENT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        Theme.RoundedPanel badge = new Theme.RoundedPanel(
                new FlowLayout(FlowLayout.CENTER, 0, 0),
                new Color(255, 255, 255, 38),
                new Color(255, 255, 255, 80), 20);
        badge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        JLabel badgeText = Theme.label("AES-256 \u00B7 PBKDF2", 11, true, Color.WHITE);
        badge.add(badgeText);
        JPanel badgeHolder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeHolder.setOpaque(false);
        badgeHolder.add(badge);
        header.add(badgeHolder, BorderLayout.EAST);
        return header;
    }
}
