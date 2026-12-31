package demoshop.support;

import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.http.Header;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import java.util.Set;

/** Adds each request and response to the report. Secrets and personal data are masked first. */
public class SafeLog implements Filter {
    private static final Set<String> HEADERS =
            Set.of("authorization", "cookie", "set-cookie", "x-api-key");
    private static final String FIELDS =
            "(?i)(\"(?:access_token|client_secret|password|email|phone|cardNumber)\""
            + "\\s*:\\s*)\"[^\"]*\"";

    @Override
    public Response filter(FilterableRequestSpecification req,
            FilterableResponseSpecification res, FilterContext ctx) {
        Response response = ctx.next(req, res);
        StringBuilder log = new StringBuilder(req.getMethod() + " " + req.getURI() + "\n");
        for (Header h : req.getHeaders()) log.append(header(h));
        Object body = req.getBody();
        if (body != null) log.append("\n").append(mask(body.toString())).append("\n");
        log.append("\n" + response.getStatusLine() + " in " + response.getTime() + " ms\n");
        for (Header h : response.getHeaders()) log.append(header(h));
        log.append("\n").append(mask(response.asPrettyString()));
        String name = req.getMethod() + " " + req.getUserDefinedPath();
        Allure.attachment(name, "text/plain", log.toString());
        return response;
    }

    private static String header(Header h) {
        boolean secret = HEADERS.contains(h.getName().toLowerCase());
        return h.getName() + ": " + (secret ? "***" : h.getValue()) + "\n";
    }

    public static String mask(String body) {
        return body.replaceAll(FIELDS, "$1\"***\"");
    }
}
