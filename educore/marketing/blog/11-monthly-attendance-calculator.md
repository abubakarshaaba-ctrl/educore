---
{
  "slug": "monthly-attendance-calculator",
  "title": "How to calculate monthly attendance across unequal weeks",
  "meta_description": "Combine pupil sessions across short weeks, closures and late admissions using a weighted attendance calculation.",
  "product": "student-attendance-software",
  "calculator": "ratio",
  "fields": [
    {
      "label": "Pupil sessions attended",
      "value": 390
    },
    {
      "label": "Pupil sessions expected",
      "value": 420
    }
  ]
}
---

A class records 270 of 300 possible sessions in one week and 120 of 120 in a shorter week. Averaging 90% and 100% gives 95%, but the combined register shows **390 out of 420**, or 92.86%. The longer week should contribute more.

## Build the monthly total

For each open session, count pupils expected and pupils present. Exclude officially cancelled sessions and dates before a pupil joined. Resolve blanks before treating the register as final.

Add all present counts and all expected counts separately. One pupil attending morning and afternoon contributes two sessions where the school uses a twice-daily register.
