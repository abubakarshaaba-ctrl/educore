# Laravel recovery phase 2

## Release decision

Keep PR #176 in draft. This work used Git history and local PHP 8.4 with isolated SQLite. There was no connection to production or hosted staging. No production credentials, school records or backups were used.

## Reconciliation

Compared the 37 non-merge commits from 19f8d44 through 0cdec50. The Node migration and subsequent Android changes removed the Laravel tree in stages. The Laravel application now retains all historical source paths and PR #175’s changes. Database migrations and routes match 19f8d44. Node source, web assets under public/, views and mobile paths match the master snapshot. Node-only features such as the in-memory period selector are not automatically available in Laravel.

| Source | Recovery decision |
| --- | --- |
| PR #173 at 414b489 | Closed without merge. Recovered the compatible enrolment relationship fix and isolated score schema. The payment test also includes the missing soft-delete column. Parent API expansion and push changes remain separate. |
| PR #174 at 87d78b9 | Closed without merge. Contains the native alpha36 project and Codemagic configuration. Preserved separately in Git history. |
| e33fe65 | Contains the Android alpha37 app before 345d2b6 removed its Kotlin sources. Both alpha36 and alpha37 declare version code 57 by default. Check release history and API compatibility before any Android build. |
| master at 0cdec50 | No tracked Kotlin or Dart source. The recovery branch makes no Android source changes. No change to historical Laravel agent push logic. |

## School isolation

Reviewed boot hooks across 150 direct BaseTenantModel subclasses. AssessmentType and StudentClassTransfer now call the base hook to register school filtering. Term and Score also call it. AcademicTrack deliberately shares null-school defaults. Tests exercise its forTenant query and restricted route binding, plus authenticated reads for two schools. This does not establish coverage of every raw query, manually unscoped operation, background worker, or user role.

The enrolment query uses curriculumClassArm, the declared Eloquent relationship. The attendance and timetable records keep their own classArm relationships. No database migration was added. Minimal tests without assessment tables create terms quietly. Full-schema coverage exercises creation events. The cross-school payment callback test now builds a payment attempt linked to the invoice and verifies both callbacks deny access.

## Verification

- At 653ea79, 681 tests and 4,088 assertions ran. 614 passed, 63 failed assertions and four errored. Of 148 previous non-passing cases, 81 passed, 27 moved from setup errors to assertion failures, 36 continued to fail assertions and four continued to error. All 532 previous passes remained green. One new two-school test passed.
- The four errors concern two fixtures using a student status outside the SQLite enum and two student or guardian messaging cases. Review schema compatibility and recipient rules before changing production behavior. Prioritize billing, permissions, and attendance failures before presentation contracts.
- Local staging used a Git export with a generated archive root. The self-deploy sync method copied 1,516 files and zero on repeat. Five model, service and route hashes matched. The sandbox supplied the existing vendor directory, artisan, composer.json and test files separately as these are outside the sync list. A fresh SQLite database applied 191 migrations. Laravel listed 1,257 non-vendor routes and cached Blade views. The staged copy passed 49 tests with 290 assertions.
- The local exercise did not invoke the public deploy trigger, download an archive with host credentials, run live migrations, contact payment providers, distribute APKs or send push notifications.

## Remaining gates

1. Compare deployed app, routes, resources, migrations, config and dependency lockfiles to this branch using a sanitized manifest. Preserve server-only changes. Exclude credentials, logs, uploads and user data.
2. Verify a restorable backup, existing migration ledger, database engine, PHP extensions and dependency compatibility on hosted staging. Verify the existing host deployer can access the renamed repository and accepts the intended release revision before enabling automation.
3. Resolve or explicitly disposition the open tests below. Repeat the role and school checks on hosted staging. Validate rollback before any release.

## Open tests

