using CallBridge.Domain.Entities;
using CallBridge.Domain.Enums;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.ChangeTracking;
using Microsoft.EntityFrameworkCore.Storage.ValueConversion;

namespace CallBridge.Infrastructure.Persistence.Configurations;

public class UserConfiguration : IEntityTypeConfiguration<User>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<User> builder)
    {
        builder.ToTable("users", t => t.HasCheckConstraint(
            "users_email_format",
            "email ~ '^[^@[:space:]]+@[^@[:space:]]+\\.[^@[:space:]]+$'"));

        builder.HasKey(x => x.UserId).HasName("users_pkey");
        builder.Property(x => x.UserId).HasColumnName("user_id").HasDefaultValueSql("gen_random_uuid()");
        builder.Property(x => x.Email).HasColumnName("email").HasColumnType("citext");
        builder.Property(x => x.DisplayName).HasColumnName("display_name");
        builder.Property(x => x.PhoneNumberE164).HasColumnName("phone_number_e164");
        builder.Property(x => x.PasswordHash).HasColumnName("password_hash");
        builder.Property(x => x.MfaSecretEnc).HasColumnName("mfa_secret_enc");
        builder.Property(x => x.Role).HasColumnName("role").HasDefaultValue("employee");
        builder.Property(x => x.Status).HasColumnName("status").HasDefaultValue("active");
        builder.Property(x => x.Locale).HasColumnName("locale").HasDefaultValue("en");
        builder.Property(x => x.Timezone).HasColumnName("timezone").HasDefaultValue("UTC");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => x.Email).IsUnique().HasDatabaseName("users_email_key");
        builder.HasIndex(x => x.PhoneNumberE164).IsUnique()
            .HasDatabaseName("users_phone_e164_uidx")
            .HasFilter("phone_number_e164 IS NOT NULL");
        builder.HasIndex(x => new { x.Role, x.Status })
            .HasDatabaseName("users_role_status_idx")
            .HasFilter("status = 'active'");
    }
}

