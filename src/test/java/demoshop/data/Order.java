package demoshop.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

/** An order as the API returns it. Money is BigDecimal, never float. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Order(String id, String status, String customerId, List<Line> items,
        BigDecimal total, String currency) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Line(String sku, int quantity, BigDecimal unitPrice) {}

    /** The business rule: total = price x quantity of all lines. */
    public BigDecimal expectedTotal() {
        return items.stream()
                .map(l -> l.unitPrice().multiply(BigDecimal.valueOf(l.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