| Test | Phase 1 | Phase 2 |
| --- | --- | --- |
| `AcademicRepositoryReaderTest::test_inactive_and_school_owned_sources_are_not_exposed_to_readers` | failure | failure |
| `AcademicRepositoryReaderTest::test_school_admin_and_teacher_can_read_and_download_only_active_platform_resources` | failure | failure |
| `BrandedMailContractTest::test_markdown_mail_uses_educore_theme_for_web_and_api_notifications` | failure | failure |
| `BrandedMailContractTest::test_password_reset_notification_has_clear_security_content` | failure | failure |
| `CbtLanParityTest::test_cloud_api_accepts_an_empty_compatible_poll_for_schedule_refresh` | failure | failure |
| `CbtLanParityTest::test_cloud_api_imports_completed_scores_and_integrity_events` | failure | failure |
| `CbtLanParityTest::test_export_contains_current_release_token_exam_snapshot_and_history` | failure | failure |
| `CbtLanParityTest::test_import_rejects_an_outdated_package_before_writing_data` | failure | failure |
| `CbtLanParityTest::test_lan_dashboard_displays_the_compatible_release_and_refresh_action` | failure | failure |
| `CbtLanParityTest::test_student_uses_only_admission_number_on_private_lan_and_is_restricted_to_cbt` | failure | failure |
| `CbtLanParityTest::test_sync_pushes_only_completed_attempts_and_refreshes_cloud_exam_settings` | failure | failure |
| `CurriculumGroundingTest::test_retrieval_combines_platform_and_current_tenant_sources_without_cross_tenant_leakage` | failure | failure |
| `MobileApiRouteContractTest::test_retrofit_interface_covers_every_registered_v1_route` | failure | failure |
| `MobileBootstrapTest::test_subject_teacher_can_open_authorized_cbt_workspace_but_not_finance` | failure | failure |
| `MobileClassWorkspaceTest::test_both_marks_are_required_and_corrections_replace_the_same_daily_row` | error | failure |
| `MobileClassWorkspaceTest::test_teacher_can_correct_an_ended_current_term_but_cannot_mark_outside_it` | error | failure |
| `MobileCommunicationTest::test_messages_support_scoped_compose_reply_attachment_and_participant_access` | failure | failure |
| `MobileLessonRepositoryTest::test_mobile_generation_reuses_the_existing_grounded_planner_and_keeps_target_class` | failure | failure |
| `MobileOperationsTest::test_admin_receives_tenant_scoped_read_first_operations_contracts` | error | failure |
| `MobileParallelCurriculumOperationsTest::test_assigned_subject_teacher_gets_attendance_workspace_without_timetable_management` | error | failure |
| `MobileParallelCurriculumOperationsTest::test_class_teacher_mode_drives_timetable_and_parallel_staff_attendance` | error | failure |
| `MobileParallelCurriculumOperationsTest::test_parallel_attendance_exports_csv_and_pdf_for_authorized_admin` | error | failure |
| `MobileParallelCurriculumOperationsTest::test_parallel_attendance_is_saved_separately_from_conventional_attendance` | error | failure |
| `MobileParallelCurriculumOperationsTest::test_parallel_setup_is_manager_only_and_teacher_navigation_hides_manager_workspaces` | error | failure |
| `MobileParallelCurriculumResultsAdminTest::test_admin_can_review_publish_and_unpublish_parallel_results_on_mobile_api` | error | failure |
| `MobileParallelCurriculumStructureTest::test_admin_can_build_parallel_programme_structure_through_mobile_api` | error | failure |
| `MobileParallelCurriculumStructureTest::test_full_score_permission_does_not_grant_parallel_lifecycle_administration` | error | failure |
| `MobileParallelCurriculumStructureTest::test_parallel_student_finder_can_filter_active_and_inactive_learners` | error | error |
| `MobileParallelSchedulePortalTest::test_parent_can_switch_children_without_parallel_schedule_leakage` | error | failure |
| `MobilePortalAttendanceTest::test_parent_attendance_is_child_and_term_scoped_and_includes_parallel_attendance` | error | failure |
| `ParallelCurriculumDirectoryTest::test_manager_can_generate_arm_specific_and_all_arm_parallel_class_lists` | error | error |
| `ParallelCurriculumDirectoryTest::test_teacher_list_resolves_class_teacher_default_and_arm_override_assignments` | error | failure |
| `ParallelCurriculumExperienceTest::test_termly_and_cumulative_broadsheets_are_print_ready` | failure | failure |
| `ParallelCurriculumLifecycleTest::test_conventional_publication_locks_parallel_class_structure` | error | failure |
| `ParallelCurriculumLifecycleTest::test_parallel_curriculum_workspaces_include_responsive_decongestion_controls` | failure | failure |
| `ParallelCurriculumLifecycleTest::test_parallel_setup_includes_year_12_subjects_still_recorded_in_class_arm_assignments` | error | failure |
| `ParallelCurriculumLifecycleTest::test_parallel_setup_loads_subjects_from_selected_conventional_class_level_even_when_track_rules_differ` | error | failure |
| `ParallelCurriculumLifecycleTest::test_parallel_workspace_paginates_and_server_filters_large_workspace_sets` | error | failure |
| `ParallelCurriculumLifecycleTest::test_published_conventional_result_locks_mapping_configuration` | error | failure |
| `ParallelCurriculumLifecycleTest::test_published_mapping_change_is_rejected_through_web_workflow` | error | failure |
| `ParallelCurriculumPortalAccessTest::test_learner_portal_service_returns_only_the_students_parallel_schedule_and_attendance` | error | failure |
| `ParallelCurriculumPortalAccessTest::test_parallel_student_report_exposes_conventional_report_card_content` | error | failure |
| `ResponsiveLayoutContractTest::test_admissions_surfaces_keep_compact_metrics_and_responsive_actions` | failure | failure |
| `ResponsiveLayoutContractTest::test_primary_shells_keep_mobile_viewport_and_responsive_breakpoints with data set "authentication shell"` | failure | failure |
| `StaffAttendanceParallelReconciliationTest::test_conventional_work_hours_can_differ_by_day_without_hard_coded_times` | error | failure |
| `StaffAttendanceParallelReconciliationTest::test_legacy_parallel_clock_in_reuses_the_shared_qr_timestamp` | error | failure |
| `StaffAttendanceParallelReconciliationTest::test_one_staff_qr_scan_is_evaluated_independently_for_conventional_and_parallel_curricula` | error | failure |
| `StaffAttendanceParallelReconciliationTest::test_shared_scan_on_conventional_off_day_still_feeds_working_parallel_curriculum` | error | failure |
| `StudentMessageAccessTest::test_concerned_student_can_list_open_and_reply_to_their_thread` | error | error |
| `StudentMessageAccessTest::test_linked_parent_can_list_open_and_reply_to_their_childs_thread` | error | error |
| `SuperAdminTenantEditTest::test_platform_settings_use_a_typed_allowlist_and_current_operations_values` | failure | failure |
| `SuperAdminTenantEditTest::test_school_can_estimate_enrollment_and_repair_a_zero_value_invoice` | failure | failure |
| `SuperAdminTenantEditTest::test_school_can_submit_its_own_bank_transfer_reference_only` | failure | failure |
| `TenantAccessEnforcementTest::test_expired_tenant_is_redirected_to_account_status_and_account_status_page_loads` | failure | failure |
| `TenantAccessEnforcementTest::test_verified_impersonation_bypasses_blocked_tenant_access_and_is_audited` | failure | failure |
| `TenantCustomDomainSecurityTest::test_host_password_reset_notification_uses_current_tenant_host` | failure | failure |
| `TenantCustomDomainSecurityTest::test_verified_custom_domain_loads_tenant_landing` | failure | failure |
| `TenantSubscriptionStateTest::test_past_expiry_is_denied_without_grace` | failure | failure |
| `TenantSubscriptionStateTest::test_public_admission_rule_remains_the_tenant_model_rule` | failure | failure |
| `TenantSubscriptionStateTest::test_subscription_expired_status_is_denied` | failure | failure |
| `TimetableWebRenderingContractTest::test_timetable_configuration_supports_weekday_start_and_end_overrides` | failure | failure |
| `TranscriptFilterSmokeTest::test_transcript_filter_view_contains_requested_filters` | failure | failure |
| `AcademicRepositoryQualityServiceTest::test_strong_topic_passes_core_quality_checks` | error | failure |
| `EduCoreRichTextTest::test_plain_text_projection_removes_formatting_markers` | failure | failure |
| `LessonPlanningIntelligenceTest::test_institutional_section_order_omits_entry_behaviour` | failure | failure |
| `MessageThreadViewRegressionTest::test_thread_view_uses_a_safe_nested_class_lookup` | failure | failure |
| `UnifiedSubscriptionBillingTest::test_no_expiry_above_free_and_expired_period_are_denied_until_renewed` | failure | failure |