public class UserSettingConfiguration : IEntityTypeConfiguration<UserSetting>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<UserSetting> builder)
    {
        builder.ToTable("user_settings");
        builder.HasKey(x => x.UserId).HasName("user_settings_pkey");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.PrivacyMode).HasColumnName("privacy_mode").HasDefaultValue(false);
        builder.Property(x => x.ContactMatchingEnabled).HasColumnName("contact_matching_enabled").HasDefaultValue(false);
        builder.Property(x => x.NotifyOutsideWorkingHours).HasColumnName("notify_outside_working_hours").HasDefaultValue(false);
        builder.Property(x => x.EmailDigestEnabled).HasColumnName("email_digest_enabled").HasDefaultValue(false);
        builder.Property(x => x.DigestAfterMinutes).HasColumnName("digest_after_minutes").HasDefaultValue(30);
        builder.Property(x => x.SmsAutoReplyEnabled).HasColumnName("sms_auto_reply_enabled").HasDefaultValue(false);
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasOne(x => x.User)
            .WithOne()
            .HasForeignKey<UserSetting>(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class DeviceConfiguration : IEntityTypeConfiguration<Device>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<Device> builder)
    {
        builder.ToTable("devices", t => t.HasCheckConstraint(
            "devices_heartbeat_order",
            "last_heartbeat_at IS NULL OR last_heartbeat_at >= created_at"));

        builder.HasKey(x => x.DeviceId).HasName("devices_pkey");
        builder.Property(x => x.DeviceId).HasColumnName("device_id").HasDefaultValueSql("gen_random_uuid()");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.DeviceLabel).HasColumnName("device_label");
        builder.Property(x => x.Manufacturer).HasColumnName("manufacturer");
        builder.Property(x => x.Model).HasColumnName("model");
        builder.Property(x => x.OsVersion).HasColumnName("os_version");
        builder.Property(x => x.AppVersion).HasColumnName("app_version");
        builder.Property(x => x.InstallSerial).HasColumnName("install_serial");
        builder.Property(x => x.IsPrimaryDetector).HasColumnName("is_primary_detector").HasDefaultValue(false);
        builder.Property(x => x.State).HasColumnName("state").HasDefaultValue("pending_pairing");
        builder.Property(x => x.LastHeartbeatAt).HasColumnName("last_heartbeat_at");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => new { x.UserId, x.InstallSerial })
            .IsUnique()
            .HasDatabaseName("devices_user_install_uidx")
            .HasFilter("install_serial IS NOT NULL");
        builder.HasIndex(x => x.UserId)
            .IsUnique()
            .HasDatabaseName("devices_one_primary_detector_uidx")
            .HasFilter("is_primary_detector AND state IN ('paired', 'active', 'stale')");
        builder.HasIndex(x => new { x.UserId, x.CreatedAt })
            .HasDatabaseName("devices_user_idx");
        builder.HasIndex(x => x.LastHeartbeatAt)
            .HasDatabaseName("devices_stale_idx")
            .HasFilter("state IN ('active', 'stale')");

        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class WorkingHoursScheduleConfiguration : IEntityTypeConfiguration<WorkingHoursSchedule>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<WorkingHoursSchedule> builder)
    {
        builder.ToTable("working_hours", t =>
        {
            t.HasCheckConstraint("working_hours_window", "start_time_local < end_time_local");
            t.HasCheckConstraint("working_hours_valid_window", "valid_to IS NULL OR valid_from IS NULL OR valid_to >= valid_from");
            t.HasCheckConstraint("working_hours_tz_iana", "timezone <> ''");
        });

        builder.HasKey(x => x.ScheduleId).HasName("working_hours_pkey");
        builder.Property(x => x.ScheduleId).HasColumnName("schedule_id").HasDefaultValueSql("gen_random_uuid()");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.ScheduleName).HasColumnName("schedule_name");
        builder.Property(x => x.Days).HasColumnName("days").HasColumnType("smallint[]").HasDefaultValueSql("'{1,2,3,4,5}'");
        builder.Property(x => x.StartTimeLocal).HasColumnName("start_time_local");
        builder.Property(x => x.EndTimeLocal).HasColumnName("end_time_local");
        builder.Property(x => x.Timezone).HasColumnName("timezone");
        builder.Property(x => x.IsActive).HasColumnName("is_active").HasDefaultValue(true);
        builder.Property(x => x.ValidFrom).HasColumnName("valid_from");
        builder.Property(x => x.ValidTo).HasColumnName("valid_to");
        builder.Property(x => x.EmergencyBypass).HasColumnName("emergency_bypass").HasDefaultValue(true);
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => new { x.UserId, x.ScheduleName })
            .IsUnique()
            .HasDatabaseName("working_hours_user_name_uidx");
        builder.HasIndex(x => new { x.UserId, x.IsActive })
            .HasDatabaseName("working_hours_user_active_idx")
            .HasFilter("is_active");

        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class HolidayConfiguration : IEntityTypeConfiguration<Holiday>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<Holiday> builder)
    {
        builder.ToTable("holidays");
        builder.HasKey(x => x.HolidayId).HasName("holidays_pkey");
        builder.Property(x => x.HolidayId).HasColumnName("holiday_id").HasDefaultValueSql("gen_random_uuid()");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.HolidayDate).HasColumnName("holiday_date");
        builder.Property(x => x.Name).HasColumnName("name");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => new { x.UserId, x.HolidayDate })
            .IsUnique()
            .HasDatabaseName("holidays_user_date_uidx");

        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class CallHistoryConfiguration : IEntityTypeConfiguration<CallHistory>
{
    private static readonly ValueConverter<CallStatus, string> StatusConverter = new(
        v => v.ToString().ToLowerInvariant(),
        v => Enum.Parse<CallStatus>(v, ignoreCase: true));

    private static readonly ValueConverter<string, string> JsonPassthrough = new(v => v, v => v);

    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<CallHistory> builder)
    {
        builder.ToTable("call_history", t =>
        {
            t.HasCheckConstraint("call_history_lifecycle",
                "(status = 'ringing' AND answered_at IS NULL AND ended_at IS NULL) OR " +
                "(status = 'answered' AND answered_at IS NOT NULL AND ended_at IS NULL) OR " +
                "(status = 'ended' AND answered_at IS NOT NULL AND ended_at IS NOT NULL) OR " +
                "(status IN ('not_answered','missed','rejected','cancelled','withheld') AND answered_at IS NULL AND ended_at IS NULL)");
            t.HasCheckConstraint("call_history_duration_matches", "duration_sec IS NULL OR (answered_at IS NOT NULL AND ended_at IS NOT NULL)");
        });

        builder.HasKey(x => x.CallId).HasName("call_history_pkey");
        builder.Property(x => x.CallId).HasColumnName("call_id").HasDefaultValueSql("uuidv7()");
        builder.Property(x => x.EventId).HasColumnName("event_id");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.DeviceId).HasColumnName("device_id");
        builder.Property(x => x.CallerNumberE164).HasColumnName("caller_number_e164").HasColumnType("citext");
        builder.Property(x => x.CallerNumberHash).HasColumnName("caller_number_hash");
        builder.Property(x => x.CallerName).HasColumnName("caller_name");
        builder.Property(x => x.NameSource).HasColumnName("name_source");
        builder.Property(x => x.SimLabel).HasColumnName("sim_label");
        builder.Property(x => x.Direction).HasColumnName("direction").HasDefaultValue("incoming");
        builder.Property(x => x.Status).HasColumnName("status").HasConversion(StatusConverter);
        builder.Property(x => x.EventTime).HasColumnName("event_time");
        builder.Property(x => x.AnsweredAt).HasColumnName("answered_at");
        builder.Property(x => x.EndedAt).HasColumnName("ended_at");
        builder.Property(x => x.DurationSec).HasColumnName("duration_sec");
        builder.Property(x => x.ClientMonotonicSeq).HasColumnName("client_monotonic_seq");
        builder.Property(x => x.PrivacyFlags).HasColumnName("privacy_flags").HasColumnType("jsonb").HasConversion(JsonPassthrough);
        builder.Property(x => x.ReceivedAt).HasColumnName("received_at").HasDefaultValueSql("now()");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => x.EventId).IsUnique().HasDatabaseName("call_history_event_id_key");
        builder.HasIndex(x => new { x.UserId, x.EventTime, x.CallId })
            .HasDatabaseName("call_history_user_time_idx")
            .IsDescending(false, true, true);
        builder.HasIndex(x => new { x.CallerNumberE164, x.EventTime })
            .HasDatabaseName("call_history_number_time_idx")
            .IsDescending(false, true)
            .HasFilter("caller_number_e164 IS NOT NULL");
        builder.HasIndex(x => new { x.UserId, x.EventTime })
            .HasDatabaseName("call_history_pending_status_idx")
            .IsDescending(false, true)
            .HasFilter("status IN ('ringing', 'not_answered')");
        builder.HasIndex(x => new { x.DeviceId, x.ClientMonotonicSeq })
            .IsUnique()
            .HasDatabaseName("call_history_device_seq_uidx")
            .HasFilter("device_id IS NOT NULL");
        builder.HasIndex(x => x.ReceivedAt).HasDatabaseName("call_history_received_idx");
        builder.HasAlternateKey(x => new { x.CallId, x.UserId })
            .HasName("call_history_call_user_uidx");

        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.Device)
            .WithMany()
            .HasForeignKey(x => x.DeviceId)
            .OnDelete(DeleteBehavior.SetNull);
    }
}

