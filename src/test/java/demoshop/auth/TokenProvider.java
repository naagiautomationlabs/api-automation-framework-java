package demoshop.auth;

import static io.restassured.RestAssured.given;

import demoshop.config.Config;
import io.restassured.path.json.JsonPath;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/** Gets one OAuth 2.0 token per role and reuses it until shortly before it expires. */
public final class TokenProvider {
    private record Token(String value, Instant renewAt) {}
    private static final Map<Role, Token> TOKENS = new EnumMap<>(Role.class);

    private TokenProvider() {}

    public static synchronized String tokenFor(Role role) {
        Token token = TOKENS.get(role);
        if (token == null || Instant.now().isAfter(token.renewAt())) {
            token = request(role);
            TOKENS.put(role, token);
        }
        return token.value();
    }

    /** Only for the experiments, where the address of the API changes. */
    public static synchronized void forgetAll() { TOKENS.clear(); }

    private static Token request(Role role) {
        JsonPath json = given()
                .baseUri(Config.get("base.url"))
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", Config.get("client.id"))
                .formParam("client_secret", Config.secret("API_CLIENT_SECRET"))
                .formParam("scope", role.scope)
            .when()
                .post("/oauth/token")
            .then()
                .statusCode(200)
                .extract().jsonPath();
        Instant renewAt = Instant.now().plusSeconds(json.getInt("expires_in") - 30);
        return new Token(json.getString("access_token"), renewAt);
    }
}
