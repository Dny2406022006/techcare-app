package vn.techcare.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class DateTimeInputControl extends HBox {

    private final TextField dayField = digitField(2, 42);
    private final TextField monthField = digitField(2, 42);
    private final TextField yearField = digitField(4, 62);
    private final TextField hourField = digitField(2, 42);
    private final TextField minuteField = digitField(2, 42);

    public DateTimeInputControl() {
        super(4);
        setAlignment(Pos.CENTER_LEFT);

        wireSegment(dayField, 2, monthField, true);
        wireSegment(monthField, 2, yearField, true);
        wireSegment(yearField, 4, hourField, false);
        wireSegment(hourField, 2, minuteField, true);
        wireSegment(minuteField, 2, null, true);

        Label hint = new Label("  (dd/MM/yyyy | HH:mm · 24h)");
        hint.getStyleClass().add("muted-label");

        getChildren().addAll(
                dayField, sep("/"), monthField, sep("/"), yearField,
                sep("  |  "),
                hourField, sep(":"), minuteField,
                hint
        );
    }

    public void setDateTime(LocalDateTime dt) {
        if (dt == null) {
            setFields("", "", "", "", "");
            return;
        }
        setFields(
                "%02d".formatted(dt.getDayOfMonth()),
                "%02d".formatted(dt.getMonthValue()),
                "%04d".formatted(dt.getYear()),
                "%02d".formatted(dt.getHour()),
                "%02d".formatted(dt.getMinute())
        );
    }

    public void setFields(String day, String month, String year, String hour, String minute) {
        dayField.setText(day == null ? "" : day);
        monthField.setText(month == null ? "" : month);
        yearField.setText(year == null ? "" : year);
        hourField.setText(hour == null ? "" : hour);
        minuteField.setText(minute == null ? "" : minute);
    }

    public LocalDateTime toLocalDateTime() {
        return parseDateTime(
                dayField.getText(),
                monthField.getText(),
                yearField.getText(),
                hourField.getText(),
                minuteField.getText()
        );
    }

    public static LocalDateTime parseDateTime(String ddRaw, String mmRaw, String yyyyRaw, String hhRaw, String minRaw) {
        String dd = ddRaw == null ? "" : ddRaw.trim();
        String mm = mmRaw == null ? "" : mmRaw.trim();
        String yyyy = yyyyRaw == null ? "" : yyyyRaw.trim();
        String hh = hhRaw == null ? "" : hhRaw.trim();
        String min = minRaw == null ? "" : minRaw.trim();

        if (dd.isEmpty() || mm.isEmpty() || yyyy.isEmpty() || hh.isEmpty() || min.isEmpty()) {
            throw new IllegalArgumentException("Hãy điền đầy đủ Ngày / Tháng / Năm | Giờ : Phút.");
        }

        int day = parseInt(dd, "Ngày");
        int month = parseInt(mm, "Tháng");
        int year = parseInt(yyyy, "Năm");
        int hour = parseInt(hh, "Giờ");
        int minute = parseInt(min, "Phút");

        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException("Năm phải gồm 4 chữ số từ 2000 đến 2100.");
        }
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Tháng phải từ 01 đến 12.");
        }
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("Giờ (theo chuẩn 24h) phải từ 00 đến 23.");
        }
        if (minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Phút phải từ 00 đến 59.");
        }

        try {
            return LocalDateTime.of(LocalDate.of(year, month, day), LocalTime.of(hour, minute));
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Ngày %02d/%02d/%04d không hợp lệ.".formatted(day, month, year));
        }
    }

    private static int parseInt(String raw, String label) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " phải là chữ số hợp lệ.");
        }
    }

    private static TextField digitField(int maxLen, double width) {
        TextField field = new TextField();
        field.setPrefWidth(width);
        field.setMinWidth(width);
        field.getStyleClass().add("date-segment");
        field.setTooltip(new Tooltip(maxLen == 4 ? "4 chữ số" : "2 chữ số"));
        return field;
    }

    private static Label sep(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("date-sep");
        return l;
    }

    private static void wireSegment(TextField field, int maxLen, TextField nextField, boolean padTwoDigits) {
        field.setTextFormatter(new TextFormatter<>(change -> {
            String next = change.getControlNewText();
            if (!next.chars().allMatch(Character::isDigit) || next.length() > maxLen) {
                return null;
            }
            return change;
        }));
        field.textProperty().addListener((obs, oldVal, newVal) -> {
            if (nextField != null && newVal != null && newVal.length() == maxLen && field.isFocused()) {
                nextField.requestFocus();
            }
        });
        field.focusedProperty().addListener((obs, wasFocused, focused) -> {
            if (focused) {
                field.selectAll();
            } else if (padTwoDigits) {
                String txt = field.getText().trim();
                if (txt.length() == 1) {
                    field.setText("0" + txt);
                }
            }
        });
    }
}