public class AutoResponseMessageConfiguration : IEntityTypeConfiguration<AutoResponseMessage>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<AutoResponseMessage> builder)
    {
        builder.ToTable("auto_response_messages", t => t.HasCheckConstraint(
            "auto_response_messages_len", "char_length(template_text) BETWEEN 1 AND 480"));

        builder.HasKey(x => x.MessageId).HasName("auto_response_messages_pkey");
        builder.Property(x => x.MessageId).HasColumnName("message_id").HasDefaultValueSql("gen_random_uuid()");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.TemplateText).HasColumnName("template_text");
        builder.Property(x => x.IsActive).HasColumnName("is_active").HasDefaultValue(true);
        builder.Property(x => x.Priority).HasColumnName("priority").HasDefaultValue((short)0);
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => new { x.UserId, x.IsActive })
            .HasDatabaseName("auto_response_messages_user_active_idx")
            .HasFilter("is_active");

        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class AutoResponseHistoryConfiguration : IEntityTypeConfiguration<AutoResponseHistory>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<AutoResponseHistory> builder)
    {
        builder.ToTable("auto_response_history", t =>
        {
            t.HasCheckConstraint("auto_response_history_delivered_after_sent",
                "delivered_at IS NULL OR (sent_at IS NOT NULL AND delivered_at >= sent_at)");
            t.HasCheckConstraint("auto_response_history_sent_after_creation",
                "sent_at IS NULL OR sent_at >= created_at");
        });

        builder.HasKey(x => x.HistoryId).HasName("auto_response_history_pkey");
        builder.Property(x => x.HistoryId).HasColumnName("history_id").HasDefaultValueSql("gen_random_uuid()");
        builder.Property(x => x.MessageId).HasColumnName("message_id");
        builder.Property(x => x.CallId).HasColumnName("call_id");
        builder.Property(x => x.SentToE164).HasColumnName("sent_to_e164").HasColumnType("citext");
        builder.Property(x => x.RenderedText).HasColumnName("rendered_text");
        builder.Property(x => x.GatewayMessageId).HasColumnName("gateway_message_id");
        builder.Property(x => x.Status).HasColumnName("status").HasDefaultValue("queued");
        builder.Property(x => x.SentAt).HasColumnName("sent_at");
        builder.Property(x => x.DeliveredAt).HasColumnName("delivered_at");
        builder.Property(x => x.FailureReason).HasColumnName("failure_reason");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => x.GatewayMessageId)
            .IsUnique()
            .HasDatabaseName("auto_response_history_gateway_uidx")
            .HasFilter("gateway_message_id IS NOT NULL");
        builder.HasIndex(x => x.CallId)
            .IsUnique()
            .HasDatabaseName("auto_response_history_call_terminal_uidx")
            .HasFilter("status IN ('queued', 'sent', 'delivered')");
        builder.HasIndex(x => new { x.CallId, x.CreatedAt })
            .HasDatabaseName("auto_response_history_call_idx")
            .IsDescending(false, true);
        builder.HasIndex(x => x.CreatedAt)
            .HasDatabaseName("auto_response_history_recent_idx")
            .IsDescending();
        builder.HasIndex(x => new { x.SentToE164, x.CreatedAt })
            .HasDatabaseName("auto_response_history_sent_to_idx")
            .IsDescending(false, true);

        builder.HasOne(x => x.Message)
            .WithMany()
            .HasForeignKey(x => x.MessageId)
            .OnDelete(DeleteBehavior.SetNull);
        builder.HasOne(x => x.Call)
            .WithMany()
            .HasForeignKey(x => x.CallId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class NotificationConfiguration : IEntityTypeConfiguration<Notification>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<Notification> builder)
    {
        builder.ToTable("notifications", t => t.HasCheckConstraint(
            "notifications_ack_after_publish",
            "acknowledged_at IS NULL OR (published_at IS NOT NULL AND acknowledged_at >= published_at)"));

        builder.HasKey(x => x.NotificationId).HasName("notifications_pkey");
        builder.Property(x => x.NotificationId).HasColumnName("notification_id").HasDefaultValueSql("uuidv7()");
        builder.Property(x => x.CallId).HasColumnName("call_id");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.Channel).HasColumnName("channel");
        builder.Property(x => x.DeliveryState).HasColumnName("delivery_state").HasDefaultValue("pending");
        builder.Property(x => x.PublishAttempts).HasColumnName("publish_attempts").HasDefaultValue(0);
        builder.Property(x => x.NextAttemptAt).HasColumnName("next_attempt_at").HasDefaultValueSql("now()");
        builder.Property(x => x.PublishedAt).HasColumnName("published_at");
        builder.Property(x => x.AcknowledgedAt).HasColumnName("acknowledged_at");
        builder.Property(x => x.Payload).HasColumnName("payload").HasColumnType("jsonb");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => new { x.NextAttemptAt, x.NotificationId })
            .HasDatabaseName("notifications_outbox_idx")
            .HasFilter("delivery_state IN ('pending', 'delivered')");
        builder.HasIndex(x => new { x.UserId, x.CreatedAt, x.NotificationId })
            .HasDatabaseName("notifications_user_created_idx")
            .IsDescending(false, true, true);
        builder.HasIndex(x => new { x.CallId, x.Channel })
            .IsUnique()
            .HasDatabaseName("notifications_call_channel_uidx")
            .HasFilter("delivery_state IN ('pending', 'delivered')");

        builder.HasOne(x => x.Call)
            .WithMany()
            .HasForeignKey(x => x.CallId)
            .OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
        builder.HasOne<CallHistory>()
            .WithMany()
            .HasForeignKey(x => new { x.CallId, x.UserId })
            .HasPrincipalKey((CallHistory c) => new { c.CallId, c.UserId })
            .HasConstraintName("notifications_call_user_fkey")
            .OnDelete(DeleteBehavior.Cascade);
    }
}

