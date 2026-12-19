using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace CallBridge.Infrastructure.Migrations
{
    /// <inheritdoc />
    public partial class ReviewFixes : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropIndex(
                name: "IX_notifications_call_id",
                table: "notifications");

            migrationBuilder.DropCheckConstraint(
                name: "call_history_answered_after_ring",
                table: "call_history");

            migrationBuilder.DropCheckConstraint(
                name: "call_history_ended_after_answ",
                table: "call_history");

            migrationBuilder.DropCheckConstraint(
                name: "call_history_ended_after_ring",
                table: "call_history");

            migrationBuilder.AlterColumn<Guid>(
                name: "token_id",
                table: "refresh_tokens",
                type: "uuid",
                nullable: false,
                defaultValueSql: "uuidv7()",
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldDefaultValueSql: "gen_random_uuid()");

            migrationBuilder.AlterColumn<Guid>(
                name: "notification_id",
                table: "notifications",
                type: "uuid",
                nullable: false,
                defaultValueSql: "uuidv7()",
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldDefaultValueSql: "gen_random_uuid()");

            migrationBuilder.AlterColumn<Guid>(
                name: "call_id",
                table: "call_history",
                type: "uuid",
                nullable: false,
                defaultValueSql: "uuidv7()",
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldDefaultValueSql: "gen_random_uuid()");

            migrationBuilder.AddUniqueConstraint(
                name: "call_history_call_user_uidx",
                table: "call_history",
                columns: new[] { "call_id", "user_id" });

            migrationBuilder.CreateIndex(
                name: "refresh_tokens_revoked_idx",
                table: "refresh_tokens",
                column: "revoked_at",
                filter: "revoked_at IS NOT NULL");

            migrationBuilder.CreateIndex(
                name: "IX_notifications_call_id_user_id",
                table: "notifications",
                columns: new[] { "call_id", "user_id" });

            migrationBuilder.CreateIndex(
                name: "notifications_call_channel_uidx",
                table: "notifications",
                columns: new[] { "call_id", "channel" },
                unique: true,
                filter: "delivery_state IN ('pending', 'delivered')");

            migrationBuilder.AddCheckConstraint(
                name: "call_history_lifecycle",
                table: "call_history",
                sql: "(status = 'ringing' AND answered_at IS NULL AND ended_at IS NULL) OR (status = 'answered' AND answered_at IS NOT NULL AND ended_at IS NULL) OR (status = 'ended' AND answered_at IS NOT NULL AND ended_at IS NOT NULL) OR (status IN ('not_answered','missed','rejected','cancelled','withheld') AND answered_at IS NULL AND ended_at IS NULL)");

            migrationBuilder.CreateIndex(
                name: "auto_response_history_sent_to_idx",
                table: "auto_response_history",
                columns: new[] { "sent_to_e164", "created_at" },
                descending: new[] { false, true });

            migrationBuilder.AddForeignKey(
                name: "notifications_call_user_fkey",
                table: "notifications",
                columns: new[] { "call_id", "user_id" },
                principalTable: "call_history",
                principalColumns: new[] { "call_id", "user_id" },
                onDelete: ReferentialAction.Cascade);

            migrationBuilder.Sql(
                """
                CREATE OR REPLACE FUNCTION validate_working_hours_days() RETURNS trigger AS $days_trigger$
                BEGIN
                    IF NEW.days IS NOT NULL
                       AND cardinality(NEW.days) <> (SELECT count(DISTINCT d) FROM unnest(NEW.days) d) THEN
                        RAISE EXCEPTION 'working_hours.days must not contain duplicate weekday entries';
                    END IF;
                    RETURN NEW;
                END;
                $days_trigger$ LANGUAGE plpgsql;
                CREATE TRIGGER working_hours_days_validate
                    BEFORE INSERT OR UPDATE OF days ON working_hours
                    FOR EACH ROW EXECUTE FUNCTION validate_working_hours_days();
                """);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "notifications_call_user_fkey",
                table: "notifications");

            migrationBuilder.Sql(
                "DROP TRIGGER IF EXISTS working_hours_days_validate ON working_hours; DROP FUNCTION IF EXISTS validate_working_hours_days();");

            migrationBuilder.DropIndex(
                name: "refresh_tokens_revoked_idx",
                table: "refresh_tokens");

            migrationBuilder.DropIndex(
                name: "IX_notifications_call_id_user_id",
                table: "notifications");

            migrationBuilder.DropIndex(
                name: "notifications_call_channel_uidx",
                table: "notifications");

            migrationBuilder.DropUniqueConstraint(
                name: "call_history_call_user_uidx",
                table: "call_history");

            migrationBuilder.DropCheckConstraint(
                name: "call_history_lifecycle",
                table: "call_history");

            migrationBuilder.DropIndex(
                name: "auto_response_history_sent_to_idx",
                table: "auto_response_history");

            migrationBuilder.AlterColumn<Guid>(
                name: "token_id",
                table: "refresh_tokens",
                type: "uuid",
                nullable: false,
                defaultValueSql: "gen_random_uuid()",
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldDefaultValueSql: "uuidv7()");

            migrationBuilder.AlterColumn<Guid>(
                name: "notification_id",
                table: "notifications",
                type: "uuid",
                nullable: false,
                defaultValueSql: "gen_random_uuid()",
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldDefaultValueSql: "uuidv7()");

            migrationBuilder.AlterColumn<Guid>(
                name: "call_id",
                table: "call_history",
                type: "uuid",
                nullable: false,
                defaultValueSql: "gen_random_uuid()",
                oldClrType: typeof(Guid),
                oldType: "uuid",
                oldDefaultValueSql: "uuidv7()");

            migrationBuilder.CreateIndex(
                name: "IX_notifications_call_id",
                table: "notifications",
                column: "call_id");

            migrationBuilder.AddCheckConstraint(
                name: "call_history_answered_after_ring",
                table: "call_history",
                sql: "answered_at IS NULL OR answered_at >= event_time");

            migrationBuilder.AddCheckConstraint(
                name: "call_history_ended_after_answ",
                table: "call_history",
                sql: "ended_at IS NULL OR answered_at IS NULL OR ended_at >= answered_at");

            migrationBuilder.AddCheckConstraint(
                name: "call_history_ended_after_ring",
                table: "call_history",
                sql: "ended_at IS NULL OR ended_at >= event_time");
        }
    }
}
