package demoshop.data;

import demoshop.data.OrderRequest.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Starts with a valid order. A test changes only what it is about. */
public class OrderBuilder {
    private String customerId = uniqueCustomer();
    private List<Item> items = new ArrayList<>(List.of(new Item("BAG-01", 1)));

    public static OrderBuilder anOrder() { return new OrderBuilder(); }

    /** Never the same twice, also in parallel runs and on two machines. */
    public static String uniqueCustomer() { return "CUST-" + UUID.randomUUID(); }

    public OrderBuilder customer(String id) { this.customerId = id; return this; }

    public OrderBuilder with(String sku, int quantity) {
        items.add(new Item(sku, quantity));
        return this;
    }

    public OrderBuilder onlyItem(String sku, int quantity) {
        items.clear();
        return with(sku, quantity);
    }

    public OrderBuilder noItems() { items.clear(); return this; }

    public OrderRequest build() { return new OrderRequest(customerId, List.copyOf(items)); }
}
