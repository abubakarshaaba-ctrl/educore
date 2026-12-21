---
{
  "title": "How to allocate exam supervision duties fairly",
  "slug": "exam-supervision-roster",
  "meta_description": "Build an invigilation roster using available staff, hall coverage and minutes of supervision. Work through a duty swap without leaving a room uncovered.",
  "product": "exam-timetable-generation",
  "example_table": {
    "caption": "Illustrative supervision swap",
    "columns": [
      "Staff",
      "Before",
      "After"
    ],
    "rows": [
      [
        "Teacher A",
        "240 min",
        "180 min"
      ],
      [
        "Teacher B",
        "120 min",
        "180 min"
      ],
      [
        "Teacher C",
        "180 min",
        "180 min"
      ]
    ]
  },
  "tool_title": "Exam supervision planner",
  "tool_help": "Staff codes run from T1 upwards. Use one line per non-overlapping sitting. Enter a unique sitting label, minutes, supervisors needed and optional unavailable codes, separated by commas. Combine simultaneous rooms in one sitting. Assign the resulting pool to rooms after checking restrictions.",
  "planner": "roster",
  "fields": [
    {
      "label": "Available staff pool size (1–100)",
      "value": 6
    },
    {
      "label": "Sitting, minutes, duties, unavailable codes",
      "value": "Mon AM, 120, 5, T6\nMon PM, 60, 3, T1 T2\nTue AM, 90, 4\nTue PM, 60, 4, T4"
    }
  ]
}
---

Start with the number of invigilators needed in each room for each sitting. Exclude unavailable staff, check for simultaneous duties and compare total supervision minutes as well as the number of assignments.

## How many supervisors does a sitting need?

In this example the school assigns three supervisors to the auditorium and one to each of two classrooms. That requires **five staff at the same time**. If one of five available teachers must also run the CBT lab, the roster is one person short. Find cover or change a sitting before publishing.

These staffing levels are illustrative. Use the requirements for the particular examination.

## Why equal duty counts can be unfair

Three teachers each receive two duties on separate days.

- Teacher A has two 120-minute papers, totalling 240 minutes.
- Teacher B has two 60-minute papers, totalling 120 minutes.
- Teacher C has one of each, totalling 180 minutes.

The total is 540 minutes, so the average is **180 minutes per teacher**. Swapping one long paper from A for one short paper from B brings all three to 180 minutes, provided each can attend the replacement sitting.

## Can EduCoreNG automate exam supervision allocation?

Yes. Once the exam period and timetable are prepared, select the active staff pool and generate supervision assignments. Inspect any unassigned sittings, correct coverage and publish only after the exam officer checks dates, venues and staff availability. Staff can view their published duties in the EduCoreNG app. This automates roster allocation; school staff still supervise exams in person. Use the public calculator above to compare supervision minutes separately.

## How should we check a swap?

Confirm availability, subject restrictions, room location and time between duties. Check both rooms after the change and tell both staff members which version of the roster applies. Where duties cannot be equal, record the reason and consider it when allocating the next round.

First [check the paper timetable for clashes](/blog/exam-timetable-clashes). Then use [EduCoreNG exam supervision](/exam-timetable-generation) to assign staff and review uncovered papers. The minutes comparison is a separate review the exam officer can perform.
