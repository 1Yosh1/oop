package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;
import java.awt.Point;

/**
 * Concrete Command encapsulating outbound picking & shipping task execution.
 */
public class PickTaskCommand implements TaskCommand {
    private final WarehouseController controller;
    private final Robot robot;
    private final Order order;
    private final Point shelf;
    private final Point dock;

    public PickTaskCommand(WarehouseController controller, Robot robot, Order order, Point shelf, Point dock) {
        this.controller = controller;
        this.robot = robot;
        this.order = order;
        this.shelf = shelf;
        this.dock = dock;
    }

    @Override
    public void execute() {
        controller.pickPackage(robot, order, shelf);
    }

    @Override
    public Point getOrigin() { return shelf; }

    @Override
    public Point getDestination() { return dock; }

    @Override
    public Package.Priority getPriority() {
        return order.getPackage() != null ? order.getPackage().getPriority() : Package.Priority.NORMAL;
    }

    @Override
    public String getDescription() {
        return "PICK & SHIP " + order.getItemDescription() + " -> " + dock;
    }
}
