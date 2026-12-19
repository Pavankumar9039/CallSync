using System;
using System.Collections.Generic;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace CallBridge.Infrastructure.Migrations
{
    /// <inheritdoc />
    public partial class Init_CallBridgeSchema : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AlterDatabase()
                .Annotation("Npgsql:PostgresExtension:citext", ",,");

            migrationBuilder.CreateTable(
                name: "users",
                columns: table => new
                {
                    user_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    email = table.Column<string>(type: "citext", nullable: false),
                    display_name = table.Column<string>(type: "text", nullable: false),
                    phone_number_e164 = table.Column<string>(type: "text", nullable: true),
                    password_hash = table.Column<string>(type: "text", nullable: false),
                    mfa_secret_enc = table.Column<byte[]>(type: "bytea", nullable: true),
                    role = table.Column<string>(type: "text", nullable: false, defaultValue: "employee"),
                    status = table.Column<string>(type: "text", nullable: false, defaultValue: "active"),
                    locale = table.Column<string>(type: "text", nullable: false, defaultValue: "en"),
                    timezone = table.Column<string>(type: "text", nullable: false, defaultValue: "UTC"),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("users_pkey", x => x.user_id);
                    table.CheckConstraint("users_email_format", "email ~ '^[^@[:space:]]+@[^@[:space:]]+\\.[^@[:space:]]+$'");
                });

            migrationBuilder.CreateTable(
                name: "auto_response_messages",
                columns: table => new
                {
                    message_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    template_text = table.Column<string>(type: "text", nullable: false),
                    is_active = table.Column<bool>(type: "boolean", nullable: false, defaultValue: true),
                    priority = table.Column<short>(type: "smallint", nullable: false, defaultValue: (short)0),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("auto_response_messages_pkey", x => x.message_id);
                    table.CheckConstraint("auto_response_messages_len", "char_length(template_text) BETWEEN 1 AND 480");
                    table.ForeignKey(
                        name: "FK_auto_response_messages_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "devices",
                columns: table => new
                {
                    device_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    device_label = table.Column<string>(type: "text", nullable: false),
                    manufacturer = table.Column<string>(type: "text", nullable: true),
                    model = table.Column<string>(type: "text", nullable: true),
                    os_version = table.Column<string>(type: "text", nullable: true),
                    app_version = table.Column<string>(type: "text", nullable: true),
                    install_serial = table.Column<string>(type: "text", nullable: true),
                    is_primary_detector = table.Column<bool>(type: "boolean", nullable: false, defaultValue: false),
                    state = table.Column<string>(type: "text", nullable: false, defaultValue: "pending_pairing"),
                    last_heartbeat_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("devices_pkey", x => x.device_id);
                    table.CheckConstraint("devices_heartbeat_order", "last_heartbeat_at IS NULL OR last_heartbeat_at >= created_at");
                    table.ForeignKey(
                        name: "FK_devices_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "holidays",
                columns: table => new
                {
                    holiday_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    holiday_date = table.Column<DateOnly>(type: "date", nullable: false),
                    name = table.Column<string>(type: "text", nullable: false),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("holidays_pkey", x => x.holiday_id);
                    table.ForeignKey(
                        name: "FK_holidays_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "user_settings",
                columns: table => new
                {
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    privacy_mode = table.Column<bool>(type: "boolean", nullable: false, defaultValue: false),
                    contact_matching_enabled = table.Column<bool>(type: "boolean", nullable: false, defaultValue: false),
                    notify_outside_working_hours = table.Column<bool>(type: "boolean", nullable: false, defaultValue: false),
                    email_digest_enabled = table.Column<bool>(type: "boolean", nullable: false, defaultValue: false),
                    digest_after_minutes = table.Column<int>(type: "integer", nullable: false, defaultValue: 30),
                    sms_auto_reply_enabled = table.Column<bool>(type: "boolean", nullable: false, defaultValue: false),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("user_settings_pkey", x => x.user_id);
                    table.ForeignKey(
                        name: "FK_user_settings_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "working_hours",
                columns: table => new
                {
                    schedule_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    schedule_name = table.Column<string>(type: "text", nullable: false),
                    days = table.Column<List<short>>(type: "smallint[]", nullable: false, defaultValueSql: "'{1,2,3,4,5}'"),
                    start_time_local = table.Column<TimeOnly>(type: "time without time zone", nullable: false),
                    end_time_local = table.Column<TimeOnly>(type: "time without time zone", nullable: false),
                    timezone = table.Column<string>(type: "text", nullable: false),
                    is_active = table.Column<bool>(type: "boolean", nullable: false, defaultValue: true),
                    valid_from = table.Column<DateOnly>(type: "date", nullable: true),
                    valid_to = table.Column<DateOnly>(type: "date", nullable: true),
                    emergency_bypass = table.Column<bool>(type: "boolean", nullable: false, defaultValue: true),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("working_hours_pkey", x => x.schedule_id);
                    table.CheckConstraint("working_hours_tz_iana", "timezone <> ''");
                    table.CheckConstraint("working_hours_valid_window", "valid_to IS NULL OR valid_from IS NULL OR valid_to >= valid_from");
                    table.CheckConstraint("working_hours_window", "start_time_local < end_time_local");
                    table.ForeignKey(
                        name: "FK_working_hours_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "call_history",
                columns: table => new
                {
                    call_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    event_id = table.Column<Guid>(type: "uuid", nullable: false),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    device_id = table.Column<Guid>(type: "uuid", nullable: true),
                    caller_number_e164 = table.Column<string>(type: "citext", nullable: true),
                    caller_number_hash = table.Column<byte[]>(type: "bytea", nullable: true),
                    caller_name = table.Column<string>(type: "text", nullable: true),
                    name_source = table.Column<string>(type: "text", nullable: true),
                    sim_label = table.Column<string>(type: "text", nullable: true),
                    direction = table.Column<string>(type: "text", nullable: false, defaultValue: "incoming"),
                    status = table.Column<string>(type: "text", nullable: false),
                    event_time = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    answered_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    ended_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    duration_sec = table.Column<int>(type: "integer", nullable: true),
                    client_monotonic_seq = table.Column<long>(type: "bigint", nullable: false),
                    privacy_flags = table.Column<string>(type: "jsonb", nullable: false),
                    received_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("call_history_pkey", x => x.call_id);
                    table.CheckConstraint("call_history_answered_after_ring", "answered_at IS NULL OR answered_at >= event_time");
                    table.CheckConstraint("call_history_duration_matches", "duration_sec IS NULL OR (answered_at IS NOT NULL AND ended_at IS NOT NULL)");
                    table.CheckConstraint("call_history_ended_after_answ", "ended_at IS NULL OR answered_at IS NULL OR ended_at >= answered_at");
                    table.CheckConstraint("call_history_ended_after_ring", "ended_at IS NULL OR ended_at >= event_time");
                    table.ForeignKey(
                        name: "FK_call_history_devices_device_id",
                        column: x => x.device_id,
                        principalTable: "devices",
                        principalColumn: "device_id",
                        onDelete: ReferentialAction.SetNull);
                    table.ForeignKey(
                        name: "FK_call_history_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "refresh_tokens",
                columns: table => new
                {
                    token_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    device_id = table.Column<Guid>(type: "uuid", nullable: true),
                    token_hash = table.Column<byte[]>(type: "bytea", nullable: false),
                    rotated_from = table.Column<Guid>(type: "uuid", nullable: true),
                    issued_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    expires_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    revoked_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("refresh_tokens_pkey", x => x.token_id);
                    table.CheckConstraint("refresh_tokens_expiry", "expires_at > issued_at");
                    table.CheckConstraint("refresh_tokens_revoked_after_issue", "revoked_at IS NULL OR revoked_at >= issued_at");
                    table.ForeignKey(
                        name: "FK_refresh_tokens_devices_device_id",
                        column: x => x.device_id,
                        principalTable: "devices",
                        principalColumn: "device_id",
                        onDelete: ReferentialAction.Cascade);
                    table.ForeignKey(
                        name: "FK_refresh_tokens_refresh_tokens_rotated_from",
                        column: x => x.rotated_from,
                        principalTable: "refresh_tokens",
                        principalColumn: "token_id",
                        onDelete: ReferentialAction.SetNull);
                    table.ForeignKey(
                        name: "FK_refresh_tokens_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "auto_response_history",
                columns: table => new
                {
                    history_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    message_id = table.Column<Guid>(type: "uuid", nullable: true),
                    call_id = table.Column<Guid>(type: "uuid", nullable: false),
                    sent_to_e164 = table.Column<string>(type: "citext", nullable: false),
                    rendered_text = table.Column<string>(type: "text", nullable: false),
                    gateway_message_id = table.Column<string>(type: "text", nullable: true),
                    status = table.Column<string>(type: "text", nullable: false, defaultValue: "queued"),
                    sent_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    delivered_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    failure_reason = table.Column<string>(type: "text", nullable: true),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("auto_response_history_pkey", x => x.history_id);
                    table.CheckConstraint("auto_response_history_delivered_after_sent", "delivered_at IS NULL OR (sent_at IS NOT NULL AND delivered_at >= sent_at)");
                    table.CheckConstraint("auto_response_history_sent_after_creation", "sent_at IS NULL OR sent_at >= created_at");
                    table.ForeignKey(
                        name: "FK_auto_response_history_auto_response_messages_message_id",
                        column: x => x.message_id,
                        principalTable: "auto_response_messages",
                        principalColumn: "message_id",
                        onDelete: ReferentialAction.SetNull);
                    table.ForeignKey(
                        name: "FK_auto_response_history_call_history_call_id",
                        column: x => x.call_id,
                        principalTable: "call_history",
                        principalColumn: "call_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateTable(
                name: "notifications",
                columns: table => new
                {
                    notification_id = table.Column<Guid>(type: "uuid", nullable: false, defaultValueSql: "gen_random_uuid()"),
                    call_id = table.Column<Guid>(type: "uuid", nullable: false),
                    user_id = table.Column<Guid>(type: "uuid", nullable: false),
                    channel = table.Column<string>(type: "text", nullable: false),
                    delivery_state = table.Column<string>(type: "text", nullable: false, defaultValue: "pending"),
                    publish_attempts = table.Column<int>(type: "integer", nullable: false, defaultValue: 0),
                    next_attempt_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    published_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    acknowledged_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: true),
                    payload = table.Column<string>(type: "jsonb", nullable: false),
                    created_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()"),
                    updated_at = table.Column<DateTime>(type: "timestamp with time zone", nullable: false, defaultValueSql: "now()")
                },
                constraints: table =>
                {
                    table.PrimaryKey("notifications_pkey", x => x.notification_id);
                    table.CheckConstraint("notifications_ack_after_publish", "acknowledged_at IS NULL OR (published_at IS NOT NULL AND acknowledged_at >= published_at)");
                    table.ForeignKey(
                        name: "FK_notifications_call_history_call_id",
                        column: x => x.call_id,
                        principalTable: "call_history",
                        principalColumn: "call_id",
                        onDelete: ReferentialAction.Cascade);
                    table.ForeignKey(
                        name: "FK_notifications_users_user_id",
                        column: x => x.user_id,
                        principalTable: "users",
                        principalColumn: "user_id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateIndex(
                name: "auto_response_history_call_idx",
                table: "auto_response_history",
                columns: new[] { "call_id", "created_at" },
                descending: new[] { false, true });

            migrationBuilder.CreateIndex(
                name: "auto_response_history_call_terminal_uidx",
                table: "auto_response_history",
                column: "call_id",
                unique: true,
                filter: "status IN ('queued', 'sent', 'delivered')");

            migrationBuilder.CreateIndex(
                name: "auto_response_history_gateway_uidx",
                table: "auto_response_history",
                column: "gateway_message_id",
                unique: true,
                filter: "gateway_message_id IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "auto_response_history_recent_idx",
                table: "auto_response_history",
                column: "created_at",
                descending: new bool[0]);

            migrationBuilder.CreateIndex(
                name: "IX_auto_response_history_message_id",
                table: "auto_response_history",
                column: "message_id");

            migrationBuilder.CreateIndex(
                name: "auto_response_messages_user_active_idx",
                table: "auto_response_messages",
                columns: new[] { "user_id", "is_active" },
                filter: "is_active");

            migrationBuilder.CreateIndex(
                name: "call_history_device_seq_uidx",
                table: "call_history",
                columns: new[] { "device_id", "client_monotonic_seq" },
                unique: true,
                filter: "device_id IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "call_history_event_id_key",
                table: "call_history",
                column: "event_id",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "call_history_number_time_idx",
                table: "call_history",
                columns: new[] { "caller_number_e164", "event_time" },
                descending: new[] { false, true },
                filter: "caller_number_e164 IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "call_history_pending_status_idx",
                table: "call_history",
                columns: new[] { "user_id", "event_time" },
                descending: new[] { false, true },
                filter: "status IN ('ringing', 'not_answered')");

            migrationBuilder.CreateIndex(
                name: "call_history_received_idx",
                table: "call_history",
                column: "received_at");

            migrationBuilder.CreateIndex(
                name: "call_history_user_time_idx",
                table: "call_history",
                columns: new[] { "user_id", "event_time", "call_id" },
                descending: new[] { false, true, true });

            migrationBuilder.CreateIndex(
                name: "devices_one_primary_detector_uidx",
                table: "devices",
                column: "user_id",
                unique: true,
                filter: "is_primary_detector AND state IN ('paired', 'active', 'stale')");

            migrationBuilder.CreateIndex(
                name: "devices_stale_idx",
                table: "devices",
                column: "last_heartbeat_at",
                filter: "state IN ('active', 'stale')");

            migrationBuilder.CreateIndex(
                name: "devices_user_idx",
                table: "devices",
                columns: new[] { "user_id", "created_at" });

            migrationBuilder.CreateIndex(
                name: "devices_user_install_uidx",
                table: "devices",
                columns: new[] { "user_id", "install_serial" },
                unique: true,
                filter: "install_serial IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "holidays_user_date_uidx",
                table: "holidays",
                columns: new[] { "user_id", "holiday_date" },
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_notifications_call_id",
                table: "notifications",
                column: "call_id");

            migrationBuilder.CreateIndex(
                name: "notifications_outbox_idx",
                table: "notifications",
                columns: new[] { "next_attempt_at", "notification_id" },
                filter: "delivery_state IN ('pending', 'delivered')");

            migrationBuilder.CreateIndex(
                name: "notifications_user_created_idx",
                table: "notifications",
                columns: new[] { "user_id", "created_at", "notification_id" },
                descending: new[] { false, true, true });

            migrationBuilder.CreateIndex(
                name: "refresh_tokens_device_idx",
                table: "refresh_tokens",
                column: "device_id",
                filter: "device_id IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "refresh_tokens_expiry_idx",
                table: "refresh_tokens",
                column: "expires_at");

            migrationBuilder.CreateIndex(
                name: "refresh_tokens_live_hash_idx",
                table: "refresh_tokens",
                column: "token_hash",
                unique: true,
                filter: "revoked_at IS NULL");

            migrationBuilder.CreateIndex(
                name: "refresh_tokens_rotated_from_idx",
                table: "refresh_tokens",
                column: "rotated_from",
                filter: "rotated_from IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "refresh_tokens_user_idx",
                table: "refresh_tokens",
                column: "user_id");

            migrationBuilder.CreateIndex(
                name: "users_email_key",
                table: "users",
                column: "email",
                unique: true);

            migrationBuilder.CreateIndex(
                name: "users_phone_e164_uidx",
                table: "users",
                column: "phone_number_e164",
                unique: true,
                filter: "phone_number_e164 IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "users_role_status_idx",
                table: "users",
                columns: new[] { "role", "status" },
                filter: "status = 'active'");

            migrationBuilder.CreateIndex(
                name: "working_hours_user_active_idx",
                table: "working_hours",
                columns: new[] { "user_id", "is_active" },
                filter: "is_active");

            migrationBuilder.CreateIndex(
                name: "working_hours_user_name_uidx",
                table: "working_hours",
                columns: new[] { "user_id", "schedule_name" },
                unique: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropTable(
                name: "auto_response_history");

            migrationBuilder.DropTable(
                name: "holidays");

            migrationBuilder.DropTable(
                name: "notifications");

            migrationBuilder.DropTable(
                name: "refresh_tokens");

            migrationBuilder.DropTable(
                name: "user_settings");

            migrationBuilder.DropTable(
                name: "working_hours");

            migrationBuilder.DropTable(
                name: "auto_response_messages");

            migrationBuilder.DropTable(
                name: "call_history");

            migrationBuilder.DropTable(
                name: "devices");

            migrationBuilder.DropTable(
                name: "users");
        }
    }
}
