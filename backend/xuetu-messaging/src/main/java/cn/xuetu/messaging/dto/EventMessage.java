package cn.xuetu.messaging.dto;

/** Small durable envelope; the consumer reloads the business data from MySQL. */
public record EventMessage(long eventId, long aggregateId) {
    public String encode() {
        return eventId + ":" + aggregateId;
    }

    public static EventMessage decode(String text) {
        String[] parts = text.split(":", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid event envelope");
        }
        return new EventMessage(Long.parseLong(parts[0]), Long.parseLong(parts[1]));
    }
}
