package demoshop.specs;

import static io.restassured.config.JsonConfig.jsonConfig;
import static io.restassured.common.config.NumberReturnType.BIG_DECIMAL;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import demoshop.auth.Role;
import demoshop.auth.TokenProvider;
import demoshop.config.Config;
import demoshop.support.SafeLog;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

/** The settings that every request and every response share. */
public final class Specs {
    private Specs() {}

    /** Base URI, JSON, safe logging. No login. */
    public static RequestSpecification anonymous() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.get("base.url"))
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setConfig(RestAssuredConfig.config()
                        .jsonConfig(jsonConfig().numberReturnType(BIG_DECIMAL)))
                .addFilter(new SafeLog())
                .build();
    }

    /** The same, plus the token of this role. */
    public static RequestSpecification as(Role role) {
        return new RequestSpecBuilder()
                .addRequestSpecification(anonymous())
                .addHeader("Authorization", "Bearer " + TokenProvider.tokenFor(role))
                .build();
    }

    /** Checks that are the same for every JSON answer. */
    public static ResponseSpecification json(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectHeader("X-Request-Id", not(emptyOrNullString()))
                .expectResponseTime(lessThan(5000L))
                .build();
    }

    /** Every error of this API has the same shape. */
    public static ResponseSpecification error(int status, String code) {
        return new ResponseSpecBuilder()
                .addResponseSpecification(json(status))
                .expectBody("code", equalTo(code))
                .expectBody("message", notNullValue())
                .build();
    }
}
