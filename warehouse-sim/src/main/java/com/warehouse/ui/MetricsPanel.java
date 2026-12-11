package com.warehouse.ui;

import com.warehouse.simulation.MetricsCollector.WarehouseEvent;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MetricsPanel extends JPanel {
    private final DefaultTableModel tableModel;
    private final JTable table;

    public MetricsPanel() {
        setLayout(new BorderLayout());
        setBackground(DarkTheme.BG_DARK);

        String[] columns = {"Tick", "Type", "Order ID", "Item", "Weight", "Location", "Robot"};
        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        
        // Style the table
        table.setBackground(DarkTheme.BG_PANEL);
        table.setForeground(DarkTheme.TEXT_HEADER);
        table.setGridColor(DarkTheme.GRID_LINE);
        table.getTableHeader().setBackground(DarkTheme.BG_DARK);
        table.getTableHeader().setForeground(DarkTheme.TEXT_MUTED);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setRowHeight(20);
        
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(DarkTheme.BG_DARK);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        
        add(scrollPane, BorderLayout.CENTER);
    }

    public void updateTable(List<WarehouseEvent> events) {
        int currentRows = tableModel.getRowCount();
        if (events.size() < currentRows) {
            tableModel.setRowCount(0);
            currentRows = 0;
        }

        for (int i = currentRows; i < events.size(); i++) {
            WarehouseEvent e = events.get(i);
            Object[] row = {
                e.tick(),
                e.type(),
                e.orderId(),
                e.itemDesc(),
                String.format("%.2f", e.weight()),
                e.location() != null ? (e.location().x + "," + e.location().y) : "N/A",
                e.robotId()
            };
            tableModel.addRow(row);
        }
        
        if (table.getRowCount() > 0) {
            table.scrollRectToVisible(table.getCellRect(table.getRowCount() - 1, 0, true));
        }
    }
}