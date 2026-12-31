package demoshop.tests;

import static demoshop.data.OrderBuilder.anOrder;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import demoshop.auth.Role;
import demoshop.clients.OrdersClient;
import demoshop.config.Config;
import demoshop.data.OrderRequest;
import demoshop.specs.Specs;
import org.testng.annotations.Test;

public class AuthenticationTest extends BaseTest {

    @Test(groups = {"smoke", "regression"})
    public void noTokenIsRefused() {
        new OrdersClient(Specs::anonymous).get("ORD-1").then()
                .spec(Specs.error(401, "UNAUTHORIZED"))
                        .header("WWW-Authenticate", equalTo("Bearer"));
    }

    @Test(groups = "regression")
    public void wrongTokenIsRefused() {
        OrdersClient stranger = new OrdersClient(
                () -> Specs.anonymous()
                        .header("Authorization", "Bearer not-a-real-token"));
        stranger.get("ORD-1").then().spec(Specs.error(401, "UNAUTHORIZED"));
    }

    @Test(groups = "regression")
    public void viewerCannotCreate() {
        OrderRequest request = anOrder().build();
        OrdersClient.as(Role.VIEWER).create(request).then()
                .spec(Specs.error(403, "FORBIDDEN"));
        OrdersClient.as(Role.BUYER).list(request.customerId(), 1, 20).then()
                .body("totalItems", equalTo(0));
    }

    @Test(groups = "regression")
    public void wrongSecretGetsNoToken() {
        given().baseUri(Config.get("base.url"))
                .formParam("grant_type", "client_credentials").formParam("client_secret", "wrong")
                .when().post("/oauth/token")
                .then().statusCode(401).body("error", equalTo("invalid_client"));
    }
}