public class RefreshTokenConfiguration : IEntityTypeConfiguration<RefreshToken>
{
    public void Configure(Microsoft.EntityFrameworkCore.Metadata.Builders.EntityTypeBuilder<RefreshToken> builder)
    {
        builder.ToTable("refresh_tokens", t =>
        {
            t.HasCheckConstraint("refresh_tokens_expiry", "expires_at > issued_at");
            t.HasCheckConstraint("refresh_tokens_revoked_after_issue", "revoked_at IS NULL OR revoked_at >= issued_at");
        });

        builder.HasKey(x => x.TokenId).HasName("refresh_tokens_pkey");
        builder.Property(x => x.TokenId).HasColumnName("token_id").HasDefaultValueSql("uuidv7()");
        builder.Property(x => x.UserId).HasColumnName("user_id");
        builder.Property(x => x.DeviceId).HasColumnName("device_id");
        builder.Property(x => x.TokenHash).HasColumnName("token_hash");
        builder.Property(x => x.RotatedFrom).HasColumnName("rotated_from");
        builder.Property(x => x.IssuedAt).HasColumnName("issued_at").HasDefaultValueSql("now()");
        builder.Property(x => x.ExpiresAt).HasColumnName("expires_at");
        builder.Property(x => x.RevokedAt).HasColumnName("revoked_at");
        builder.Property(x => x.CreatedAt).HasColumnName("created_at").HasDefaultValueSql("now()");
        builder.Property(x => x.UpdatedAt).HasColumnName("updated_at").HasDefaultValueSql("now()");

        builder.HasIndex(x => x.TokenHash).IsUnique().HasDatabaseName("refresh_tokens_token_hash_key");
        builder.HasIndex(x => x.UserId).HasDatabaseName("refresh_tokens_user_idx");
        builder.HasIndex(x => x.DeviceId)
            .HasDatabaseName("refresh_tokens_device_idx")
            .HasFilter("device_id IS NOT NULL");
        builder.HasIndex(x => x.TokenHash)
            .HasDatabaseName("refresh_tokens_live_hash_idx")
            .HasFilter("revoked_at IS NULL");
        builder.HasIndex(x => x.RotatedFrom)
            .HasDatabaseName("refresh_tokens_rotated_from_idx")
            .HasFilter("rotated_from IS NOT NULL");
        builder.HasIndex(x => x.ExpiresAt).HasDatabaseName("refresh_tokens_expiry_idx");
        builder.HasIndex(x => x.RevokedAt)
            .HasDatabaseName("refresh_tokens_revoked_idx")
            .HasFilter("revoked_at IS NOT NULL");

        builder.HasOne(x => x.User)
            .WithMany()
            .HasForeignKey(x => x.UserId)
            .OnDelete(DeleteBehavior.Cascade);
        builder.HasOne(x => x.Device)
            .WithMany()
            .HasForeignKey(x => x.DeviceId)
            .OnDelete(DeleteBehavior.Cascade);
        builder.HasOne<RefreshToken>()
            .WithMany()
            .HasForeignKey(x => x.RotatedFrom)
            .OnDelete(DeleteBehavior.SetNull);
    }
}
