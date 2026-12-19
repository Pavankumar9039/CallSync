using CallBridge.Domain.Entities;
using CallBridge.Infrastructure.Persistence.Configurations;
using Microsoft.EntityFrameworkCore;

namespace CallBridge.Infrastructure.Persistence;

public class AppDbContext(DbContextOptions<AppDbContext> options) : DbContext(options)
{
    public DbSet<User> Users => Set<User>();
    public DbSet<UserSetting> UserSettings => Set<UserSetting>();
    public DbSet<Device> Devices => Set<Device>();
    public DbSet<WorkingHoursSchedule> WorkingHours => Set<WorkingHoursSchedule>();
    public DbSet<Holiday> Holidays => Set<Holiday>();
    public DbSet<CallHistory> CallHistory => Set<CallHistory>();
    public DbSet<AutoResponseMessage> AutoResponseMessages => Set<AutoResponseMessage>();
    public DbSet<AutoResponseHistory> AutoResponseHistory => Set<AutoResponseHistory>();
    public DbSet<Notification> Notifications => Set<Notification>();
    public DbSet<RefreshToken> RefreshTokens => Set<RefreshToken>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);
        modelBuilder.ApplyConfigurationsFromAssembly(typeof(AppDbContext).Assembly);
    }
}
