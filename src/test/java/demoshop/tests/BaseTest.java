package demoshop.tests;

import demoshop.auth.Role;
import demoshop.clients.OrdersClient;
import demoshop.config.Config;
import demoshop.data.Order;
import demoshop.localapi.LocalApi;
import io.restassured.response.Response;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeSuite;

public abstract class BaseTest {
    private static final Queue<String> CREATED = new ConcurrentLinkedQueue<>();
    private static LocalApi api;

    @BeforeSuite(alwaysRun = true)
    public void startLocalApi() {
        if (!Config.get("base.url").equals("local")) return;   // a real environment
        LocalApi.Bug bug = LocalApi.Bug.valueOf(System.getProperty("bug", "NONE"));
        api = new LocalApi(bug, Integer.getInteger("delay", 0));
        System.setProperty("base.url", api.url());
        System.setProperty("API_CLIENT_SECRET", api.secret);
    }

    /** Cleans up at the end. A problem here never hides the real failure of a test. */
    @AfterSuite(alwaysRun = true)
    public void cleanUp() {
        for (String id : CREATED) OrdersClient.as(Role.BUYER).delete(id);
        if (api != null) {
            System.out.println("Orders cleaned up: " + CREATED.size()
                    + ", tokens requested: " + api.tokenCalls.get());
            api.close();
        }
    }

    /** Creates an order that a test needs, and remembers it for the clean-up. */
    protected static Order existingOrder(Object body) {
        Response r = OrdersClient.as(Role.BUYER).create(body);
        r.then().statusCode(201);
        return remember(r.as(Order.class));
    }

    protected static Order remember(Order order) {
        CREATED.add(order.id());
        return order;
    }
}
