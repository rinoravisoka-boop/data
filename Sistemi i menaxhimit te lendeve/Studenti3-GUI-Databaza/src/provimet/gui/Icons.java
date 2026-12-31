package provimet.gui;

import javafx.scene.Group;
import javafx.scene.shape.SVGPath;

/** Ikonat vizatohen si vija SVG në një katror 24x24; ngjyra vjen nga theme.css. */
final class Icons {

    static final String LAYERS = "M12 3 L21 8 L12 13 L3 8 Z M3 12 L12 17 L21 12 M3 16 L12 21 L21 16";
    static final String SEARCH = "M18 11 A7 7 0 1 1 4 11 A7 7 0 1 1 18 11 M16 16 L21 21";
    static final String CALENDAR = "M5 5 H19 A2 2 0 0 1 21 7 V19 A2 2 0 0 1 19 21 H5 A2 2 0 0 1 3 19 V7 A2 2 0 0 1 5 5"
            + " M3 10 H21 M8 2.5 V7 M16 2.5 V7";
    static final String LOGOUT = "M9 4 H6 A2 2 0 0 0 4 6 V18 A2 2 0 0 0 6 20 H9 M10 12 H21 M17 8 L21 12 L17 16";
    static final String CHECK = "M5 12.5 L10 17.5 L20 7";
    static final String CHECK_CIRCLE = "M21 11 V12 A9 9 0 1 1 15.5 3.7 M8.5 11.5 L12 15 L21 5.5";
    static final String ARROW = "M4 12 H20 M14 6 L20 12 L14 18";
    static final String WARNING = "M12 3.5 L22 20.5 H2 Z M12 10 V14.5 M12 17.4 V17.5";
    static final String INFO = "M21 12 A9 9 0 1 1 3 12 A9 9 0 1 1 21 12 M12 11 V16.5 M12 7.6 V7.7";
    static final String LOCK = "M6 11 H18 A1.5 1.5 0 0 1 19.5 12.5 V19.5 A1.5 1.5 0 0 1 18 21 H6"
            + " A1.5 1.5 0 0 1 4.5 19.5 V12.5 A1.5 1.5 0 0 1 6 11 M8 11 V7.5 A4 4 0 0 1 16 7.5 V11";
    static final String OFFLINE = "M3 3 L21 21 M5 12.5 A10 10 0 0 1 9.5 10 M14.5 10 A10 10 0 0 1 19 12.5"
            + " M8.5 16 A5 5 0 0 1 14 15.2 M2 8.8 A15 15 0 0 1 6 6.2 M11 5 A15 15 0 0 1 22 8.8 M12 19.9 V20";
    static final String STUDENT = "M12 4 L22 9 L12 14 L2 9 Z M6 11.2 V16 C6 17.8 9 19 12 19 C15 19 18 17.8 18 16 V11.2"
            + " M22 9 V15";
    static final String ADMIN = "M12 3 L20 6 V11.5 C20 16 16.7 19.5 12 21 C7.3 19.5 4 16 4 11.5 V6 Z"
            + " M8.5 12 L11 14.5 L15.5 9.5";
    static final String PLUS = "M12 5 V19 M5 12 H19";
    static final String DOWNLOAD = "M12 4 V15 M7 10.5 L12 15.5 L17 10.5 M4 20 H20";

    private Icons() {
    }

    static Group icon(String path, double size) {
        SVGPath shape = new SVGPath();
        shape.setContent(path);
        shape.getStyleClass().add("icon");
        shape.setScaleX(size / 24);
        shape.setScaleY(size / 24);
        return new Group(shape); // Group e merr parasysh shkallën kur llogaritet vendosja.
    }
}
