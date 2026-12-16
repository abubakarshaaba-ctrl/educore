---
{
  "slug": "school-period-calculator",
  "title": "How many teaching periods fit into a school day?",
  "meta_description": "Calculate full periods and spare minutes after assembly, breaks and transitions.",
  "product": "school-timetable-software",
  "calculator": "periods",
  "fields": [
    {
      "label": "Minutes from opening to close",
      "value": 360
    },
    {
      "label": "Assembly and breaks",
      "value": 60
    },
    {
      "label": "Lesson minutes",
      "value": 40
    },
    {
      "label": "Minutes between lessons",
      "value": 5
    }
  ]
}
---

From 8 am to 2 pm there are 360 minutes. Set aside 20 minutes for assembly and 40 for breaks. With 40-minute lessons and five minutes between lessons, six periods use 265 minutes including transitions. The remaining **35 minutes** cannot accommodate a seventh lesson and transition.

## Check fixed breaks separately

The calculator treats available teaching time as one block. A fixed break can divide spare minutes between morning and afternoon, making the actual timetable tighter. Check each block independently where lessons may not cross a break.

When transitions are already included in the advertised lesson length, set the transition field to zero.
