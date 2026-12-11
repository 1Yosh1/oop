package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;
import java.awt.Point;

/**
 * Concrete Command encapsulating inbound stowing task execution.
 */
public class StowTaskCommand implements TaskCommand {
    private final WarehouseController controller;
    private final Robot robot;
    private final Order order;
    private final Point dock;
    private final Point shelf;

    public StowTaskCommand(WarehouseController controller, Robot robot, Order order, Point dock, Point shelf) {
        this.controller = controller;
        this.robot = robot;
        this.order = order;
        this.dock = dock;
        this.shelf = shelf;
    }

    @Override
    public void execute() {
        controller.stowPackage(robot, order, shelf);
    }

    @Override
    public Point getOrigin() { return dock; }

    @Override
    public Point getDestination() { return shelf; }

    @Override
    public Package.Priority getPriority() {
        return order.getPackage() != null ? order.getPackage().getPriority() : Package.Priority.NORMAL;
    }

    @Override
    public String getDescription() {
        return "STOW " + order.getItemDescription() + " -> " + shelf;
    }
}
