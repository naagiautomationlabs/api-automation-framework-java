package demoshop.auth;

/** What a test user may do. Each role gets its own token. */
public enum Role {
    BUYER("orders:read orders:write"),
    VIEWER("orders:read");

    public final String scope;

    Role(String scope) { this.scope = scope; }
}
