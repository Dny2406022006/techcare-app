package vn.techcare.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.StackPane;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

public class StaffWorkspaceController implements Refreshable {

    @FXML private TabPane subTabs;
    @FXML private Tab incomingTab;
    @FXML private Tab claimedTab;
    @FXML private StackPane incomingSlot;
    @FXML private StackPane claimedSlot;

    private StaffBookingsController incomingController;
    private StaffRepairOrdersController claimedController;
    private IntConsumer onBadgeCountChanged;

    @FXML
    private void initialize() {
        subTabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == incomingTab && incomingController != null) {
                incomingController.refreshData();
            } else if (newTab == claimedTab && claimedController != null) {
                claimedController.refreshData();
            }
        });
    }

    public void initData(TechCareFacade facade,
                         Supplier<String> emailSupplier,
                         boolean isAdmin,
                         IntConsumer onBadgeCountChanged) {
        this.onBadgeCountChanged = onBadgeCountChanged;

        UiKit.LoadedView<StaffRepairOrdersController> claimedView = UiKit.loadFxml("/fxml/StaffRepairOrdersView.fxml");
        claimedController = claimedView.controller();
        claimedController.initData(facade, emailSupplier);
        claimedSlot.getChildren().setAll(claimedView.root());

        UiKit.LoadedView<StaffBookingsController> incomingView = UiKit.loadFxml("/fxml/StaffBookingsView.fxml");
        incomingController = incomingView.controller();
        incomingController.initData(
                facade,
                emailSupplier,
                isAdmin,
                claimedOrderId -> {
                    claimedController.refreshData();
                    subTabs.getSelectionModel().select(claimedTab);
                    claimedController.selectOrderById(claimedOrderId);
                },
                this::updateIncomingBadge
        );
        incomingSlot.getChildren().setAll(incomingView.root());
    }

    @Override
    public void refreshData() {
        incomingController.refreshData();
        claimedController.refreshData();
        updateIncomingBadge();
    }

    private void updateIncomingBadge() {
        int count = incomingController.incomingCount();
        incomingTab.setText(count > 0 ? "Tiếp nhận lịch hẹn (" + count + ")" : "Tiếp nhận lịch hẹn");
        if (onBadgeCountChanged != null) {
            onBadgeCountChanged.accept(count);
        }
    }
}
