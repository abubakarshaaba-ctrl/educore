# EduCoreNG push release checklist

## Deployment prerequisites

- Deploy the backend changes and run the standard non-destructive Laravel migrations.
- Verify production Firebase HTTP v1 service-account credentials and project ID; do not log credential values or tokens. Configure the Firebase web API key, app ID, sender ID and public VAPID key for the same project.
- Confirm both same-origin worker URLs return JavaScript: `/agent-chat-notifications/sw.js` and `/school-push-notifications/sw.js`.
- Confirm Laravel's scheduler is running every minute. System Health reports the chat, agent activity and school browser dispatchers. On staging, run `php artisan agents:send-chat-push`, `php artisan agents:send-activity-push` and `php artisan schools:send-web-push` against test accounts only.
- Keep the Android release connected to the same Firebase project. The APK subscribes to the app update topic on launch and token renewal. Do not send a production release broadcast just to test.
- Older undelivered raw VAPID queue entries are not replayed; users must explicitly enable modern browser alerts. Parents and students continue to use their authenticated web portals.

## Controlled receipt tests

Use two test agents, a test Super Admin and a test school with separate staff/parent/student accounts; do not broadcast to real users.

1. Enable agent notifications in the browser and Android; send one private and one group message from another account. Verify sender exclusion, addressed recipient(s), one alert per message, correct chat on tap, no navigation on receipt.
2. Publish a test agent announcement to active agents; approve a test commission and record a test payout in the isolated test environment. Verify opted-in active agent notifications navigate to Announcements or Earnings. No financial amount is exposed in the browser notification.
3. In the school browser, use the self-test button on each opted-in role; verify Firebase acceptance and actual display. Test school announcements, messages, calendar notices, student absence and exam supervision with the correct audience. Check another school and unrelated parents receive nothing.
4. Confirm message alerts open the authorized thread; browser notifications contain generic text. Verify portal logout and disable remove the current browser binding. Switch accounts on the same browser and verify old notifications are not dispatched to the new school.
5. Verify retry behavior using test transport failures and the outbox counts. Confirm definitively unregistered tokens are removed, transient failures are retried, and stale events are discarded.
6. Test Android notification receipt in foreground, background, and ordinarily closed state; permission refusal must be respected. A force-stopped app is not guaranteed delivery. Test update version gating using a staged higher version, not the live broadcast topic.
7. Review System Health for recent scheduler runs, last Firebase acceptance, pending queues and delivery failures. Firebase acceptance alone is not evidence of physical device display.

## Local checks

`php artisan test --filter=PushNotificationPayloadTest`, `php artisan test --filter=PushRegistrationTest`, the existing AgentChat tests and `node tests/js/push-workers.test.cjs` are relevant backend checks. Run the Android unit tests and signed build before publishing.
