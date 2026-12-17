package vn.techcare.ui;

import vn.techcare.catalog.Service;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ServiceSelectPanel extends JPanel {

    public static final Color SELECTED_BG = new Color(0xD6, 0xF1, 0xF8);

    private final List<Service> services;
    private final List<ServiceRow> rows = new ArrayList<>();
    private final JLabel summaryLabel = new JLabel();
    private final JPopupMenu popup = new JPopupMenu();
    private final JScrollPane listScroll;
    private long lastPopupHiddenAt;

    public ServiceSelectPanel(List<Service> services) {
        super(new BorderLayout(8, 0));
        this.services = List.copyOf(services);
        setBackground(UiKit.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiKit.LINE, 1),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        summaryLabel.setFont(UiKit.FONT_BODY);
        add(summaryLabel, BorderLayout.CENTER);

        JLabel arrow = new JLabel("▾");
        arrow.setFont(UiKit.FONT_BOLD);
        arrow.setForeground(UiKit.BLUE);
        add(arrow, BorderLayout.EAST);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(UiKit.SURFACE);

        for (int i = 0; i < this.services.size(); i++) {
            ServiceRow row = new ServiceRow(this.services.get(i), i);
            rows.add(row);
            listPanel.add(row);
        }

        listScroll = new JScrollPane(listPanel);
        listScroll.setBorder(null);
        listScroll.getVerticalScrollBar().setUnitIncrement(16);

        popup.setBorder(BorderFactory.createLineBorder(UiKit.LINE, 1));
        popup.add(listScroll);
        popup.addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {}

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                lastPopupHiddenAt = System.currentTimeMillis();
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
                lastPopupHiddenAt = System.currentTimeMillis();
            }
        });

        MouseAdapter togglePopup = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (System.currentTimeMillis() - lastPopupHiddenAt < 180) {
                    return;
                }
                showPopup();
            }
        };
        addMouseListener(togglePopup);
        summaryLabel.addMouseListener(togglePopup);
        arrow.addMouseListener(togglePopup);

        updateSummary();
    }

    private void showPopup() {
        int width = Math.max(getWidth(), 380);
        int height = Math.min(Math.max(rows.size(), 1) * 34 + 4, 210);
        listScroll.setPreferredSize(new Dimension(width, height));
        popup.pack();
        popup.show(this, 0, getHeight());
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
        repaint();
    }

    public boolean isRowSelected(int index) {
        return rows.get(index).isSelectedState();
    }

    public Color rowBackground(int index) {
        return rows.get(index).getBackground();
    }

    public Font rowTitleFont(int index) {
        return rows.get(index).nameLabel.getFont();
    }

    public String summaryText() {
        return summaryLabel.getText();
    }

    private void updateSummary() {
        List<Service> chosen = rows.stream()
                .filter(ServiceRow::isSelectedState)
                .map(r -> r.service)
                .toList();

        if (chosen.isEmpty()) {
            summaryLabel.setForeground(UiKit.MUTED);
            summaryLabel.setText("-- Chọn dịch vụ --");
            setToolTipText(null);
        } else if (chosen.size() == 1) {
            Service s = chosen.getFirst();
            summaryLabel.setForeground(UiKit.NAVY);
            summaryLabel.setText(s.getName() + " (" + UiKit.formatServicePrice(s.getBasePrice()) + ")");
            setToolTipText(summaryLabel.getText());
        } else {
            String fullNames = chosen.stream().map(Service::getName).collect(Collectors.joining(", "));
            summaryLabel.setForeground(UiKit.NAVY);
            summaryLabel.setText("Đã chọn " + chosen.size() + " dịch vụ: " + fullNames);
            setToolTipText(fullNames);
        }
    }

    private final class ServiceRow extends JPanel {
        private final Service service;
        private final JLabel nameLabel;
        private final JLabel priceLabel;
        private final JCheckBox tickBox;
        private boolean selectedState;
        private boolean syncing;

        private ServiceRow(Service service, int index) {
            super(new BorderLayout(12, 0));
            this.service = service;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            setPreferredSize(new Dimension(380, 34));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            nameLabel = new JLabel(service.getName());
            add(nameLabel, BorderLayout.CENTER);

            JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            rightBox.setOpaque(false);
            priceLabel = new JLabel(UiKit.formatServicePrice(service.getBasePrice()));
            tickBox = new JCheckBox();
            tickBox.setOpaque(false);
            tickBox.setFocusPainted(false);
            tickBox.addActionListener(e -> {
                if (syncing) return;
                // Keep popup open while toggling multiple checkboxes.
                setSelectedState(tickBox.isSelected());
                updateSummary();
                repaint();
            });
            rightBox.add(priceLabel);
            rightBox.add(tickBox);
            add(rightBox, BorderLayout.EAST);

            MouseAdapter rowClick = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    toggleAt(index);
                }
            };
            addMouseListener(rowClick);
            nameLabel.addMouseListener(rowClick);
            priceLabel.addMouseListener(rowClick);

            setSelectedState(false);
        }

        private void setSelectedState(boolean selected) {
            this.selectedState = selected;
            syncing = true;
            try {
                tickBox.setSelected(selected);
                if (selected) {
                    setBackground(SELECTED_BG);
                    nameLabel.setFont(UiKit.FONT_BOLD);
                    nameLabel.setForeground(UiKit.NAVY);
                    priceLabel.setFont(UiKit.FONT_BOLD);
                    priceLabel.setForeground(UiKit.BLUE);
                } else {
                    setBackground(UiKit.SURFACE);
                    nameLabel.setFont(UiKit.FONT_BODY);
                    nameLabel.setForeground(UiKit.NAVY);
                    priceLabel.setFont(UiKit.FONT_BODY);
                    priceLabel.setForeground(UiKit.MUTED);
                }
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.LINE),
                        BorderFactory.createEmptyBorder(5, 10, 5, 8)
                ));
            } finally {
                syncing = false;
            }
        }

        private boolean isSelectedState() {
            return selectedState;
        }
    }
}
