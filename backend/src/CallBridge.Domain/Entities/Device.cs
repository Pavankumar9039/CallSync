namespace CallBridge.Domain.Entities;

public class Device
{
    public Guid DeviceId { get; set; }
    public Guid UserId { get; set; }
    public string DeviceLabel { get; set; } = string.Empty;
    public string? Manufacturer { get; set; }
    public string? Model { get; set; }
    public string? OsVersion { get; set; }
    public string? AppVersion { get; set; }
    public string? InstallSerial { get; set; }
    public bool IsPrimaryDetector { get; set; }
    public string State { get; set; } = "pending_pairing";
    public DateTime? LastHeartbeatAt { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
}
