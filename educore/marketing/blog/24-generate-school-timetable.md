---
{
  "title": "How to generate a school timetable automatically",
  "slug": "generate-school-timetable",
  "meta_description": "Check class periods, teacher workload, double lessons and room availability before generating a weekly school timetable in EduCoreNG.",
  "product": "school-timetable-software",
  "example_table": {
    "caption": "Example weekly timetable check",
    "columns": [
      "Allocation",
      "Required",
      "Available"
    ],
    "rows": [
      [
        "JSS 2 periods",
        "44",
        "38"
      ],
      [
        "Teacher periods",
        "35",
        "32"
      ]
    ]
  },
  "tool_title": "Weekly class timetable generator",
  "tool_help": "Enter one subject and its weekly periods per line, separated by a comma. Only count teaching slots. This single-class draft spreads subjects across consecutive days starting Monday. Check room and teacher availability separately.",
  "planner": "week",
  "fields": [
    {
      "label": "Teaching days (1–7)",
      "value": 5
    },
    {
      "label": "Periods per day (1–16)",
      "value": 6
    },
    {
      "label": "Subject, periods per week",
      "value": "English, 5\nMathematics, 5\nBasic Science, 4\nSocial Studies, 3\nFrench, 3\nICT, 3\nBusiness Studies, 3\nAgriculture, 3"
    }
  ]
}
---

To generate a weekly school timetable, define the school day, remove breaks and assemblies, assign subjects and teachers, then enter the number of lessons each class needs. Generate a draft and check it from the class, teacher and room perspectives before publishing.

## Can the lessons fit?

A JSS 2 class has eight teaching periods per day for five days, giving 40 slots after breaks. Assembly and clubs take two of those slots, leaving **38 for subjects**.

English needs five periods, Mathematics five, Basic Science four and ten other subjects three each. That makes 44 periods. The timetable is six periods short. Reordering lessons cannot remove the shortfall. Review the school day and approved allocations with the academic head before generating again.

## What if the class fits but the teacher does not?

One teacher covering seven classes for five periods each needs 35 slots. If the teacher has only 32 available, reassign at least three periods to a qualified colleague or review availability. Check the [teacher workload example](/blog/teacher-workload-timetable).

## How does EduCoreNG generate a lesson timetable?

Configure teaching days, opening and closing times, breaks and period length. Assign subjects and teachers, set the required weekly frequencies and double-period rules, then generate the timetable for the class and academic session. Review the generated and skipped-period counts, open the teacher view and resolve shared teacher or room constraints. Keep a copy before overwriting an existing timetable.

## How do we check the generated draft?

- Count a double lesson as two periods and make sure both fit before a break.
- Read the science laboratory timetable across all classes. Two teachers can be free while the same lab is already booked.
- For conventional and parallel programmes, check the availability of shared teachers across both schedules.
- Review unplaced lessons, correct the underlying constraint and generate a fresh draft. Compare the totals with the original subject allocation.

Use the [period calculator](/blog/school-period-calculator) before setting up [lesson timetables](/school-timetable-software). For exam week, use a [separate paper and session plan](/blog/exam-timetable-clashes).
