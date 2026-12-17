package vn.techcare.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class DateTimeInputPanel extends JPanel {

    private final JTextField dayField = digitField(2, 3);
    private final JTextField monthField = digitField(2, 3);
    private final JTextField yearField = digitField(4, 5);
    private final JTextField hourField = digitField(2, 3);
    private final JTextField minuteField = digitField(2, 3);

    public DateTimeInputPanel() {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        setOpaque(false);

        wireSegment(dayField, 2, monthField, true);
        wireSegment(monthField, 2, yearField, true);
        wireSegment(yearField, 4, hourField, false);
        wireSegment(hourField, 2, minuteField, true);
        wireSegment(minuteField, 2, null, true);

        add(dayField);
        add(sep("/"));
        add(monthField);
        add(sep("/"));
        add(yearField);
        add(sep("  |  "));
        add(hourField);
        add(sep(":"));
        add(minuteField);

        JLabel hint = new JLabel("  (dd/MM/yyyy | HH:mm · 24h)");
        hint.setForeground(UiKit.MUTED);
        add(hint);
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
        String dd = dayField.getText().trim();
        String mm = monthField.getText().trim();
        String yyyy = yearField.getText().trim();
        String hh = hourField.getText().trim();
        String min = minuteField.getText().trim();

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
            LocalDate date = LocalDate.of(year, month, day);
            return LocalDateTime.of(date, LocalTime.of(hour, minute));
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

    private static JTextField digitField(int maxLen, int columns) {
        JTextField field = new JTextField(columns);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.LINE, 1),
                BorderFactory.createEmptyBorder(6, 4, 6, 4)
        ));
        field.setToolTipText(maxLen == 4 ? "4 chữ số" : "2 chữ số");
        return field;
    }

    private static JLabel sep(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiKit.FONT_BOLD);
        l.setForeground(UiKit.NAVY);
        return l;
    }

    private static void wireSegment(JTextField field, int maxLen, JTextField nextField, boolean padTwoDigits) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text != null && !text.chars().allMatch(Character::isDigit)) {
                    return;
                }
                int currentLen = fb.getDocument().getLength();
                int incomingLen = text == null ? 0 : text.length();
                if (currentLen - length + incomingLen > maxLen) {
                    return;
                }
                super.replace(fb, offset, length, text, attrs);
                if (text != null && !text.isEmpty() && nextField != null && fb.getDocument().getLength() == maxLen) {
                    nextField.requestFocusInWindow();
                }
            }
        });

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.selectAll();
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (padTwoDigits) {
                    String txt = field.getText().trim();
                    if (txt.length() == 1) {
                        field.setText("0" + txt);
                    }
                }
            }
        });
    }
}
