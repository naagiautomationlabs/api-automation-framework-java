package demoshop.tests;

import static org.hamcrest.Matchers.equalTo;

import demoshop.auth.Role;
import demoshop.clients.UsersClient;
import demoshop.specs.Specs;
import java.util.UUID;
import org.testng.annotations.Test;

public class UsersTest extends BaseTest {
    private final UsersClient users = new UsersClient(Role.BUYER);

    private static String uniqueEmail() { return "user-" + UUID.randomUUID() + "@example.com"; }

    @Test(groups = {"smoke", "regression"})
    public void createdUserCanBeRead() {
        String email = uniqueEmail();
        String id = users.create("Asha", email).then().spec(Specs.json(201))
                .extract().path("id");
        users.get(id).then().spec(Specs.json(200)).body("name", equalTo("Asha"))
                .body("email", equalTo(email));
    }

    @Test(groups = "regression")
    public void putReplacesTheUser() {
        String email = uniqueEmail();
        String id = users.create("Asha", email).then().statusCode(201)
                .extract().path("id");
        users.replace(id, "Asha R", email).then().spec(Specs.json(200));
        users.get(id).then().body("name", equalTo("Asha R"));
    }

    @Test(groups = "regression")
    public void sameEmailTwiceIsRefused() {
        String email = uniqueEmail();
        users.create("Asha", email).then().statusCode(201);
        users.create("Ravi", email).then().spec(Specs.error(409, "EMAIL_TAKEN"));
    }

    @Test(groups = "regression")
    public void badEmailIsRefused() {
        users.create("Asha", "no-at-sign").then().spec(Specs.error(422, "BAD_EMAIL"));
    }
}
