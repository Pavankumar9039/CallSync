namespace CallBridge.Domain.Entities;

public class Notification
{
    public Guid NotificationId { get; set; }
    public Guid CallId { get; set; }
    public Guid UserId { get; set; }
    public string Channel { get; set; } = "hub";
    public string DeliveryState { get; set; } = "pending";
    public int PublishAttempts { get; set; }
    public DateTime NextAttemptAt { get; set; }
    public DateTime? PublishedAt { get; set; }
    public DateTime? AcknowledgedAt { get; set; }
    public string Payload { get; set; } = "{}";
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public CallHistory Call { get; set; } = null!;
    public User User { get; set; } = null!;
}
