# EduCoreNG website analytics

## Access and rollout

After merging and deploying the web release, run the normal Laravel migration step. The additive migration creates only the `marketing_analytics_daily` aggregate table. Super administrators can open **Platform tools → Website Analytics** at `/super/website-analytics`. No Android build, public tracking script, new browser cookie, or paid service is needed. Set `MARKETING_ANALYTICS_ENABLED=false` and refresh cached configuration to pause collection without deleting historical counts.

The collector is attached only to public website routes and runs on the exact official hostname (including its www alias). It does not run in school workspaces, staff/student/parent portals, agent dashboards, private platform pages or mobile API routes. Analytics failures are fail-open. The visit marker uses the existing Laravel session and only contains the Lagos date, a fixed source category and conversion flags. The database contains only the day, channel, allowlisted event, canonical public path (for page views), and aggregate count. No unique visitor ID or personal data fields are stored. Known automated user agents, prefetches, unsuccessful page requests, HEAD, DNT and GPC are excluded. Server-side collection cannot detect every bot, and concurrent session requests or blocked cookies can affect estimates.

## Metrics

- **Daily browser visits:** approximately one per existing web browser session per Lagos date after a successful public HTML request. It is not a monthly unique person count.
- **Page views:** successful public HTML requests including reloads. No query strings/fragments are saved.
- **School and agent form views:** successful GET requests for the respective public registration form, including repeat visits.
- **Schools registered / agent applications:** successful durable creations at the web registration controller. Agent applications are pending approval; they are not active agent approvals. Administrative and app API creations are excluded.
- **Conversion:** distinct tracked same-day visits that have completed the corresponding registration / measured visits. Successful registrations that lack a same-day measured visit are counted separately as registrations and do not inflate the conversion numerator.
- **APK requests:** successful initial APK delivery requests, not completed downloads or app installations. Resumed byte ranges starting after byte zero are excluded.
- **WhatsApp clicks:** redirects using the fixed published business-number link. They are not messages sent or enquiries received.
- **Traffic source:** first recognised category of each daily visit, or classified request source if an action has no matching visit. Sources are referral-host or approved UTM categories, not independently verified acquisition claims. Missing or stripped referrers are Direct / unknown.

Public website analytics records traffic after deployment only. Search impressions, clicks, average position and AI citations must still be measured through Google Search Console and Bing Webmaster Tools. Paid subscription attribution and revenue by campaign are not implemented. The Platform Analytics and billing screens remain unchanged.

## Campaign links

Use fixed source labels on links to the public homepage. Never put names, school identifiers, phone numbers, or account information in UTM values. Examples (not published or sent by this change):

- Facebook paid ad: `https://educoreng.online/?utm_source=facebook&utm_medium=paid_social`
- WhatsApp status: `https://educoreng.online/?utm_source=whatsapp&utm_medium=social`
- LinkedIn post: `https://educoreng.online/?utm_source=linkedin&utm_medium=social`

Keep campaign source names consistent. Unrecognised UTM source values are not retained. The existing referral-code flow is independent; the analytics category "Referral link (unverified)" is not proof that a registered school was credited to an agent.

## Verification

Run `php artisan test --filter=MarketingAnalyticsTest` and the existing public page, registration, and access-control tests from the Laravel application directory. After deployment, confirm the dashboard loads for a super administrator, a controlled public visit appears, and a tenant account cannot access the dashboard. Do not create fictitious schools or agent accounts in production to test conversion. The test suite exercises conversion hooks with a test database.
