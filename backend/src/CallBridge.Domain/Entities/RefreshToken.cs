namespace CallBridge.Domain.Entities;

public class RefreshToken
{
    public Guid TokenId { get; set; }
    public Guid UserId { get; set; }
    public Guid? DeviceId { get; set; }
    public byte[] TokenHash { get; set; } = Array.Empty<byte>();
    public Guid? RotatedFrom { get; set; }
    public DateTime IssuedAt { get; set; }
    public DateTime ExpiresAt { get; set; }
    public DateTime? RevokedAt { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
    public Device? Device { get; set; }
}
