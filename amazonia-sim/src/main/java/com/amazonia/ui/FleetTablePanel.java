package com.amazonia.ui;

import com.amazonia.model.Order;
import com.amazonia.model.Robot;
import com.amazonia.model.RobotState;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class FleetTablePanel extends JPanel {
    private JTable table;
    private DefaultTableModel tableModel;

    public FleetTablePanel() {
        setLayout(new BorderLayout());
        setBackground(DarkTheme.BG_DARK);

        String[] columnNames = {"Robot ID", "State", "Task", "Target", "Battery", "Path Len"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setBackground(DarkTheme.BG_PANEL);
        table.setForeground(DarkTheme.TEXT_MUTED);
        table.setGridColor(DarkTheme.GRID_LINE);
        table.getTableHeader().setBackground(DarkTheme.BG_DARK);
        table.getTableHeader().setForeground(DarkTheme.TEXT_HEADER);
        table.getTableHeader().setFont(DarkTheme.FONT_LABEL);
        table.setFont(DarkTheme.FONT_VALUE);
        table.setRowHeight(24);

        // Custom renderer
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                
                // Keep default colors
                c.setForeground(DarkTheme.TEXT_MUTED);
                
                int modelRow = table.convertRowIndexToModel(row);
                String stateStr = (String) tableModel.getValueAt(modelRow, 1);
                
                if (column == 1) { // State color coding
                    if ("IDLE".equals(stateStr)) c.setForeground(DarkTheme.ROBOT_IDLE);
                    else if ("CHARGING".equals(stateStr)) c.setForeground(DarkTheme.ROBOT_CHARGING);
                    else if ("STUCK".equals(stateStr)) c.setForeground(DarkTheme.ROBOT_STUCK);
                    else c.setForeground(DarkTheme.ROBOT_CARRY); // Active states
                } else if (column == 4) { // Battery color coding
                    String battStr = (String) value;
                    try {
                        int batt = Integer.parseInt(battStr.replace("%", "").trim());
                        if (batt > 50) c.setForeground(DarkTheme.ACCENT_GREEN);
                        else if (batt > 20) c.setForeground(new Color(241, 196, 15)); // Yellow
                        else c.setForeground(DarkTheme.ACCENT_RED);
                    } catch (Exception e) {}
                }
                return c;
            }
        });

        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);
        // Sort by state (active first, idle last)
        sorter.setComparator(1, (String s1, String s2) -> {
            boolean idle1 = "IDLE".equals(s1);
            boolean idle2 = "IDLE".equals(s2);
            if (!idle1 && idle2) return -1;
            if (idle1 && !idle2) return 1;
            return s1.compareTo(s2);
        });
        
        // Ensure initial sort
        sorter.setSortKeys(java.util.List.of(new RowSorter.SortKey(1, SortOrder.ASCENDING)));

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(DarkTheme.BG_DARK);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        add(scrollPane, BorderLayout.CENTER);
    }

    public void updateFleet(List<Robot> robots, Map<String, Order> assignments) {
        if (robots == null) return;
        tableModel.setRowCount(0);
        
        for (Robot r : robots) {
            String robotId = r.getId();
            RobotState state = r.getState();
            String stateStr = state.name();
            
            String task = "None";
            Order order = assignments != null ? assignments.get(robotId) : null;
            if (order != null) {
                task = order.getId() + " (" + order.getType().name() + ")";
            }
            
            String target = "-";
            if (r.getTarget() != null) {
                target = "(" + r.getTarget().x + "," + r.getTarget().y + ")";
            }
            
            String battery = String.format("%.0f%%", r.getBatteryLevel());
            String pathLen = String.valueOf(r.getPath().size());
            
            tableModel.addRow(new Object[]{robotId, stateStr, task, target, battery, pathLen});
        }
    }
}
