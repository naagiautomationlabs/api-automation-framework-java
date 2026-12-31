package demoshop.experiments;

import static demoshop.data.OrderBuilder.anOrder;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

import demoshop.auth.Role;
import demoshop.auth.TokenProvider;
import demoshop.clients.OrdersClient;
import demoshop.data.Order;
import demoshop.data.OrderRequest;
import demoshop.localapi.LocalApi;
import demoshop.localapi.LocalApi.Bug;
import demoshop.specs.Specs;
import io.restassured.response.Response;
import java.util.LinkedHashMap;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Puts one bug at a time into the practice API. Which check finds it? Run: mvn test -Dgroups=experiment */
public class BugMatrix {
    private interface Check { void run(OrderRequest sent, Response answer); }

    @Test(groups = "experiment")
    public void whichCheckFindsWhichBug() {
        Map<String, Check> checks = new LinkedHashMap<>();
        checks.put("status", (s, r) -> r.then().statusCode(201));
        checks.put("spec", (s, r) -> r.then().spec(Specs.json(201)));
        checks.put("schema", (s, r) -> r.then().body(matchesJsonSchemaInClasspath("schemas/order.json")));
        checks.put("fields", (s, r) -> r.then().body("status", equalTo("CREATED")).body("customerId", equalTo(s.customerId())));
        checks.put("rule", (s, r) -> { Order o = r.as(Order.class); Assert.assertEquals(o.total(), o.expectedTotal()); });
        checks.put("read back", (s, r) -> OrdersClient.as(Role.BUYER).get(r.path("id")).then().statusCode(200));

        StringBuilder out = new StringBuilder(String.format("%-20s", "BUG"));
        checks.keySet().forEach(c -> out.append(String.format("%-11s", c)));
        for (Bug bug : Bug.values()) {
            try (LocalApi api = new LocalApi(bug, 0)) {
                System.setProperty("base.url", api.url());
                System.setProperty("API_CLIENT_SECRET", api.secret);
                TokenProvider.forgetAll();
                OrderRequest sent = anOrder().with("CAP-07", 2).build();
                Response answer = OrdersClient.as(Role.BUYER).create(sent);
                out.append(String.format("%n%-20s", bug));
                checks.forEach((name, check) -> out.append(String.format("%-11s", finds(check, sent, answer) ? "FOUND" : "-")));
            }
        }
        System.out.println(out);
    }

    private static boolean finds(Check check, OrderRequest sent, Response answer) {
        try { check.run(sent, answer); return false; } catch (AssertionError | RuntimeException e) { return true; }
    }
}
