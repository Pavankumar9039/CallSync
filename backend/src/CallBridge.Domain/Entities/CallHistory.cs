namespace CallBridge.Domain.Entities;

public class CallHistory
{
    public Guid CallId { get; set; }
    public Guid EventId { get; set; }
    public Guid UserId { get; set; }
    public Guid? DeviceId { get; set; }
    public string? CallerNumberE164 { get; set; }
    public byte[]? CallerNumberHash { get; set; }
    public string? CallerName { get; set; }
    public string? NameSource { get; set; }
    public string? SimLabel { get; set; }
    public string Direction { get; set; } = "incoming";
    public Enums.CallStatus Status { get; set; }
    public DateTime EventTime { get; set; }
    public DateTime? AnsweredAt { get; set; }
    public DateTime? EndedAt { get; set; }
    public int? DurationSec { get; set; }
    public long ClientMonotonicSeq { get; set; }
    public string PrivacyFlags { get; set; } = "{}";
    public DateTime ReceivedAt { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
    public Device? Device { get; set; }
}
