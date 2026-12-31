package demoshop.clients;

import static io.restassured.RestAssured.given;

import demoshop.auth.Role;
import demoshop.specs.Specs;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import java.util.function.Supplier;

/** Sends order requests. It checks nothing. Each request gets a new spec. */
public class OrdersClient {
    private final Supplier<RequestSpecification> spec;

    public OrdersClient(Supplier<RequestSpecification> spec) { this.spec = spec; }

    public static OrdersClient as(Role role) { return new OrdersClient(() -> Specs.as(role)); }

    public Response create(Object body) {
        return given().spec(spec.get()).body(body).when().post("/orders");
    }

    public Response create(Object body, String idempotencyKey) {
        return given().spec(spec.get()).header("Idempotency-Key", idempotencyKey)
                .body(body).when().post("/orders");
    }

    public Response get(String id) {
        return given().spec(spec.get()).pathParam("id", id).when().get("/orders/{id}");
    }

    public Response list(String customerId, int page, int size) {
        return given().spec(spec.get())
                .queryParam("customerId", customerId).queryParam("page", page)
                        .queryParam("size", size)
                .when().get("/orders");
    }

    public Response changeStatus(String id, String status) {
        return given().spec(spec.get()).pathParam("id", id).body(Map.of("status", status))
                .when().patch("/orders/{id}");
    }

    public Response delete(String id) {
        return given().spec(spec.get()).pathParam("id", id).when().delete("/orders/{id}");
    }
}
