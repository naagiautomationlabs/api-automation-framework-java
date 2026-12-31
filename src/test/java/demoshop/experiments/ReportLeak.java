package demoshop.experiments;

import static io.restassured.RestAssured.given;

import demoshop.auth.Role;
import demoshop.auth.TokenProvider;
import demoshop.localapi.LocalApi;
import demoshop.support.SafeLog;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import java.util.Map;
import org.testng.annotations.Test;

/** Sends one request with a login and an email. Look into target/allure-results: what can everybody read? */
public class ReportLeak {
    @Test(groups = "leak")
    public void plainAllureFilter() { send(new AllureRestAssured(), RestAssuredConfig.config()); }

    @Test(groups = "leak")
    public void allureFilterWithHiddenHeaders() {
        send(new AllureRestAssured(), RestAssuredConfig.config().logConfig(LogConfig.logConfig().blacklistDefaultSensitiveHeaders()));
    }

    @Test(groups = "leak")
    public void ourSafeLog() { send(new SafeLog(), RestAssuredConfig.config()); }

    private static void send(io.restassured.filter.Filter filter, RestAssuredConfig config) {
        try (LocalApi api = new LocalApi(LocalApi.Bug.NONE, 0)) {
            System.setProperty("base.url", api.url());
            System.setProperty("API_CLIENT_SECRET", api.secret);
            TokenProvider.forgetAll();
            given().config(config).filter(filter).baseUri(api.url()).contentType("application/json")
                    .header("Authorization", "Bearer " + TokenProvider.tokenFor(Role.BUYER))
                    .body(Map.of("name", "Asha", "email", "asha@example.com"))
                    .when().post("/users").then().statusCode(201);
        }
    }
}
