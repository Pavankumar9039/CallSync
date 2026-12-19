namespace CallBridge.Domain.Entities;

public class AutoResponseHistory
{
    public Guid HistoryId { get; set; }
    public Guid? MessageId { get; set; }
    public Guid CallId { get; set; }
    public string SentToE164 { get; set; } = string.Empty;
    public string RenderedText { get; set; } = string.Empty;
    public string? GatewayMessageId { get; set; }
    public string Status { get; set; } = "queued";
    public DateTime? SentAt { get; set; }
    public DateTime? DeliveredAt { get; set; }
    public string? FailureReason { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public AutoResponseMessage? Message { get; set; }
    public CallHistory Call { get; set; } = null!;
}
