package com.labirent.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.DoubleConsumer;

/**
 * Ödev slaytındaki mavi-kırmızı 10 parçalı hamle/denge kaydırıcı çubuğunun modern koyu tema sürümü.
 */
public class MoveSliderBar extends JPanel {

    private static final int SEGMENT_COUNT = 10;
    private static final Color BLUE_LEFT = new Color(37, 99, 235);
    private static final Color BLUE_RIGHT = new Color(14, 165, 233);
    private static final Color RED_LEFT = new Color(244, 63, 94);
    private static final Color RED_RIGHT = new Color(220, 38, 38);

    private double ratio = 0.72;
    private String leftLabel = "Hamle: 0";
    private String centerLabel = "Hamle Modu";
    private String rightLabel = "Sınırsız";
    private boolean interactive = false;
    private DoubleConsumer onRatioChanged;

    public MoveSliderBar() {
        setPreferredSize(new Dimension(440, 58));
        setMinimumSize(new Dimension(260, 54));
        setOpaque(false);

        MouseAdapter dragHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                updateFromMouse(e.getX());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                updateFromMouse(e.getX());
            }
        };
        addMouseListener(dragHandler);
        addMouseMotionListener(dragHandler);
    }

    private void updateFromMouse(int mouseX) {
        if (!interactive) {
            return;
        }
        int pad = 22;
        int trackW = Math.max(1, getWidth() - pad * 2);
        double next = Math.max(0.0, Math.min(1.0, (mouseX - pad) / (double) trackW));
        setRatio(next);
        if (onRatioChanged != null) {
            onRatioChanged.accept(next);
        }
    }

    public void setInteractive(boolean interactive, DoubleConsumer onRatioChanged) {
        this.interactive = interactive;
        this.onRatioChanged = onRatioChanged;
        setCursor(interactive ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    public void setRatio(double ratio) {
        this.ratio = Math.max(0.0, Math.min(1.0, ratio));
        repaint();
    }

    public double getRatio() {
        return ratio;
    }

    public void setLabels(String leftLabel, String centerLabel, String rightLabel) {
        this.leftLabel = leftLabel != null ? leftLabel : "";
        this.centerLabel = centerLabel != null ? centerLabel : "";
        this.rightLabel = rightLabel != null ? rightLabel : "";
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int padX = 20;
        int barY = 14;
        int barH = 13;
        int trackW = Math.max(60, w - padX * 2);
        int gap = 5;
        double segW = (trackW - gap * (SEGMENT_COUNT - 1)) / (double) SEGMENT_COUNT;

        int knobX = padX + (int) Math.round(ratio * trackW);

        GradientPaint blueGrad = new GradientPaint(padX, barY, BLUE_LEFT, padX + trackW, barY, BLUE_RIGHT);
        GradientPaint redGrad = new GradientPaint(padX, barY, RED_LEFT, padX + trackW, barY, RED_RIGHT);

        for (int i = 0; i < SEGMENT_COUNT; i++) {
            int sx = padX + (int) Math.round(i * (segW + gap));
            int sw = (int) Math.round(segW);

            if (sx + sw <= knobX) {
                g2.setPaint(blueGrad);
                g2.fillRoundRect(sx, barY, sw, barH, 7, 7);
            } else if (sx >= knobX) {
                g2.setPaint(redGrad);
                g2.fillRoundRect(sx, barY, sw, barH, 7, 7);
            } else {
                g2.setPaint(redGrad);
                g2.fillRoundRect(sx, barY, sw, barH, 7, 7);
                int bluePart = Math.max(0, knobX - sx);
                g2.setPaint(blueGrad);
                g2.fillRoundRect(sx, barY, bluePart, barH, 7, 7);
            }

            // İnce üst parlama
            g2.setColor(new Color(255, 255, 255, 45));
            g2.drawRoundRect(sx, barY, sw, barH, 7, 7);
        }

        // Parlayan beyaz dairesel knob
        int knobR = 12;
        int knobCy = barY + barH / 2;
        g2.setColor(new Color(56, 189, 248, 70));
        g2.fillOval(knobX - knobR - 3, knobCy - knobR - 3, (knobR + 3) * 2, (knobR + 3) * 2);

        g2.setColor(new Color(0, 0, 0, 90));
        g2.fillOval(knobX - knobR, knobCy - knobR + 2, knobR * 2, knobR * 2);

        g2.setColor(Color.WHITE);
        g2.fillOval(knobX - knobR, knobCy - knobR, knobR * 2, knobR * 2);

        g2.setColor(new Color(14, 165, 233));
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(knobX - knobR + 1, knobCy - knobR + 1, knobR * 2 - 2, knobR * 2 - 2);

        // Alt etiketler
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        int textY = barY + barH + 22;

        g2.setColor(new Color(96, 165, 250));
        g2.drawString(leftLabel, padX, textY);

        g2.setColor(ModernUI.TEXT_PRIMARY);
        int centerW = g2.getFontMetrics().stringWidth(centerLabel);
        g2.drawString(centerLabel, (w - centerW) / 2, textY);

        g2.setColor(new Color(251, 113, 133));
        int rightW = g2.getFontMetrics().stringWidth(rightLabel);
        g2.drawString(rightLabel, w - padX - rightW, textY);

        g2.dispose();
    }
}
