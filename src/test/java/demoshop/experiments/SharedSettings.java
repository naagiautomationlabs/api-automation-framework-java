package demoshop.experiments;

import static io.restassured.RestAssured.given;

import demoshop.auth.Role;
import demoshop.auth.TokenProvider;
import demoshop.localapi.LocalApi;
import demoshop.specs.Specs;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.annotations.Test;

/** Two threads, two users. What happens when the login is a static setting? */
public class SharedSettings {
    private static final int REQUESTS = 500;

    @Test(groups = "experiment")
    public void staticSettingsMixTheUsers() throws Exception {
        try (LocalApi api = new LocalApi(LocalApi.Bug.NONE, 0)) {
            System.setProperty("base.url", api.url());
            System.setProperty("API_CLIENT_SECRET", api.secret);
            TokenProvider.forgetAll();
            for (int run = 1; run <= 3; run++) {
                System.out.printf("Run %d: static setting: %d of %d requests failed. Own spec: %d of %d failed.%n", run,
                        failed(SharedSettings::withStaticSetting), 2 * REQUESTS, failed(SharedSettings::withOwnSpec), 2 * REQUESTS);
            }
        } finally {
            RestAssured.reset();
        }
    }

    private interface Call { int status(Role role); }

    private static int withStaticSetting(Role role) {
        RestAssured.requestSpecification = new RequestSpecBuilder().setBaseUri(System.getProperty("base.url"))
                .addHeader("Authorization", "Bearer " + TokenProvider.tokenFor(role)).build();
        return given().contentType("application/json").body("{}").when().post("/orders").statusCode();
    }

    private static int withOwnSpec(Role role) {
        RestAssured.requestSpecification = null;
        return given().spec(Specs.as(role)).body("{}").when().post("/orders").statusCode();
    }

    /** The buyer may write, so an empty order gives 422. The viewer may only read, so it gives 403. */
    private static int failed(Call call) throws InterruptedException {
        AtomicInteger wrong = new AtomicInteger();
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> threads = List.of(worker(call, Role.BUYER, 422, wrong, go), worker(call, Role.VIEWER, 403, wrong, go));
        threads.forEach(Thread::start);
        go.countDown();
        for (Thread t : threads) t.join();
        return wrong.get();
    }

    private static Thread worker(Call call, Role role, int expected, AtomicInteger wrong, CountDownLatch go) {
        return new Thread(() -> {
            try { go.await(); } catch (InterruptedException e) { return; }
            for (int i = 0; i < REQUESTS; i++) if (call.status(role) != expected) wrong.incrementAndGet();
        });
    }
}
