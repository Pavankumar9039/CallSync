namespace CallBridge.Domain.Entities;

public class Holiday
{
    public Guid HolidayId { get; set; }
    public Guid UserId { get; set; }
    public DateOnly HolidayDate { get; set; }
    public string Name { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
}
