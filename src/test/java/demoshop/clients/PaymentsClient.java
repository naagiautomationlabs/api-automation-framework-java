package demoshop.clients;

import static io.restassured.RestAssured.given;

import demoshop.auth.Role;
import demoshop.specs.Specs;
import io.restassured.response.Response;
import java.util.Map;

public class PaymentsClient {
    private final Role role;

    public PaymentsClient(Role role) { this.role = role; }

    public Response pay(String orderId) {
        return given().spec(Specs.as(role))
                .body(Map.of("orderId", orderId, "method", "UPI"))
                .when().post("/payments");
    }

    public Response get(String id) {
        return given().spec(Specs.as(role)).pathParam("id", id)
                .when().get("/payments/{id}");
    }
}
