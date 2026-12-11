package com.labirent.ui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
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
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Uygulamanın modern koyu slate arayüz teması ve özel çizimli Swing bileşenleri.
 */
public final class ModernUI {

    // Modern Slate & Neon Accent Renk Paleti
    public static final Color BG_APP = new Color(11, 18, 32);
    public static final Color BG_HEADER = new Color(15, 23, 42);
    public static final Color BG_CARD = new Color(24, 34, 54);
    public static final Color BG_CARD_ALT = new Color(30, 43, 68);
    public static final Color BG_INPUT = new Color(15, 23, 42);
    public static final Color BORDER_SUBTLE = new Color(51, 65, 85);
    public static final Color BORDER_FOCUS = new Color(56, 189, 248);

    public static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    public static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Color ACCENT_CYAN = new Color(14, 165, 233);
    public static final Color ACCENT_CYAN_DARK = new Color(2, 132, 199);
    public static final Color ACCENT_EMERALD = new Color(16, 185, 129);
    public static final Color ACCENT_AMBER = new Color(245, 158, 11);
    public static final Color ACCENT_ROSE = new Color(244, 63, 94);
    public static final Color ACCENT_INDIGO = new Color(99, 102, 241);

    private ModernUI() {
    }

    /**
     * Yumuşak yuvarlatılmış köşeli modern kart paneli.
     */
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color fillColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color fillColor, Color borderColor) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public void setFillColor(Color fillColor) {
            this.fillColor = fillColor;
            repaint();
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Hover ve aktif durum destekli modern yuvarlatılmış buton.
     */
    public static class ModernButton extends JButton {
        private Color baseColor;
        private Color hoverColor;
        private Color borderColor;
        private int radius = 10;
        private boolean hovered = false;
        private boolean activeTab = false;

        public ModernButton(String text, Color baseColor, Color hoverColor, Color fgColor, Color borderColor) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.borderColor = borderColor;
            setForeground(fgColor);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 12, 8, 12));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        hovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        public void setRadius(int radius) {
            this.radius = radius;
            repaint();
        }

        public void setActiveTab(boolean activeTab) {
            this.activeTab = activeTab;
            repaint();
        }

        public void setPalette(Color base, Color hover, Color fg, Color border) {
            this.baseColor = base;
            this.hoverColor = hover;
            this.borderColor = border;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            Color fill;
            if (!isEnabled()) {
                fill = new Color(36, 48, 70);
            } else if (activeTab) {
                g2.setPaint(new GradientPaint(0, 0, ACCENT_CYAN, w, h, ACCENT_INDIGO));
                g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
                fill = null;
            } else if (getModel().isPressed()) {
                fill = baseColor.darker();
            } else if (hovered) {
                fill = hoverColor;
            } else {
                fill = baseColor;
            }

            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }

            if (borderColor != null && !activeTab) {
                g2.setColor(isEnabled() ? borderColor : new Color(45, 58, 80));
                g2.setStroke(new BasicStroke(1.1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static ModernButton primaryButton(String text) {
        return new ModernButton(text, ACCENT_CYAN_DARK, ACCENT_CYAN, Color.WHITE, ACCENT_CYAN);
    }

    public static ModernButton emeraldButton(String text) {
        return new ModernButton(text, new Color(5, 150, 105), ACCENT_EMERALD, Color.WHITE, ACCENT_EMERALD);
    }

    public static ModernButton dangerButton(String text) {
        return new ModernButton(text, new Color(190, 18, 60), ACCENT_ROSE, Color.WHITE, ACCENT_ROSE);
    }

    public static ModernButton secondaryButton(String text) {
        return new ModernButton(text, BG_CARD_ALT, new Color(45, 62, 95), TEXT_PRIMARY, BORDER_SUBTLE);
    }

    public static ModernButton tabButton(String text) {
        ModernButton b = new ModernButton(text, new Color(22, 33, 54), new Color(34, 49, 78), TEXT_SECONDARY, BORDER_SUBTLE);
        b.setRadius(18);
        b.setBorder(new EmptyBorder(7, 14, 7, 14));
        return b;
    }

    /**
     * Sağ panelde modern KPI istatistik kutusu.
     */
    public static RoundedPanel createMetricTile(String caption, JLabel valueLabel, Color accentColor) {
        RoundedPanel tile = new RoundedPanel(10, BG_INPUT, BORDER_SUBTLE);
        tile.setLayout(new BorderLayout(0, 2));
        tile.setBorder(new EmptyBorder(7, 10, 7, 10));

        JLabel cap = new JLabel(caption);
        cap.setFont(new Font("SansSerif", Font.BOLD, 10));
        cap.setForeground(TEXT_SECONDARY);

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        valueLabel.setForeground(accentColor);
        valueLabel.setHorizontalAlignment(SwingConstants.LEFT);

        tile.add(cap, BorderLayout.NORTH);
        tile.add(valueLabel, BorderLayout.CENTER);
        return tile;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 13));
        l.setForeground(TEXT_PRIMARY);
        return l;
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.PLAIN, 12));
        l.setForeground(TEXT_SECONDARY);
        return l;
    }

    public static void styleTextField(JTextField field) {
        field.setBackground(BG_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(ACCENT_CYAN);
        field.setFont(new Font("SansSerif", Font.PLAIN, 12));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                new EmptyBorder(5, 8, 5, 8)
        ));
    }

    public static void styleCheckBox(JCheckBox cb) {
        cb.setOpaque(false);
        cb.setForeground(TEXT_PRIMARY);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cb.setFocusPainted(false);
        cb.setFocusable(false);
    }

    public static <T> void styleComboBox(JComboBox<T> combo) {
        combo.setBackground(BG_CARD_ALT);
        combo.setForeground(TEXT_PRIMARY);
        combo.setFont(new Font("SansSerif", Font.BOLD, 12));
        combo.setFocusable(false);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setBorder(new EmptyBorder(5, 8, 5, 8));
                if (isSelected) {
                    lbl.setBackground(ACCENT_CYAN_DARK);
                    lbl.setForeground(Color.WHITE);
                } else {
                    lbl.setBackground(BG_CARD);
                    lbl.setForeground(TEXT_PRIMARY);
                }
                return lbl;
            }
        });
    }

    public static void styleSpinner(JSpinner spinner) {
        spinner.setPreferredSize(new Dimension(72, 28));
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor de) {
            de.getTextField().setBackground(BG_INPUT);
            de.getTextField().setForeground(TEXT_PRIMARY);
            de.getTextField().setCaretColor(ACCENT_CYAN);
            de.getTextField().setFont(new Font("SansSerif", Font.BOLD, 12));
            de.getTextField().setBorder(new EmptyBorder(3, 6, 3, 6));
        }
    }
}
