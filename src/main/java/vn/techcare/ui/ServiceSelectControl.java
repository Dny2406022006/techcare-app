package vn.techcare.ui;

import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import vn.techcare.catalog.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ServiceSelectControl extends HBox {

    private final List<Service> services;
    private final List<ServiceRow> rows = new ArrayList<>();
    private final Label summaryLabel = new Label();
    private final Popup popup = new Popup();
    private final VBox listPanel = new VBox();
    private final ScrollPane listScroll = new ScrollPane(listPanel);

    public ServiceSelectControl(List<Service> services) {
        super(8);
        this.services = List.copyOf(services);
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("service-dropdown");

        summaryLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(summaryLabel, Priority.ALWAYS);

        Label arrow = new Label("▾");
        arrow.getStyleClass().add("notice-label");
        getChildren().addAll(summaryLabel, arrow);

        for (int i = 0; i < this.services.size(); i++) {
            ServiceRow row = new ServiceRow(this.services.get(i), i);
            rows.add(row);
            listPanel.getChildren().add(row);
        }

        listScroll.setFitToWidth(true);
        listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.getStyleClass().add("service-popup");

        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        popup.getContent().add(listScroll);

        setOnMouseClicked(e -> togglePopup());
        updateSummary();
    }

    private void togglePopup() {
        if (popup.isShowing()) {
            popup.hide();
            return;
        }
        if (getScene() == null || getScene().getWindow() == null) {
            return;
        }
        double width = Math.max(getWidth(), 380);
        double height = Math.min(Math.max(rows.size(), 1) * 35 + 4, 210);
        listScroll.setPrefSize(width, height);
        Bounds screenBounds = localToScreen(getBoundsInLocal());
        if (screenBounds != null) {
            popup.show(getScene().getWindow(), screenBounds.getMinX(), screenBounds.getMaxY());
        }
    }

    public void setSelectedServiceIds(Collection<Long> serviceIds) {
        Set<Long> targets = serviceIds == null ? Set.of() : new HashSet<>(serviceIds);
        for (ServiceRow row : rows) {
            row.setSelectedState(targets.contains(row.service.getId()));
        }
        updateSummary();
    }

    public List<Long> getSelectedServiceIds() {
        return rows.stream()
                .filter(ServiceRow::isSelectedState)
                .map(r -> r.service.getId())
                .toList();
    }

    public void toggleAt(int index) {
        if (index < 0 || index >= rows.size()) {
            throw new IndexOutOfBoundsException("Index ngoài phạm vi dịch vụ: " + index);
        }
        ServiceRow row = rows.get(index);
        row.setSelectedState(!row.isSelectedState());
        updateSummary();
    }

    public boolean isRowSelected(int index) {
        return rows.get(index).isSelectedState();
    }

    public boolean rowHasSelectedStyle(int index) {
        return rows.get(index).getStyleClass().contains("service-row-selected");
    }

    public String summaryText() {
        return summaryLabel.getText();
    }

    private void updateSummary() {
        List<Service> chosen = rows.stream()
                .filter(ServiceRow::isSelectedState)
                .map(r -> r.service)
                .toList();

        summaryLabel.getStyleClass().remove("muted-label");
        if (chosen.isEmpty()) {
            summaryLabel.getStyleClass().add("muted-label");
            summaryLabel.setText("-- Chọn dịch vụ --");
            Tooltip.uninstall(this, null);
        } else if (chosen.size() == 1) {
            Service s = chosen.getFirst();
            summaryLabel.setText(s.getName() + " (" + UiKit.formatServicePrice(s.getBasePrice()) + ")");
            Tooltip.install(this, new Tooltip(summaryLabel.getText()));
        } else {
            String fullNames = chosen.stream().map(Service::getName).collect(Collectors.joining(", "));
            summaryLabel.setText("Đã chọn " + chosen.size() + " dịch vụ: " + fullNames);
            Tooltip.install(this, new Tooltip(fullNames));
        }
    }

    private final class ServiceRow extends HBox {
        private final Service service;
        private final Label nameLabel;
        private final Label priceLabel;
        private final CheckBox tickBox;
        private boolean selectedState;
        private boolean syncing;

        private ServiceRow(Service service, int index) {
            super(10);
            this.service = service;
            setAlignment(Pos.CENTER_LEFT);
            setMinHeight(34);

            nameLabel = new Label(service.getName());
            nameLabel.getStyleClass().add("service-row-name");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            priceLabel = new Label(UiKit.formatServicePrice(service.getBasePrice()));
            priceLabel.getStyleClass().add("service-row-price");

            tickBox = new CheckBox();
            tickBox.setOnMouseClicked(javafx.event.Event::consume);
            tickBox.setOnAction(e -> {
                if (syncing) return;
                setSelectedState(tickBox.isSelected());
                updateSummary();
            });

            getChildren().addAll(nameLabel, spacer, priceLabel, tickBox);
            setOnMouseClicked(e -> toggleAt(index));

            setSelectedState(false);
        }

        private void setSelectedState(boolean selected) {
            this.selectedState = selected;
            syncing = true;
            try {
                tickBox.setSelected(selected);
                getStyleClass().removeAll("service-row", "service-row-selected");
                getStyleClass().add(selected ? "service-row-selected" : "service-row");
                priceLabel.getStyleClass().remove("muted-label");
                if (!selected) {
                    priceLabel.getStyleClass().add("muted-label");
                }
            } finally {
                syncing = false;
            }
        }

        private boolean isSelectedState() {
            return selectedState;
        }
    }
}
