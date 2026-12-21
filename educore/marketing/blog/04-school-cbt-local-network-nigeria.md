---
{
  "title": "How to test an offline school CBT on a local network in Nigeria",
  "slug": "school-cbt-local-network-nigeria",
  "meta_description": "Rehearse offline CBT with 30 seats. Test login, saved answers, submission and recovery on a school LAN before scheduling the exam.",
  "example_table": {
    "caption": "Practice run with 30 seats",
    "columns": [
      "Script status",
      "Count",
      "Next step"
    ],
    "rows": [
      [
        "Submitted",
        "28",
        "Match IDs"
      ],
      [
        "Missing",
        "2",
        "Check saves"
      ],
      [
        "Expected",
        "30",
        "Verify all attempts"
      ]
    ]
  },
  "tool_title": "CBT infrastructure planner",
  "tool_help": "Plan a wired lab with one local server and one router connection. Reserve laptops stay unplugged. Count only usable switch ports after inter-switch links. Test the server at the planned load.",
  "product": "cbt-exam-software",
  "calculator": "lab",
  "fields": [
    {
      "label": "Candidates",
      "value": 84
    },
    {
      "label": "Working laptops including reserves",
      "value": 32
    },
    {
      "label": "Reserve laptops",
      "value": 2
    },
    {
      "label": "Usable switch ports",
      "value": 32
    },
    {
      "label": "Paper duration in minutes",
      "value": 60
    },
    {
      "label": "Changeover minutes",
      "value": 15
    }
  ]
}
---

Before running a computer-based test (CBT), rehearse the full exam with every seat occupied. A successful login from the teacher’s laptop tells you little about what will happen when 30 students start together.

[EduCoreNG](https://educoreng.online/) supports supervised local area network (LAN) exams. A LAN connects devices within the school. EduCoreNG supports offline exam delivery on a dedicated, compatible LAN installation. Internet connectivity is required for the online preparation and later cloud synchronization. The school’s ordinary cloud login alone does not provide offline exam delivery.

## How does EduCoreNG offline CBT work?

1. Prepare the exam online and export its LAN exam package before the sitting.
2. Import that package on the dedicated school LAN installation. Use the compatible release and a separate installation for each school.
3. Connect candidates to the local server, test supervised student access and run the examination over the school network.
4. After submission, restore internet connectivity and synchronize completed attempts to the cloud. Compare candidate counts and marks against the local result before publishing grades.

The exported package contains examination data and student information. Keep it and the local server under authorised school control. Test the entire workflow, including disconnection and later synchronization, on fictional accounts before exam day.

## What should a 30-seat rehearsal cover?

Give each laptop a seat number and use 30 fictitious student accounts. Prepare a short test with several objective questions, one image and a theory question. Include an answer key so you can check the results independently.

1. **Start together.** Ask all 30 participants to open the test within the same minute. Note the last seat to load the first question and any missing images.
2. **Check saved work.** On one designated practice laptop, interrupt the connection after answering a question. Reconnect and record which answers remain, how much time is left and whether an invigilator must intervene.
3. **Check local operation.** If offline use is essential, rehearse on an isolated test network without internet access. Check login, question loading, answer saving, submission and retrieval of results.
4. **Finish together.** Compare the list of 30 seats with the submitted attempts. Investigate missing or duplicate attempts before resetting any account.

## What if two scripts are missing?

If 30 candidates sat the test but only 28 submissions appear, compare the candidate list with the saved attempts. A submitted script under the wrong ID and a lost connection require different responses. Keep the affected seats available and document what each device shows before authorising another attempt.

For 84 candidates and 30 working seats, schedule three batches of 30, 30 and 24. Allow time between sittings for [checking submitted scripts](/blog/cbt-script-reconciliation). Use the [batch planner](/blog/cbt-batch-planner) to repeat the calculation if a device fails.

## How do you check objective and theory marks?

Suppose a student earns 32 out of 40 on objective questions and 16 out of 20 on theory. The combined score is 48 out of 60. If the exam contributes 70 marks, the weighted score is 48 ÷ 60 × 70 = **56 out of 70**. With 24 out of 30 for continuous assessment, the term score is **80 out of 100**.

In EduCoreNG, check the objective and theory marks in Score Entry. Make sure theory marking is complete and the exam weighting is applied only once. Your school’s approved assessment policy determines the weights.

## When is the room ready?

Proceed when all seats can submit, every attempt is accounted for and the sample result matches the independent calculation. Record the recovery steps for invigilators. If a seat fails, repeat the rehearsal after correcting the issue.

Explore [EduCoreNG’s CBT exam software](/cbt-exam-software) for supervised exams and score entry, or use the [school software checklist](/blog/best-school-management-software-nigeria) to compare systems.
