package demoshop.clients;

import static io.restassured.RestAssured.given;

import demoshop.auth.Role;
import demoshop.specs.Specs;
import io.restassured.response.Response;
import java.util.Map;

public class UsersClient {
    private final Role role;

    public UsersClient(Role role) { this.role = role; }

    public Response create(String name, String email) {
        return given().spec(Specs.as(role)).body(Map.of("name", name, "email", email))
                .when().post("/users");
    }

    public Response replace(String id, String name, String email) {
        return given().spec(Specs.as(role)).pathParam("id", id)
                .body(Map.of("name", name, "email", email)).when().put("/users/{id}");
    }

    public Response get(String id) {
        return given().spec(Specs.as(role)).pathParam("id", id).when().get("/users/{id}");
    }
}
