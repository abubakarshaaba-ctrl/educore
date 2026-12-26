---
{
  "title": "How to track school staff attendance with QR codes",
  "slug": "staff-attendance-qr-code",
  "meta_description": "Set up school arrival and departure checks, reconcile offline scans and resolve missing clock-outs before preparing a monthly staff attendance report.",
  "product": "staff-attendance-management",
  "example_table": {
    "caption": "Example end-of-day check",
    "columns": [
      "Register",
      "Staff",
      "Missing scans"
    ],
    "rows": [
      [
        "Both scans",
        "21",
        "0"
      ],
      [
        "Arrival only",
        "2",
        "2"
      ],
      [
        "No scans",
        "1",
        "2"
      ]
    ]
  },
  "tool_title": "Staff attendance calculator",
  "tool_help": "Count each expected staff member once. Exclude approved days off. Resolve pending offline entries before treating missing scans as absences.",
  "calculator": "staff",
  "fields": [
    {
      "label": "Staff expected",
      "value": 24
    },
    {
      "label": "Both scans",
      "value": 21
    },
    {
      "label": "Arrival only",
      "value": 2
    },
    {
      "label": "Departure only",
      "value": 0
    }
  ]
}
---

A school can track staff attendance by recording a QR scan on arrival and another on departure. In EduCoreNG, staff use the Android app. Administrators review the scans against the school’s working hours and check exceptions before closing the register.

## What should the school check first?

1. Confirm the school’s opening and closing times, assigned workdays and location settings.
2. Test with two authorised staff accounts. Ask each person to scan the school code on arrival and check that each entry appears against the right name.
3. Repeat on departure. Check that the two events appear on the same working day.
4. Rehearse a scan without internet access, reconnect and confirm that the entry syncs before treating a scan as missing.

## What does an incomplete register look like?

Suppose 24 staff are expected. At closing, 21 have both scans, two have only an arrival and one has neither scan. There are **four missing scans** out of 48 expected events. Three people need follow-up.

If one pending departure syncs, the missing count falls to three. For the remaining records, check approved leave, duty away from school and device issues. A missing scan alone cannot tell you why a person was away.

## How do we verify the monthly staff attendance report?

Select the same test staff member and month in the daily register and monthly report. For a fictional five-day working week with four complete arrival/departure pairs and one arrival only, expect nine of ten scans and one missing departure. Check the offline queue for the missing event; if the departure was genuinely missed, follow the school’s authorised correction process. Reconcile approved leave and actual workdays before closing the report. Do not count incomplete scan pairs as full-day absences automatically.

## Does scanning also mark the teacher’s class present?

No. The [staff register](/staff-attendance-management) records the employee’s attendance. Class teachers separately record pupils’ morning and afternoon marks. See [how to calculate pupil attendance](/blog/termly-student-attendance).

Keep staff reports with authorised managers. Give staff a way to flag mistakes before the monthly review.
