namespace CallBridge.Domain.Entities;

public class User
{
    public Guid UserId { get; set; }
    public string Email { get; set; } = string.Empty;
    public string DisplayName { get; set; } = string.Empty;
    public string? PhoneNumberE164 { get; set; }
    public string PasswordHash { get; set; } = string.Empty;
    public byte[]? MfaSecretEnc { get; set; }
    public string Role { get; set; } = "employee";
    public string Status { get; set; } = "active";
    public string Locale { get; set; } = "en";
    public string Timezone { get; set; } = "UTC";
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }
}
