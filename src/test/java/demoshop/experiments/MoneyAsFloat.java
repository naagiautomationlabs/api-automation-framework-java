package demoshop.experiments;

import static io.restassured.common.config.NumberReturnType.BIG_DECIMAL;
import static io.restassured.config.JsonConfig.jsonConfig;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import com.sun.net.httpserver.HttpServer;
import io.restassured.config.RestAssuredConfig;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import org.testng.annotations.Test;

/** What does REST Assured make of the price 2199.48? */
public class MoneyAsFloat {
    @Test(groups = "experiment")
    public void whatIsThePrice() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            byte[] body = "{\"total\": 2199.48, \"big\": 1234567.89}".getBytes();
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
        try {
            Object total = given().when().get(url).path("total");
            Object big = given().when().get(url).path("big");
            System.out.println("default:     " + total.getClass().getSimpleName() + " " + total + ", " + big);
            try {
                given().when().get(url).then().body("total", equalTo(2199.48));
            } catch (AssertionError e) {
                System.out.println(e.getMessage().strip());
            }
            RestAssuredConfig exact = RestAssuredConfig.config().jsonConfig(jsonConfig().numberReturnType(BIG_DECIMAL));
            Object b = given().config(exact).when().get(url).path("big");
            System.out.println("BIG_DECIMAL: " + b.getClass().getSimpleName() + " " + b);
            given().config(exact).when().get(url).then().body("total", equalTo(new BigDecimal("2199.48")));
        } finally {
            server.stop(0);
        }
    }
}
