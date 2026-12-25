package com.ximilib.presentation.util;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.*;
import java.util.Collections;
import javax.swing.*;
import javax.swing.border.AbstractBorder;

public class UITheme {

    public static final Color PRIMARY = Color.decode("#DB2777");
    public static final Color PRIMARY_HOVER = Color.decode("#BE185D");
    public static final Color PRIMARY_PRESSED = Color.decode("#9D174D");
    public static final Color PASTEL = Color.decode("#F9A8D4");
    public static final Color PASTEL_MID = Color.decode("#FBCFE8");
    public static final Color BRAND_GRADIENT_MID = Color.decode("#F472B6");
    public static final Color TINT = Color.decode("#FCE7F3");
    public static final Color TINT_LIGHT = Color.decode("#FDF2F8");
    public static final Color ON_TINT = Color.decode("#9D174D");
    public static final Color ON_PASTEL = Color.decode("#831843");
    public static final Color PAGE_BG = Color.decode("#FFF7FA");
    public static final Color CARD_BORDER = Color.decode("#F3E4EC");
    public static final Color TEXT_PRIMARY = Color.decode("#1F1720");
    public static final Color TEXT_MUTED = Color.decode("#6B5A66");
    public static final Color ON_PRIMARY = Color.decode("#FFFFFF");

    public static final String HEX_PRIMARY = "#DB2777";
    public static final String HEX_PRIMARY_HOVER = "#BE185D";
    public static final String HEX_PRIMARY_PRESSED = "#9D174D";
    public static final String HEX_PASTEL = "#F9A8D4";
    public static final String HEX_PASTEL_MID = "#FBCFE8";
    public static final String HEX_TINT = "#FCE7F3";
    public static final String HEX_TINT_LIGHT = "#FDF2F8";
    public static final String HEX_ON_TINT = "#9D174D";
    public static final String HEX_ON_PASTEL = "#831843";
    public static final String HEX_PAGE_BG = "#FFF7FA";
    public static final String HEX_CARD_BORDER = "#F3E4EC";
    public static final String HEX_TEXT_PRIMARY = "#1F1720";
    public static final String HEX_TEXT_MUTED = "#6B5A66";
    public static final String HEX_ON_PRIMARY = "#FFFFFF";

    public static final Color BG_LIGHT = PAGE_BG;
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER = CARD_BORDER;
    public static final Color BORDER_FOCUS = PRIMARY;
    public static final Color ROW_SELECTED = TINT;
    public static final Color TEXT_MAIN = TEXT_PRIMARY;
    public static final Color PRIMARY_TINT = TINT;
    public static final Color PRIMARY_MINT = PASTEL;
    public static final Color PRIMARY_LIGHT = PASTEL_MID;

    public static final Color SUCCESS_GREEN = Color.decode("#10B981");
    public static final Color SUCCESS_TEXT = Color.decode("#047857");
    public static final Color SUCCESS_BG = Color.decode("#D1FAE5");
    public static final Color WARNING_TEXT = Color.decode("#B45309");
    public static final Color WARNING_BG = Color.decode("#FEF3C7");
    public static final Color DANGER_TEXT = Color.decode("#B91C1C");
    public static final Color DANGER_BG = Color.decode("#FEE2E2");
    public static final Color PURPLE_TEXT = Color.decode("#7E22CE");
    public static final Color PURPLE_BG = Color.decode("#F3E8FF");

    public static final Font FONT_TITLE_LARGE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font("Segoe UI", Font.BOLD, 11);

