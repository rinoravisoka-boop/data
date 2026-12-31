package provimet.gui;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javafx.animation.TranslateTransition;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Komponentët e vegjël që i përdorin të gjitha ekranet. */
final class Widgets {

    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final String[] MONTHS = {"Janar", "Shkurt", "Mars", "Prill", "Maj", "Qershor", "Korrik",
        "Gusht", "Shtator", "Tetor", "Nëntor", "Dhjetor"};

    private Widgets() {
    }

    // ---------- Tekstet ----------

    static Label label(String text, String... styles) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styles);
        return label;
    }

    /** @param tone teal, green, amber, gray ose neutral */
    static Label badge(String text, String tone) {
        Label badge = label(text, "badge", tone);
        badge.setMinWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    static void setBadge(Label badge, String text, String tone) {
        badge.setText(text);
        badge.getStyleClass().setAll("label", "badge", tone);
    }

    /** Badge-i i gjendjes së afatit, i njëjtë te studenti dhe te administrata. */
    static void setStatusBadge(Label badge, String status) {
        switch (status) {
            case "HAPUR" -> setBadge(badge, "Hapur", "teal");
            case "MBYLLUR" -> setBadge(badge, "Mbyllur", "gray");
            default -> setBadge(badge, "Planifikuar", "neutral");
        }
    }

    // ---------- Butonat ----------

    /** @param style primary, outline, danger ose on-header */
    static Button button(String text, String style, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.setOnAction(e -> action.run());
        return button;
    }

    static Button button(String text, String style, String icon, Runnable action) {
        Button button = button(text, style, action);
        button.setGraphic(Icons.icon(icon, 16));
        if (icon.equals(Icons.ARROW)) {
            button.setContentDisplay(ContentDisplay.RIGHT);
        }
        return button;
    }

    static ToggleButton toggleSwitch(String text) {
        Region track = new Region();
        track.getStyleClass().add("track");
        Region thumb = new Region();
        thumb.getStyleClass().add("thumb");
        thumb.setMaxSize(17, 17);
        thumb.setTranslateX(-8);
        StackPane graphic = new StackPane(track, thumb);
        graphic.setMinSize(37, 21);
        graphic.setMaxSize(37, 21);
        ToggleButton toggle = new ToggleButton(text, graphic);
        toggle.getStyleClass().setAll("switch");
        toggle.setMinWidth(Region.USE_PREF_SIZE);
        toggle.selectedProperty().addListener((o, was, on) -> {
            TranslateTransition slide = new TranslateTransition(Duration.millis(120), thumb);
            slide.setToX(on ? 8 : -8);
            slide.play();
        });
        return toggle;
    }

    // ---------- Pjesët e faqes ----------

    static StackPane logo() {
        StackPane logo = new StackPane(Icons.icon(Icons.LAYERS, 22));
        logo.getStyleClass().add("logo");
        return logo;
    }

    static HBox header(String title, String badge) {
        Label detail = label(badge, "header-badge");
        detail.setMinWidth(Region.USE_PREF_SIZE);
        HBox header = new HBox(logo(), label(title, "header-title"), detail, spacer());
        header.getStyleClass().add("header");
        return header;
    }

    static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /** Shirit i hollë: {@code ratio} nga 0 në 1; {@code low} e kthen në portokalli. */
    static final class CapacityBar extends Pane {
        private static final PseudoClass LOW = PseudoClass.getPseudoClass("low");
        private static final double THICKNESS = 9;
        private final Region track = new Region();
        private final Region fill = new Region();
        private double ratio;

        CapacityBar() {
            getStyleClass().add("capacity-bar");
            track.getStyleClass().add("track");
            fill.getStyleClass().add("fill");
            getChildren().addAll(track, fill);
            setMinHeight(THICKNESS);
            setPrefHeight(THICKNESS);
            setMaxHeight(THICKNESS);
        }

        void set(double newRatio, boolean low) {
            ratio = Math.max(0, Math.min(1, newRatio));
            pseudoClassStateChanged(LOW, low);
            requestLayout();
        }

        @Override
        protected void layoutChildren() {
            double width = getWidth();
            track.resizeRelocate(0, 0, width, THICKNESS);
            // Edhe një vend i vetëm duhet të duket, prandaj mbushja ka gjerësi minimale.
            fill.resizeRelocate(0, 0, ratio == 0 ? 0 : Math.max(THICKNESS, width * ratio), THICKNESS);
        }
    }

    // ---------- Formatimi ----------

    static String date(String iso) {
        return LocalDateTime.parse(iso).format(DATE);
    }

    /** P.sh. "29 Janar, 09:00". */
    static String longDate(LocalDateTime date) {
        return String.format("%02d %s, %02d:%02d", date.getDayOfMonth(), MONTHS[date.getMonthValue() - 1],
                date.getHour(), date.getMinute());
    }

    /** Kërkimi nuk dallon shkronjat e mëdha dhe as ë/e, ç/c. */
    static String searchable(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
