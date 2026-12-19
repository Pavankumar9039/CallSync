namespace CallBridge.Domain.Entities;

public class UserSetting
{
    public Guid UserId { get; set; }
    public bool PrivacyMode { get; set; }
    public bool ContactMatchingEnabled { get; set; }
    public bool NotifyOutsideWorkingHours { get; set; }
    public bool EmailDigestEnabled { get; set; }
    public int DigestAfterMinutes { get; set; }
    public bool SmsAutoReplyEnabled { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
}
