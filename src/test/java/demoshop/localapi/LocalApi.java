package demoshop.localapi;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** A small practice API for a made-up shop. It keeps everything in memory. It is not part of the framework. */
public class LocalApi implements AutoCloseable {
    /** Bugs that you can switch on, to see which check finds them. */
    public enum Bug { NONE, WRONG_TOTAL, NOT_SAVED, TOTAL_AS_TEXT, MISSING_ID, WRONG_CONTENT_TYPE }

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Map<String, BigDecimal> PRICES = Map.of(
            "BAG-01", new BigDecimal("1499.50"), "CAP-07", new BigDecimal("349.99"), "MUG-03", new BigDecimal("249.00"));

    private record Reply(int status, Object body, Map<String, String> headers) {
        Reply(int status, Object body) { this(status, body, Map.of()); }
    }

    /** Your environment variable if it is set. If not, a new secret for each run. */
    public final String secret = Optional.ofNullable(System.getenv("API_CLIENT_SECRET"))
            .filter(s -> !s.isBlank()).orElse(UUID.randomUUID().toString());
    public final AtomicInteger tokenCalls = new AtomicInteger();
    public final List<String> ordersSentBy = java.util.Collections.synchronizedList(new ArrayList<>());
    private final Map<String, String> scopes = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> orders = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> users = new ConcurrentHashMap<>();
    private final Map<String, Object[]> payments = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> replies = new ConcurrentHashMap<>();
    private final AtomicInteger ids = new AtomicInteger(1000);
    private final HttpServer server;
    private final Bug bug;
    private final int delayMs;

