package demoshop.tests;

import static demoshop.data.OrderBuilder.anOrder;
import static org.hamcrest.Matchers.equalTo;

import demoshop.auth.Role;
import demoshop.clients.OrdersClient;
import demoshop.clients.PaymentsClient;
import demoshop.data.Order;
import demoshop.specs.Specs;
import demoshop.support.Wait;
import java.time.Duration;
import org.testng.annotations.Test;

public class PaymentsTest extends BaseTest {
    private final PaymentsClient payments = new PaymentsClient(Role.BUYER);

    @Test(groups = {"smoke", "regression"})
    public void paymentIsFinishedLater() {
        Order order = existingOrder(anOrder().build());
        String id = payments.pay(order.id()).then().spec(Specs.json(202))
                .body("status", equalTo("PENDING")).extract().path("id");

        Wait.until(() -> payments.get(id).path("status"), "PAID"::equals, Duration.ofSeconds(5));

        OrdersClient.as(Role.BUYER).get(order.id()).then()
                .body("status", equalTo("PAID"));
    }

    @Test(groups = "regression")
    public void unknownOrderCannotBePaid() {
        payments.pay("ORD-0").then().spec(Specs.error(422, "UNKNOWN_ORDER"));
    }
}
