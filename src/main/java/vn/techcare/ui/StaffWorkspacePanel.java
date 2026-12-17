package vn.techcare.ui;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

public class StaffWorkspacePanel extends JPanel implements Refreshable {

    private final JTabbedPane subTabs = new JTabbedPane();
    private final StaffBookingsPanel incomingPanel;
    private final StaffRepairOrdersPanel claimedPanel;
    private final IntConsumer onBadgeCountChanged;

    public StaffWorkspacePanel(TechCareFacade facade,
                               Supplier<String> emailSupplier,
                               boolean isAdmin,
                               IntConsumer onBadgeCountChanged) {
        super(new BorderLayout());
        this.onBadgeCountChanged = onBadgeCountChanged;
        setBackground(UiKit.BG);

        this.claimedPanel = new StaffRepairOrdersPanel(facade, emailSupplier);
        this.incomingPanel = new StaffBookingsPanel(
                facade,
                emailSupplier,
                isAdmin,
                claimedOrderId -> {
                    claimedPanel.refreshData();
                    subTabs.setSelectedComponent(claimedPanel);
                    claimedPanel.selectOrderById(claimedOrderId);
                },
                this::updateIncomingBadge
        );

        subTabs.setBackground(UiKit.BG);
        subTabs.addTab("Tiếp nhận lịch hẹn", incomingPanel);
        subTabs.addTab("Đơn đã nhận", claimedPanel);
        subTabs.addChangeListener(e -> refreshSelectedSubTab());

        add(subTabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        incomingPanel.refreshData();
        claimedPanel.refreshData();
        updateIncomingBadge();
    }

    private void refreshSelectedSubTab() {
        if (subTabs.getSelectedComponent() instanceof Refreshable r) {
            r.refreshData();
        }
    }

    private void updateIncomingBadge() {
        int count = incomingPanel.incomingCount();
        subTabs.setTitleAt(0, count > 0 ? "Tiếp nhận lịch hẹn (" + count + " mới)" : "Tiếp nhận lịch hẹn");
        if (onBadgeCountChanged != null) {
            onBadgeCountChanged.accept(count);
        }
    }
}
