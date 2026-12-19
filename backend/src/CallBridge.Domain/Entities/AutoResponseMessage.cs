namespace CallBridge.Domain.Entities;

public class AutoResponseMessage
{
    public Guid MessageId { get; set; }
    public Guid UserId { get; set; }
    public string TemplateText { get; set; } = string.Empty;
    public bool IsActive { get; set; }
    public short Priority { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
}
