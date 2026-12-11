package com.warehouse.ui;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class FleetTablePanel extends JPanel {
    private final JTable table;
    private final DefaultTableModel tableModel;

    public FleetTablePanel() {
        setLayout(new BorderLayout());
        setBackground(DarkTheme.BG_DARK);

        String[] columnNames = {"Robot ID", "Type", "State", "Task", "Target", "Battery", "Path Len"};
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

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setForeground(DarkTheme.TEXT_MUTED);

                int modelRow = table.convertRowIndexToModel(row);
                String typeStr = (String) tableModel.getValueAt(modelRow, 1);
                String stateStr = (String) tableModel.getValueAt(modelRow, 2);

                if (column == 1) {
                    if ("FAST".equals(typeStr)) c.setForeground(new Color(26, 188, 156));
                    else if ("HEAVY".equals(typeStr)) c.setForeground(new Color(243, 156, 18));
                    else c.setForeground(DarkTheme.TEXT_HEADER);
                } else if (column == 2) {
                    if ("IDLE".equals(stateStr)) c.setForeground(DarkTheme.ROBOT_IDLE);
                    else if ("CHARGING".equals(stateStr)) c.setForeground(DarkTheme.ROBOT_CHARGING);
                    else if ("STUCK".equals(stateStr)) c.setForeground(DarkTheme.ROBOT_STUCK);
                    else if ("RECEIVING".equals(stateStr) || "PICKING".equals(stateStr)) c.setForeground(new Color(52, 211, 235));
                    else c.setForeground(DarkTheme.ROBOT_CARRY);
                } else if (column == 5) {
                    String battStr = String.valueOf(value);
                    try {
                        int batt = Integer.parseInt(battStr.replace("%", "").trim());
                        if (batt > 50) c.setForeground(DarkTheme.ACCENT_GREEN);
                        else if (batt > 20) c.setForeground(new Color(241, 196, 15));
                        else c.setForeground(DarkTheme.ACCENT_RED);
                    } catch (Exception ignored) {}
                }
                return c;
            }
        });

        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);
        sorter.setComparator(2, (String s1, String s2) -> {
            boolean idle1 = "IDLE".equals(s1);
            boolean idle2 = "IDLE".equals(s2);
            if (!idle1 && idle2) return -1;
            if (idle1 && !idle2) return 1;
            return s1.compareTo(s2);
        });
        sorter.setSortKeys(List.of(new RowSorter.SortKey(2, SortOrder.ASCENDING)));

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
            String typeStr = r.getTypeLabel();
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

            tableModel.addRow(new Object[]{robotId, typeStr, stateStr, task, target, battery, pathLen});
        }
    }
}