    public LocalApi(Bug bug, int delayMs) {
        this.bug = bug;
        this.delayMs = delayMs;
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newCachedThreadPool(r -> { Thread t = new Thread(r); t.setDaemon(true); return t; }));
        server.start();
    }

    public String url() { return "http://127.0.0.1:" + server.getAddress().getPort(); }

    @Override public void close() { server.stop(0); }

    private void handle(HttpExchange ex) throws IOException {
        Reply reply;
        try {
            if (delayMs > 0) Thread.sleep(delayMs);
            reply = route(ex, new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        } catch (JsonProcessingException e) {
            reply = error(400, "MALFORMED_JSON", "The body is not valid JSON", null);
        } catch (Exception e) {
            reply = error(500, "INTERNAL", String.valueOf(e), null);
        }
        ex.getResponseHeaders().set("X-Request-Id", UUID.randomUUID().toString());
        reply.headers().forEach((k, v) -> ex.getResponseHeaders().set(k, v));
        if (reply.body() == null) {
            ex.sendResponseHeaders(reply.status(), -1);
        } else {
            boolean text = bug == Bug.WRONG_CONTENT_TYPE && ex.getRequestURI().getPath().startsWith("/orders");
            ex.getResponseHeaders().set("Content-Type", text ? "text/plain" : "application/json");
            byte[] out = JSON.writeValueAsBytes(reply.body());
            ex.sendResponseHeaders(reply.status(), out.length);
            ex.getResponseBody().write(out);
        }
        ex.close();
    }

    private Reply route(HttpExchange ex, String body) throws IOException {
        String method = ex.getRequestMethod();
        String[] path = ex.getRequestURI().getPath().split("/");
        String area = path.length > 1 ? path[1] : "";
        String id = path.length > 2 ? path[2] : null;
        if (area.equals("oauth")) return token(form(body));

        String auth = ex.getRequestHeaders().getFirst("Authorization");
        String token = auth == null ? "" : auth.replace("Bearer ", "");
        String scope = scopes.get(token);
        if (scope == null) return new Reply(401, Map.of("code", "UNAUTHORIZED", "message", "Token is missing or not valid"), Map.of("WWW-Authenticate", "Bearer"));
        if (!method.equals("GET") && !scope.contains("orders:write")) return error(403, "FORBIDDEN", "This token may only read", null);

        return switch (area) {
            case "orders" -> orders(method, id, body, ex, token);
            case "users" -> users(method, id, body);
            case "payments" -> payments(method, id, body);
            default -> error(404, "NOT_FOUND", "No such address", null);
        };
    }

    private Reply token(Map<String, String> f) {
        tokenCalls.incrementAndGet();
        if (!secret.equals(f.get("client_secret"))) return new Reply(401, Map.of("error", "invalid_client"));
        String token = "demo-" + UUID.randomUUID();
        scopes.put(token, f.getOrDefault("scope", ""));
        return new Reply(200, Map.of("access_token", token, "token_type", "Bearer", "expires_in", 3600));
    }

    private Reply orders(String method, String id, String body, HttpExchange ex, String token) throws IOException {
        if (method.equals("POST")) {
            JsonNode in = JSON.readTree(body);
            if (!in.path("customerId").isTextual()) return error(422, "MISSING_FIELD", "customerId is required", "customerId");
            if (!in.path("items").isArray() || in.path("items").isEmpty()) return error(422, "NO_ITEMS", "An order needs at least one item", "items");
            List<Map<String, Object>> lines = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            for (JsonNode item : in.path("items")) {
                BigDecimal price = PRICES.get(item.path("sku").asText());
                int quantity = item.path("quantity").asInt(0);
                if (price == null) return error(422, "UNKNOWN_SKU", "This product does not exist", "sku");
                if (quantity < 1 || quantity > 99) return error(422, "BAD_QUANTITY", "Quantity must be 1 to 99", "quantity");
                lines.add(Map.of("sku", item.path("sku").asText(), "quantity", quantity, "unitPrice", price));
                total = total.add(price.multiply(BigDecimal.valueOf(quantity)));
            }
            String key = ex.getRequestHeaders().getFirst("Idempotency-Key");
            synchronized (this) {
                if (key != null && replies.containsKey(key)) return new Reply(200, replies.get(key));
                Map<String, Object> order = new LinkedHashMap<>();
                String newId = "ORD-" + ids.incrementAndGet();
                order.put("id", newId);
                order.put("status", "CREATED");
                order.put("customerId", in.path("customerId").asText());
                order.put("items", lines);
                order.put("total", bug == Bug.WRONG_TOTAL ? (Object) PRICES.get(lines.get(0).get("sku")) : bug == Bug.TOTAL_AS_TEXT ? total.toPlainString() : total);
                order.put("currency", "INR");
                if (bug != Bug.NOT_SAVED) orders.put(newId, new LinkedHashMap<>(order));
                if (key != null) replies.put(key, order);
                ordersSentBy.add(token + " " + order.get("customerId"));
                if (bug == Bug.MISSING_ID) order.remove("id");
                return new Reply(201, order, Map.of("Location", "/orders/" + newId));
            }
        }
        if (id == null) {
            Map<String, String> q = form(ex.getRequestURI().getRawQuery());
            int page = Integer.parseInt(q.getOrDefault("page", "1")), size = Integer.parseInt(q.getOrDefault("size", "20"));
            List<Map<String, Object>> all = orders.values().stream()
                    .filter(o -> q.get("customerId") == null || q.get("customerId").equals(o.get("customerId")))
                    .sorted(java.util.Comparator.comparing(o -> o.get("id").toString())).toList();
            List<Map<String, Object>> part = all.stream().skip((long) (page - 1) * size).limit(size).toList();
            return new Reply(200, Map.of("items", part, "page", page, "size", size, "totalItems", all.size()));
        }
        Map<String, Object> order = orders.get(id);
        if (order == null) return error(404, "ORDER_NOT_FOUND", "No order with this id", null);
        if (method.equals("DELETE")) { orders.remove(id); return new Reply(204, null); }
        if (method.equals("PATCH")) {
            if ("CANCELLED".equals(order.get("status"))) return error(409, "ORDER_CLOSED", "A cancelled order cannot change", "status");
            order.put("status", JSON.readTree(body).path("status").asText());
        }
        return new Reply(200, order);
    }

    private Reply users(String method, String id, String body) throws IOException {
        if (method.equals("GET")) return users.containsKey(id) ? new Reply(200, users.get(id)) : error(404, "USER_NOT_FOUND", "No user with this id", null);
        JsonNode in = JSON.readTree(body);
        String email = in.path("email").asText();
        if (!email.contains("@")) return error(422, "BAD_EMAIL", "The email is not valid", "email");
        boolean taken = users.values().stream().anyMatch(u -> u.get("email").equals(email) && !u.get("id").equals(id));
        if (taken) return error(409, "EMAIL_TAKEN", "This email is already used", "email");
        String userId = method.equals("POST") ? "USR-" + ids.incrementAndGet() : id;
        users.put(userId, Map.of("id", userId, "name", in.path("name").asText(), "email", email));
        return new Reply(method.equals("POST") ? 201 : 200, users.get(userId));
    }

    private Reply payments(String method, String id, String body) throws IOException {
        if (method.equals("POST")) {
            String orderId = JSON.readTree(body).path("orderId").asText();
            if (!orders.containsKey(orderId)) return error(422, "UNKNOWN_ORDER", "No order with this id", "orderId");
            String payId = "PAY-" + ids.incrementAndGet();
            payments.put(payId, new Object[] {orderId, System.currentTimeMillis() + 600});
            return new Reply(202, Map.of("id", payId, "orderId", orderId, "status", "PENDING"));
        }
        Object[] p = payments.get(id);
        if (p == null) return error(404, "PAYMENT_NOT_FOUND", "No payment with this id", null);
        boolean paid = System.currentTimeMillis() > (long) p[1];
        if (paid) orders.computeIfPresent((String) p[0], (k, o) -> { o.put("status", "PAID"); return o; });
        return new Reply(200, Map.of("id", id, "orderId", p[0], "status", paid ? "PAID" : "PENDING"));
    }

    private static Reply error(int status, String code, String message, String field) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("message", message);
        if (field != null) body.put("field", field);
        return new Reply(status, body);
    }

    private static Map<String, String> form(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        if (text != null) for (String pair : text.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) out.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return out;
    }
}
