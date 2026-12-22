# Parent portal and school notifications

Review the Android client together with [API PR #173](https://github.com/abubakarshaaba-ctrl/educore/pull/173). The client uses the existing school account API. The separate legacy parent sign-in opens the website. The debug APK uses the preview application ID and defaults to the production API. Use test accounts only. To test unreleased API changes, build with `-PEDUCORE_API_BASE_URL=https://your-test-host/api/v1/` and a matching Firebase configuration.

## Device checks before release

1. Sign in with a test parent linked to two pupils. Switch children and confirm the displayed names, attendance, results, timetable, fees and payment history belong to the selected child. Check that staff tools are absent.
2. From Children, open the report PDF and fee payment pages. Verify the browser opens the correct child. Use a sandbox payment gateway only. Return and refresh. Check that a revoked link can no longer open that child's records.
3. Test messages with an attachment, calendar events, announcements and read state. Publish a test result and settle a sandbox payment. Confirm a single alert per eligible device and check tap destinations. Resend the same event and check that it replaces the earlier notification.
4. On two devices, test school alerts in foreground, background and after process termination. Check denied permission, school notifications disabled, network recovery and token rotation. Sign out and sign in as another user on the same phone. A delayed alert for the first account must not appear.
5. Check agent and super-admin chat previews, grouping, receipts, sign-out and tap routing on the existing notification channel. Verify school notification preferences do not affect agent delivery.
6. Check sign-in, the navigation drawer, child selector, fee amounts, inbox and agent workspaces at normal and enlarged Android font sizes in light and dark themes on a narrow phone. Confirm long names wrap or truncate without obscuring controls.

## Type scale

Use MaterialTheme.typography roles for all Compose text. Body text uses regular weight. Headings and labels use medium. Keep sizes in sp and make layout space for Android font scaling. Adjust the shared scale in EduCoreTheme.kt when a change applies across screens.

## Parent layout follow-up (physical device)

- Open the parent drawer in light and dark appearance, with regular and enlarged system fonts. The active route should be highlighted, the school and account shown above the links, and the system icons legible. Scroll to reach sign-out.
- Toggle School notifications off/on using both the track and the text row. Off uses a visible light thumb and slate track/border; On uses a gold track and dark thumb. The switch must announce its state through accessibility services. Verify permission handling and persisted preference after relaunch.
- Test every quick-access tile and menu destination using the same test account. Switch between children on overview, fees, results, attendance and timetable; ensure the selected full name and correct child-specific records are shown. Check larger font and narrow screen, light/dark appearance, and all existing actions.
- Repeat agent notification delivery and chat smoke checks (agent screens/push code are unchanged). Confirm parent and agent alert preferences remain independent.

## Cross-account compact layout follow-up

- On 320, 360 and 480 dp screens compare the common staff/parent drawer widths with the prior build. Default width is 75% of the window capped at 288 dp; enlarged font settings use 82% capped at 320 dp. The drawer must remain scrollable and every destination reachable; navigation rows remain at least 48 dp high and expand for wrapped labels.
- Check the high-contrast school-notification control in both staff and parent accounts, including persisted state, OS permission and accessible label. Verify system-bar icon contrast while the drawer opens/closes.
- Test all permitted account destinations including parent child selector, school fees, results, staff attendance clock-in/out, conventional and parallel programmes, academic tools and messages. Layout density must not affect calculations, permissions or API calls.
- Test the agent and super-admin compact bottom navigation, including unread chat count, disabled controls during loading, and profile/settings actions. Verify agent private/group chat, attachments, receipts and notification delivery in foreground, background and after app termination.
- Test sign-in and account selection at normal/enlarged font sizes, light and dark themes, with keyboard shown. Ensure the account selector and form controls remain accessible.
- Confirm progress bars correspond only to reported attendance sessions and active-agent counts. Labels/counts must remain visible, and narrow/large-font layouts must wrap instead of clipping.
