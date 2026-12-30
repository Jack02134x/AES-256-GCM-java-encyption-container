package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;

// Shared colours, fonts and small custom-painted controls used by the GUI.
final class Theme {
    static final Color BG = new Color(0xF3F4F9);
    static final Color SURFACE = Color.WHITE;
    static final Color BORDER = new Color(0xDDE1EC);
    static final Color TRACK = new Color(0xE7E9F2);
    static final Color TEXT = new Color(0x1F2430);
    static final Color MUTED = new Color(0x687085);
    static final Color ACCENT = new Color(0x4F46E5);
    static final Color ACCENT_HOVER = new Color(0x4338CA);
    static final Color ACCENT_SOFT = new Color(0xEEF2FF);
    static final Color DANGER = new Color(0xB91C1C);
    static final Color SUCCESS = new Color(0x15803D);
    static final Color HEADER_START = new Color(0x4338CA);
    static final Color HEADER_END = new Color(0x7C3AED);

    static final String FONT_FAMILY = chooseFont(
            "Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue",
            "Noto Sans", "DejaVu Sans", "Liberation Sans", "SansSerif");
    static final String MONO_FAMILY = chooseFont(
            "JetBrains Mono", "SF Mono", "Menlo", "Consolas",
            "DejaVu Sans Mono", "Liberation Mono", "Monospaced");

    private Theme() {
    }

    static Font font(int size) {
        return new Font(FONT_FAMILY, Font.PLAIN, size);
    }

    static Font bold(int size) {
        return new Font(FONT_FAMILY, Font.BOLD, size);
    }

    static Font mono(int size) {
        return new Font(MONO_FAMILY, Font.PLAIN, size);
    }

    private static String chooseFont(String... candidates) {
        String[] available;
        try {
            available = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames();
        } catch (Throwable ignored) {
            return candidates[candidates.length - 1];
        }
        for (String candidate : candidates) {
            for (String name : available) {
                if (name.equalsIgnoreCase(candidate)) {
                    return name;
                }
            }
        }
        return candidates[candidates.length - 1];
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(bold ? bold(size) : font(size));
        label.setForeground(color);
        return label;
    }

    static RoundedPanel card(LayoutManager layout) {
        RoundedPanel panel = new RoundedPanel(layout, SURFACE, BORDER, 16);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        return panel;
    }

    // A softly tinted rounded surface, used for segmented controls and notes.
    static RoundedPanel tinted(LayoutManager layout, Color fill, int arc) {
        RoundedPanel panel = new RoundedPanel(layout, fill, null, arc);
        return panel;
    }

    static final class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color stroke;
        private final int arc;

        RoundedPanel(LayoutManager layout, Color fill, Color stroke, int arc) {
            super(layout);
            this.fill = fill;
            this.stroke = stroke;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (stroke != null) {
                g2.setColor(stroke);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static final class GradientPanel extends JPanel {
        GradientPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, HEADER_START,
                    getWidth(), getHeight(), HEADER_END));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static final class Button extends JButton {
        private final boolean primary;

        Button(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setUI(new BasicButtonUI());
            setFont(primary ? bold(14) : bold(12));
            setForeground(primary ? Color.WHITE : TEXT);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(
                    primary ? 12 : 8, primary ? 18 : 14,
                    primary ? 12 : 8, primary ? 18 : 14));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    repaint();
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
            getModel().addChangeListener(e -> updateLook());
        }

        private void updateLook() {
            if (primary) {
                setForeground(isEnabled() ? Color.WHITE : new Color(0xF2F3F7));
            } else {
                setForeground(isEnabled() ? TEXT : MUTED);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = 12;
            Color fill;
            if (primary) {
                if (!isEnabled()) {
                    fill = new Color(0xC9CDD9);
                } else {
                    fill = getModel().isRollover() || getModel().isPressed()
                            ? ACCENT_HOVER : ACCENT;
                }
            } else {
                if (!isEnabled()) {
                    fill = new Color(0xF1F2F7);
                } else {
                    fill = getModel().isRollover() || getModel().isPressed()
                            ? new Color(0xF1F3FA) : SURFACE;
                }
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (!primary) {
                g2.setColor(isFocusOwner() ? ACCENT : BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            } else if (isFocusOwner()) {
                g2.setColor(new Color(255, 255, 255, 180));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3,
                        arc - 1, arc - 1);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.height = Math.max(d.height, primary ? 44 : 32);
            return d;
        }
    }

    static final class Toggle extends JToggleButton {
        Toggle(String text, int fontSize, int padX, int padY) {
            super(text);
            setUI(new BasicToggleButtonUI());
            setFont(bold(fontSize));
            setForeground(MUTED);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(padY, padX, padY, padX));
            getModel().addChangeListener(e -> updateLook());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    updateLook();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    updateLook();
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
            updateLook();
        }

        private void updateLook() {
            setForeground(isSelected() ? ACCENT
                    : (getModel().isRollover() ? TEXT : MUTED));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = 10;
            if (isSelected()) {
                g2.setColor(SURFACE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 140));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }
            if (isFocusOwner()) {
                g2.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(),
                        ACCENT.getBlue(), 90));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3,
                        arc - 1, arc - 1);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class Field extends JTextField {
        Field(int columns) {
            super(columns);
            style();
        }

        private void style() {
            setOpaque(false);
            setFont(font(14));
            setForeground(TEXT);
            setCaretColor(TEXT);
            setSelectionColor(ACCENT_SOFT);
            setSelectedTextColor(TEXT);
            setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintRoundedField(g, this, isFocusOwner());
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.height = Math.max(40, d.height);
            return d;
        }
    }

    static final class PasswordField extends JPasswordField {
        PasswordField(int columns) {
            super(columns);
            setOpaque(false);
            setFont(font(14));
            setForeground(TEXT);
            setCaretColor(TEXT);
            setSelectionColor(ACCENT_SOFT);
            setSelectedTextColor(TEXT);
            setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintRoundedField(g, this, isFocusOwner());
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.height = Math.max(40, d.height);
            return d;
        }
    }

    private static void paintRoundedField(Graphics g, Component component, boolean focused) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(focused ? SURFACE : new Color(0xFCFCFE));
        g2.fillRoundRect(0, 0, component.getWidth(), component.getHeight(), 12, 12);
        g2.setColor(focused ? ACCENT : BORDER);
        g2.setStroke(new BasicStroke(focused ? 1.6f : 1f));
        g2.drawRoundRect(0, 0, component.getWidth() - 1,
                component.getHeight() - 1, 12, 12);
        g2.dispose();
    }

    // A scrollable text area with a rounded border and no opaque corners.
    static final class TextBox extends JPanel {
        private final JTextArea area;

        TextBox(JTextArea area) {
            super(new BorderLayout());
            this.area = area;
            setOpaque(false);
            area.setOpaque(false);
            area.setFont(font(14));
            area.setForeground(TEXT);
            area.setCaretColor(TEXT);
            area.setSelectionColor(ACCENT_SOFT);
            area.setSelectedTextColor(TEXT);
            area.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
            JScrollPane scroll = new JScrollPane(area);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setViewportBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            add(scroll, BorderLayout.CENTER);
            area.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(SURFACE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            boolean focused = area.isFocusOwner();
            g2.setColor(focused ? ACCENT : BORDER);
            g2.setStroke(new BasicStroke(focused ? 1.6f : 1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
