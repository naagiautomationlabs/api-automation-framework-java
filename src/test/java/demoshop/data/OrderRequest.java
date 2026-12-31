package demoshop.data;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** The body of POST /orders. Empty fields are left out, so we can test missing fields. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderRequest(String customerId, List<Item> items) {
    public record Item(String sku, Integer quantity) {}
}
