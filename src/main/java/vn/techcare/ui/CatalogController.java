package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import vn.techcare.catalog.Service;

import java.util.function.Consumer;

public class CatalogController implements Refreshable {

    @FXML private Button actionButton;
    @FXML private TableView<Service> table;
    @FXML private TableColumn<Service, String> idCol;
    @FXML private TableColumn<Service, String> nameCol;
    @FXML private TableColumn<Service, String> priceCol;
    @FXML private TableColumn<Service, String> descCol;
    @FXML private TextArea detailArea;

    private TechCareFacade facade;
    private Consumer<Service> onAction;

    @FXML
    private void initialize() {
        UiKit.setupColumn(idCol, s -> "#" + s.getId());
        UiKit.setupColumn(nameCol, Service::getName);
        UiKit.setupColumn(priceCol, s -> UiKit.formatServicePrice(s.getBasePrice()));
        UiKit.setupColumn(descCol, s -> s.getDescription() == null ? "—" : s.getDescription());

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, s) -> renderDetail(s));
    }

    public void initData(TechCareFacade facade, String actionLabel, Consumer<Service> onAction) {
        this.facade = facade;
        this.onAction = onAction;
        if (actionLabel != null && onAction != null) {
            actionButton.setText(actionLabel);
            UiKit.setManagedVisible(actionButton, true);
        } else {
            UiKit.setManagedVisible(actionButton, false);
        }
    }

    @FXML
    private void handleAction() {
        if (onAction != null) {
            onAction.accept(table.getSelectionModel().getSelectedItem());
        }
    }

    private void renderDetail(Service s) {
        if (s == null) {
            detailArea.setText("Chọn một dịch vụ trong bảng để xem mô tả chi tiết và giá tham khảo.");
            return;
        }
        detailArea.setText("Dịch vụ: " + s.getName()
                + "\nGiá cơ bản tham khảo: " + UiKit.formatServicePrice(s.getBasePrice())
                + "\n\nMô tả:\n" + (s.getDescription() != null ? s.getDescription() : "Chưa có mô tả chi tiết."));
        detailArea.positionCaret(0);
    }

    @Override
    public void refreshData() {
        table.getItems().setAll(facade.activeServices());
        if (!table.getItems().isEmpty() && table.getSelectionModel().getSelectedItem() == null) {
            table.getSelectionModel().selectFirst();
        }
    }
}
