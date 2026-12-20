package vn.techcare.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

public final class UiKit {

    public static final String STYLESHEET_PATH = "/css/techcare.css";
    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DecimalFormat VND_FMT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("vi", "VN"));
        symbols.setGroupingSeparator('.');
        VND_FMT = new DecimalFormat("#,##0", symbols);
    }

    public record LoadedView<T>(Parent root, T controller) {}

    private UiKit() {}

    public static <T> LoadedView<T> loadFxml(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(UiKit.class.getResource(fxmlPath));
            Parent root = loader.load();
            return new LoadedView<>(root, loader.getController());
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể nạp giao diện FXML: " + fxmlPath, ex);
        }
    }

    public static void applyStylesheet(Scene scene) {
        String cssUrl = UiKit.class.getResource(STYLESHEET_PATH).toExternalForm();
        if (!scene.getStylesheets().contains(cssUrl)) {
            scene.getStylesheets().add(cssUrl);
        }
    }

    public static Stage createModalStage(Window owner, String title, Parent root, double width, double height) {
        Stage stage = new Stage();
        stage.initModality(Modality.WINDOW_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(title);
        Scene scene = new Scene(root, width, height);
        applyStylesheet(scene);
        stage.setScene(scene);
        stage.setMinWidth(Math.min(width, 460));
        stage.setMinHeight(Math.min(height, 340));
        return stage;
    }

    public static Window windowOf(Node node) {
        return node != null && node.getScene() != null ? node.getScene().getWindow() : null;
    }

    public static void setManagedVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    public static Button styledButton(String text, String styleClass, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add(styleClass);
        if (action != null) {
            btn.setOnAction(e -> action.run());
        }
        return btn;
    }

    public static <S> void setupColumn(TableColumn<S, String> col, Function<S, String> extractor) {
        col.setCellValueFactory(cell -> {
            S item = cell.getValue();
            return new SimpleStringProperty(item == null ? "" : extractor.apply(item));
        });
    }

    public static <T> void restoreSelection(TableView<T> table, Predicate<T> matcher) {
        if (matcher != null) {
            T matched = table.getItems().stream().filter(matcher).findFirst().orElse(null);
            if (matched != null) {
                table.getSelectionModel().select(matched);
                return;
            }
        }
        if (!table.getItems().isEmpty()) {
            table.getSelectionModel().selectFirst();
        }
    }

    public static <T> void setupCombo(ComboBox<T> combo, String emptyText, Function<T, String> formatter) {
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? emptyText : formatter.apply(item);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        });
        combo.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : (item == null ? emptyText : formatter.apply(item)));
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? emptyText : formatter.apply(item));
            }
        });
    }

    public static String formatMoney(BigDecimal amount) {
        return amount == null ? "Chưa cập nhật" : VND_FMT.format(amount) + " ₫";
    }

    // shortcut: base_price = 0 represents "Liên hệ" to fit NOT NULL CHECK(base_price >= 0)
    public static String formatServicePrice(BigDecimal amount) {
        return amount == null || amount.signum() == 0 ? "Liên hệ" : formatMoney(amount);
    }

    public static BigDecimal parseServicePrice(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập giá dịch vụ hoặc chữ 'Liên hệ'.");
        }
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.equals("liên hệ") || trimmed.equals("lien he")) {
            return BigDecimal.ZERO;
        }
        return parseMoney(raw, "giá cơ bản");
    }

    public static BigDecimal parseOptionalMoney(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return parseMoney(raw, fieldLabel);
    }

    public static BigDecimal parseMoney(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Hãy nhập " + fieldLabel + ".");
        }
        String normalized = raw.trim().replace(".", "").replace(",", "").replace("₫", "").trim();
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldLabel + " phải là số nguyên VND hợp lệ.");
        }
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "—" : DATE_TIME_FMT.format(dt);
    }

    public static void appendHistory(StringBuilder sb, List<TechCareFacade.HistoryView> history) {
        sb.append("\n--- Lịch sử xử lý ---\n");
        for (TechCareFacade.HistoryView hv : history) {
            String tr = hv.entry().getOldStatus() == null
                    ? "Tạo phiếu -> " + hv.entry().getNewStatus().label()
                    : hv.entry().getOldStatus().label() + " -> " + hv.entry().getNewStatus().label();
            sb.append("• ").append(formatDateTime(hv.entry().getCreatedAtLocal()))
                    .append(" | ").append(tr).append(" (").append(hv.actorName()).append(")");
            if (hv.entry().getNote() != null && !hv.entry().getNote().isBlank()) {
                sb.append(": ").append(hv.entry().getNote());
            }
            sb.append("\n");
        }
    }

    public static void showInfo(Window owner, String message) {
        showAlert(owner, Alert.AlertType.INFORMATION, "Thông báo", message);
    }

    public static void showError(Window owner, String message) {
        showAlert(owner, Alert.AlertType.ERROR, "Lỗi dữ liệu / Nghiệp vụ", message);
    }

    public static boolean confirm(Window owner, String question) {
        ButtonType yes = new ButtonType("Đồng ý", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("Hủy", ButtonBar.ButtonData.NO);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, question, yes, no);
        alert.setTitle("Xác nhận thao tác");
        alert.setHeaderText(null);
        if (owner != null) {
            alert.initOwner(owner);
        }
        return alert.showAndWait().orElse(no) == yes;
    }

    private static void showAlert(Window owner, Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.showAndWait();
    }
}
