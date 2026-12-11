package com.warehouse.io;

import com.warehouse.model.*;
import com.warehouse.model.Package;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.*;

public class OrderLoader {
    
    public static List<Order> loadOrders(String filename) {
        List<Order> list = new ArrayList<>();
        try {
            ObjectMapper mapper = new ObjectMapper();
            InputStream is = OrderLoader.class.getResourceAsStream(filename);
            if (is == null) return list;

            JsonNode root = mapper.readTree(is);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    // 1. Extract Data
                    String id = node.get("id").asText();
                    String customer = node.get("customer").asText();
                    String address = node.get("address").asText();
                    String item = node.get("item").asText();
                    String typeStr = node.get("type").asText();
                    String prioStr = node.get("priority").asText();
                    double weight = node.get("weight").asDouble();

                    // 2. Build Objects
                    Package.Priority priority = Package.Priority.valueOf(prioStr);
                    Package pkg = new Package(weight, priority);
                    Order.Type type = Order.Type.valueOf(typeStr);

                    // 3. Create Order (Location is null for now, Controller assigns it)
                    Order order = new Order(id, customer, address, item, pkg, type);
                    list.add(order);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}