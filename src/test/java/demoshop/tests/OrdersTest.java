package demoshop.tests;

import static demoshop.data.OrderBuilder.anOrder;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.testng.Assert.assertEquals;

import demoshop.auth.Role;
import demoshop.clients.OrdersClient;
import demoshop.data.JsonFile;
import demoshop.data.Order;
import demoshop.data.OrderBuilder;
import demoshop.data.OrderRequest;
import demoshop.specs.Specs;
import io.restassured.response.Response;
import java.util.UUID;
import org.testng.annotations.Test;

public class OrdersTest extends BaseTest {
    private final OrdersClient orders = OrdersClient.as(Role.BUYER);

    @Test(groups = {"smoke", "regression"})
    public void createdOrderIsCorrectAndSaved() {
        OrderRequest request = anOrder().with("CAP-07", 2).build();

        Response response = orders.create(request);

        response.then()
                .spec(Specs.json(201))                                      // 1. status and headers
                .header("Location", startsWith("/orders/"))
                .body(matchesJsonSchemaInClasspath("schemas/order.json"))   // 2. shape and types
                .body("status", equalTo("CREATED"))                         // 3. fields
                .body("customerId", equalTo(request.customerId()));
        Order created = remember(response.as(Order.class));
        assertEquals(created.total(), created.expectedTotal());             // 4. business rule

        Order saved = orders.get(created.id()).then().spec(Specs.json(200))
                .extract().as(Order.class);
        assertEquals(saved, created);                                       // 5. really saved
    }

    @Test(groups = "regression")
    public void orderFromJsonFile() {
        Order order = existingOrder(JsonFile.read("order-two-items.json"));
        assertEquals(order.items().size(), 2);
    }

    @Test(groups = "regression")
    public void cancelledOrderCannotChange() {
        Order order = existingOrder(anOrder().build());
        orders.changeStatus(order.id(), "CANCELLED").then().spec(Specs.json(200))
                .body("status", equalTo("CANCELLED"));
        orders.changeStatus(order.id(), "PAID").then()
                .spec(Specs.error(409, "ORDER_CLOSED"));
        orders.get(order.id()).then().body("status", equalTo("CANCELLED"));
    }

    @Test(groups = "regression")
    public void deletedOrderIsGone() {
        Order order = existingOrder(anOrder().build());
        orders.delete(order.id()).then().statusCode(204);
        orders.get(order.id()).then().spec(Specs.error(404, "ORDER_NOT_FOUND"));
    }

    @Test(groups = "regression")
    public void sameKeyMakesOnlyOneOrder() {
        OrderRequest request = anOrder().build();
        String key = UUID.randomUUID().toString();
        Order first = remember(orders.create(request, key).then().statusCode(201)
                .extract().as(Order.class));
        Order second = orders.create(request, key).then().statusCode(200)
                .extract().as(Order.class);
        assertEquals(second.id(), first.id());
        orders.list(request.customerId(), 1, 20).then().body("totalItems", equalTo(1));
    }

    @Test(groups = "regression")
    public void listIsSplitIntoPages() {
        String customer = OrderBuilder.uniqueCustomer();
        for (int i = 0; i < 5; i++) existingOrder(anOrder().customer(customer).build());
        orders.list(customer, 1, 2).then().spec(Specs.json(200)).body("items", hasSize(2))
                .body("totalItems", equalTo(5));
        orders.list(customer, 3, 2).then().body("items", hasSize(1));
        orders.list(customer, 4, 2).then().body("items", hasSize(0));
    }
}
