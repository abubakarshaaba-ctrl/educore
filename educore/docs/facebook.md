# EduCore Facebook Page

One platform Page only. No tenant records, external AI subscription or ad spend. This is separate from ChatGPT drafts. Only dated entries in config/facebook_calendar.php can publish. Replace past dates before launch and add new approved copy weekly. The initial seven posts run 14–20 December 2026. Skipped days never backfill.

## Connect privately

1. In https://developers.facebook.com/apps/ create or select an EduCore app with Facebook Pages and Messenger access. Use the account that manages the Page. Select a supported Graph version in the app dashboard. Check the access level and complete any required app review, business verification, privacy and data deletion settings before serving public users.
2. Obtain a Page access token for that app and Page using Meta’s tools. Check pages_show_list for discovery, pages_read_engagement and pages_manage_posts for Page publishing, pages_manage_metadata for subscriptions and pages_messaging for Messenger. Confirm the correct Page ID in the Page list. Never paste tokens in chat, source control, URLs or logs.
3. In the protected Laravel hosting environment set these values. Generate a separate random verification string using a password manager. Keep the app secret separate. Protect .env, storage and bootstrap/cache from web access. Redact callback query strings from access logs.

    EDU_FB_VERSION=
    EDU_FB_PAGE_ID=
    EDU_FB_PAGE_TOKEN=
    EDU_FB_APP_SECRET=
    EDU_FB_VERIFY_TOKEN=
    EDU_FB_PUBLISH=false
    EDU_FB_REPLIES=false

4. From the Laravel directory, run php tests/facebook-smoke.php, review pending migrations, apply the facebook_outbox migration and refresh config and route caches. Run php artisan facebook:run --check and verify the exact Page name and ID. This read-only check does not prove publishing permission. Confirm php artisan route:list --path=facebook shows the callback. Use an isolated test Page for the first end-to-end test.
5. Set the Messenger callback to https://educoreng.online/api/facebook/webhook and enter the matching verification string. Subscribe to messages. For a dedicated app run php artisan facebook:run --subscribe and check for exit code 0. For an existing shared app preserve other fields by configuring subscriptions in the dashboard. Avoid overlapping Business Suite instant replies.
6. Verify cron runs php artisan schedule:run every minute. Enable EDU_FB_REPLIES=true, refresh config and verify php artisan schedule:list. From a test account send DEMO and check for one reply. Verify that an unrelated question stays unanswered. Review the inbox manually for all other questions including quotes, bookings, complaints and account support. Comments and WhatsApp are outside this integration.
7. Enable EDU_FB_PUBLISH=true only after checking dates, copy and Page. Refresh config again. On the test Page verify one post during 08:00–08:59 Africa/Lagos and no duplicate on repeat. Repeat setup with production values and switches off before enabling independently. Never test with a real student record.

## Operations

Set both switches false and refresh config to pause. Already running requests may finish. Review facebook_outbox states and scheduler logs. Pending encrypted replies expire after 30 minutes. Delivery claims erase payloads. Unknown delivery or a crash leaves review or sending. Check Meta before sending anything manually. Do not automatically retry. Check for expired tokens with --check and rotate credentials privately. When disabling permanently, unsubscribe the app and purge stored rows for that Page after reconciliation. Cleanup runs for the configured Page while the job is enabled. Do not roll back the outbox while enabled.

References

- https://developers.facebook.com/docs/pages-api/posts/
- https://developers.facebook.com/docs/graph-api/webhooks/getting-started
- https://developers.facebook.com/docs/messenger-platform/send-messages/