    public static String getAvatarInitial(String fullName) {
        if (fullName == null) return "U";
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) return "U";
        int lastSpace = trimmed.lastIndexOf(' ');
        if (lastSpace >= 0 && lastSpace + 1 < trimmed.length()) {
            return String.valueOf(trimmed.charAt(lastSpace + 1)).toUpperCase();
        }
        return String.valueOf(trimmed.charAt(0)).toUpperCase();
    }

    public static void setupLookAndFeel() {
        try {
            FlatLaf.setGlobalExtraDefaults(Collections.singletonMap("@accentColor", HEX_PRIMARY));
            FlatLightLaf.setup();

            UIManager.put("Button.arc", 999);
            UIManager.put("Component.arc", 12);
            UIManager.put("TextComponent.arc", 12);

            UIManager.put("Component.focusColor", PRIMARY);
            UIManager.put("Component.borderColor", CARD_BORDER);
            UIManager.put("Component.focusedBorderColor", PRIMARY);

            UIManager.put("Panel.background", PAGE_BG);
            UIManager.put("Table.selectionBackground", TINT);
            UIManager.put("Table.selectionForeground", ON_TINT);
            UIManager.put("Table.gridColor", CARD_BORDER);
            UIManager.put("TableHeader.background", TINT);
            UIManager.put("TableHeader.foreground", TEXT_PRIMARY);
            UIManager.put("TableHeader.bottomSeparatorColor", CARD_BORDER);

            UIManager.put("ScrollBar.thumbHoverColor", PASTEL_MID);
            UIManager.put("CheckBox.icon.selectedBorderColor", PRIMARY);
            UIManager.put("CheckBox.icon.selectedBackground", PRIMARY);

            ToolTipManager.sharedInstance().setInitialDelay(150);
            ToolTipManager.sharedInstance().setReshowDelay(100);
            ToolTipManager.sharedInstance().setDismissDelay(5000);
        } catch (Throwable e) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
        }
    }

    public static JButton createPillButton(String text, Color bgColor, Color fgColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(TINT);
                } else if (getModel().isPressed()) {
                    g2.setColor(bgColor.equals(PRIMARY) ? PRIMARY_PRESSED : bgColor.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(bgColor.equals(PRIMARY) ? PRIMARY_HOVER : new Color(
                        Math.max(0, bgColor.getRed() - 15),
                        Math.max(0, bgColor.getGreen() - 15),
                        Math.max(0, bgColor.getBlue() - 15)
                    ));
                } else {
                    g2.setColor(bgColor);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BOLD);
        btn.setForeground(fgColor);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setMargin(new Insets(6, 16, 6, 16));
        return btn;
    }

    public static Color getStripedRowBg(boolean isSelected, int row) {
        if (isSelected) return TINT;
        if (row % 2 == 1) return TINT_LIGHT;
        return CARD_BG;
    }

    public static JLabel createInlineErrorLabel() {
        JLabel lbl = new JLabel();
        lbl.setFont(FONT_SMALL);
        lbl.setForeground(DANGER_TEXT);
        lbl.setVisible(false);
        return lbl;
    }

    public static void setFieldError(JComponent field, JLabel errorLabel, String message) {
        boolean hasError = (message != null && !message.isBlank());
        if (field != null) {
            field.putClientProperty("JComponent.outline", hasError ? "error" : null);
        }
        if (errorLabel != null) {
            errorLabel.setText(hasError ? message : "");
            errorLabel.setVisible(hasError);
        }
    }

    public static class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        public RoundedBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(radius / 2, radius / 2, radius / 2, radius / 2);
        }
    }

    private static final java.util.Map<String, java.awt.image.BufferedImage> COVER_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    public static java.awt.image.BufferedImage loadCoverImage(String path, int targetW, int targetH) {
        if (path == null || path.isBlank()) return null;
        String cacheKey = path + "@" + targetW + "x" + targetH;
        java.awt.image.BufferedImage cached = COVER_CACHE.get(cacheKey);
        if (cached != null) return cached;

        try {
            java.awt.image.BufferedImage raw = null;
            String fileName = new java.io.File(path).getName();
            java.net.URL url = UITheme.class.getResource("/assets/covers/" + fileName);
            if (url == null) {
                url = UITheme.class.getResource(path.startsWith("/") ? path : "/" + path);
            }
            if (url != null) {
                raw = javax.imageio.ImageIO.read(url);
            }
            if (raw == null) {
                java.io.File f = new java.io.File(path);
                if (f.exists()) raw = javax.imageio.ImageIO.read(f);
            }
            if (raw == null) {
                java.io.File fRes = new java.io.File("sources/src/main/resources/assets/covers/" + fileName);
                if (fRes.exists()) raw = javax.imageio.ImageIO.read(fRes);
            }
            if (raw == null) {
                java.io.File fRes2 = new java.io.File("src/main/resources/assets/covers/" + fileName);
                if (fRes2.exists()) raw = javax.imageio.ImageIO.read(fRes2);
            }

            if (raw != null) {
                int w = (targetW > 0) ? targetW : raw.getWidth();
                int h = (targetH > 0) ? targetH : raw.getHeight();
                java.awt.image.BufferedImage thumb = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D g2 = thumb.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.drawImage(raw, 0, 0, w, h, null);
                g2.dispose();
                raw.flush();
                COVER_CACHE.put(cacheKey, thumb);
                return thumb;
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void loadCoverImageAsync(String path, int targetW, int targetH, java.util.function.Consumer<java.awt.image.BufferedImage> onLoaded) {
        if (path == null || path.isBlank()) return;
        String cacheKey = path + "@" + targetW + "x" + targetH;
        java.awt.image.BufferedImage cached = COVER_CACHE.get(cacheKey);
        if (cached != null) {
            if (onLoaded != null) onLoaded.accept(cached);
            return;
        }

        new SwingWorker<java.awt.image.BufferedImage, Void>() {
            @Override
            protected java.awt.image.BufferedImage doInBackground() {
                return loadCoverImage(path, targetW, targetH);
            }

            @Override
            protected void done() {
                try {
                    java.awt.image.BufferedImage img = get();
                    if (img != null && onLoaded != null) {
                        onLoaded.accept(img);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }
}
