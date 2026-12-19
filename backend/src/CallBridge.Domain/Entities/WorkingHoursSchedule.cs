namespace CallBridge.Domain.Entities;

public class WorkingHoursSchedule
{
    public Guid ScheduleId { get; set; }
    public Guid UserId { get; set; }
    public string ScheduleName { get; set; } = string.Empty;
    public List<short> Days { get; set; } = new() { 1, 2, 3, 4, 5 };
    public TimeOnly StartTimeLocal { get; set; }
    public TimeOnly EndTimeLocal { get; set; }
    public string Timezone { get; set; } = string.Empty;
    public bool IsActive { get; set; }
    public DateOnly? ValidFrom { get; set; }
    public DateOnly? ValidTo { get; set; }
    public bool EmergencyBypass { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime UpdatedAt { get; set; }

    public User User { get; set; } = null!;
}
