package demoshop.tests;

import static demoshop.data.OrderBuilder.anOrder;
import static org.hamcrest.Matchers.equalTo;

import demoshop.auth.Role;
import demoshop.clients.OrdersClient;
import demoshop.data.OrderBuilder;
import demoshop.data.OrderRequest;
import demoshop.specs.Specs;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class OrdersNegativeTest extends BaseTest {
    private final OrdersClient orders = OrdersClient.as(Role.BUYER);

    @DataProvider(parallel = true)
    public Object[][] badOrders() {
        return new Object[][] {
            {"no items",        anOrder().noItems(),               "NO_ITEMS",     "items"},
            {"unknown product", anOrder().onlyItem("XXX-99", 1),   "UNKNOWN_SKU",  "sku"},
            {"quantity 0",      anOrder().onlyItem("BAG-01", 0),   "BAD_QUANTITY", "quantity"},
            {"quantity -1",     anOrder().onlyItem("BAG-01", -1),  "BAD_QUANTITY", "quantity"},
            {"quantity 100",    anOrder().onlyItem("BAG-01", 100), "BAD_QUANTITY", "quantity"},
        };
    }

    @Test(groups = "regression", dataProvider = "badOrders")
    public void badOrderIsRefusedAndNotSaved(
            String name, OrderBuilder bad, String code, String field) {
        OrderRequest request = bad.build();
        orders.create(request).then().spec(Specs.error(422, code))
                .body("field", equalTo(field));
        orders.list(request.customerId(), 1, 20).then().body("totalItems", equalTo(0));
    }

    @Test(groups = "regression")
    public void missingCustomer() {
        orders.create(anOrder().customer(null).build()).then()
                .spec(Specs.error(422, "MISSING_FIELD"))
                .body("field", equalTo("customerId"));
    }

    @Test(groups = "regression")
    public void brokenJson() {
        orders.create("{ \"customerId\": ").then()
                .spec(Specs.error(400, "MALFORMED_JSON"));
    }

    @Test(groups = "regression")
    public void unknownOrder() {
        orders.get("ORD-0").then().spec(Specs.error(404, "ORDER_NOT_FOUND"));
    }
}
