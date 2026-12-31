package provimet.gui;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/** Fushë me etiketë dhe gabim poshtë saj. Validimi këtu është ndihmë; serveri e përsërit gjithmonë. */
class Field extends VBox {

    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

    private final TextField input;
    private final Label error = Widgets.label("", "field-error");
    private final Function<String, String> validator;

    /** @param validator kthen tekstin e gabimit, ose null kur vlera është në rregull */
    private Field(String label, TextField input, Function<String, String> validator) {
        super(5);
        this.input = input;
        this.validator = validator;
        Label name = Widgets.label(label, "field-label");
        name.setLabelFor(input);
        getChildren().addAll(name, input);
        input.textProperty().addListener((o, old, text) -> showError(null));
    }

    static Field text(String label, String value, Function<String, String> validator) {
        return new Field(label, new TextField(value), validator);
    }

    static Field required(String label, String value) {
        return text(label, value, text -> text.isBlank() ? "Plotëso këtë fushë" : null);
    }

    static Field password(String label, Function<String, String> validator) {
        return new Field(label, new PasswordField(), validator);
    }

    static Field currentPassword(String label) {
        return password(label, text -> text.isEmpty() ? "Plotëso këtë fushë" : null);
    }

    static Field newPassword(String label) {
        return password(label, text -> text.length() < 8 ? "Duhen të paktën 8 shenja" : null);
    }

    static Field date(String label, LocalDateTime value) {
        Field field = text(label, value.format(Widgets.DATE), text -> {
            try {
                LocalDateTime.parse(text.trim(), Widgets.DATE);
                return null;
            } catch (DateTimeParseException e) {
                return "Shkruaje si 25.01.2027 09:00";
            }
        });
        field.input.setPromptText("dd.mm.vvvv oo:mm");
        return field;
    }

    static Field number(String label, String value, int min, int max) {
        return text(label, value, text -> {
            try {
                int number = Integer.parseInt(text.trim());
                return number >= min && number <= max ? null : "Lejohet nga " + min + " deri në " + max;
            } catch (NumberFormatException e) {
                return "Shkruaj një numër nga " + min + " deri në " + max;
            }
        });
    }

    String value() {
        return input.getText();
    }

    LocalDateTime dateValue() {
        return LocalDateTime.parse(input.getText().trim(), Widgets.DATE);
    }

    TextField input() {
        return input;
    }

    boolean validate() {
        String message = validator.apply(input.getText());
        showError(message);
        return message == null;
    }

    private void showError(String message) {
        input.pseudoClassStateChanged(INVALID, message != null);
        getChildren().remove(error);
        if (message != null) {
            error.setText(message);
            getChildren().add(error);
        }
    }
}
