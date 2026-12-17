package server;

public record StoredValue(String value, long expiresAt) {
    public boolean isExpired(long currentTime) {
        return expiresAt >= 0 && currentTime >= expiresAt;
    }
}