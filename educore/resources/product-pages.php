<?php

return [
    'school-management-software-nigeria' => [
        'guides' => [
            'free-school-management-software-nigeria' => 'Free school management software in Nigeria: what does a small school get?',
            'school-management-software-cost-nigeria' => 'How much does school management software cost in Nigeria?',
        ],
        'resource' => ['slug' => 'school-software-pilot', 'label' => 'Plan a school pilot'],
        'label' => 'School management',
        'title' => 'School management software for Nigerian schools',
        'description' => 'EduCoreNG is school management software for Nigerian primary and secondary schools, integrating admissions, staff and student attendance, fees, timetables, CBT and report cards.',
        'example' => 'Following one JSS 1 student',
        'story' => 'The admissions officer enrols a learner in JSS 1B. The bursar checks the learner’s invoice, the class teacher marks attendance and subject teachers enter scores. At term end, the parent checks the published result through the portal.',
        'steps' => [
            [
                'Admit the learner',
                'Confirm the application number, guardian details and class placement before handing the record to the academic office.',
            ],
            [
                'Run the term',
                'Assign teachers, prepare the timetable and compare the attendance register with the class list.',
            ],
            [
                'Close the term',
                'Review missing marks and outstanding balances separately. Publish results after academic review.',
            ],
        ],
        'questions' => [
            [
                'How is EduCoreNG priced?',
                'EduCoreNG offers all features free within its active-student limit. Once the school exceeds the limit, the termly rate applies to every active student. Use the pricing section on educoreng.online for the current limit and rate, then check connectivity, devices and training costs separately.',
            ],
            [
                'How can a private school test EduCoreNG?',
                'Bring a sample timetable, a blank report card and a fee schedule. Fictional learner names are enough to test a complete term.',
            ],
        ],
        'guide' => 'best-school-management-software-nigeria',
        'related' => [
            'online-school-admissions',
            'school-fees-management',
            'staff-attendance-management',
            'school-timetable-software',
            'exam-timetable-generation',
        ],
    ],
    'school-fees-management' => [
        'resource' => ['slug' => 'school-fee-reconciliation', 'label' => 'Reconcile school fees'],
        'label' => 'School fees',
        'title' => 'School fee management and online payments in Nigeria',
        'description' => 'Issue term invoices, record instalments and check outstanding school fees in EduCoreNG. Schools can also configure online payments for eligible invoices.',
        'example' => 'Two transfers, one invoice',
        'story' => 'A learner owes ₦95,000. The bursar confirms a ₦50,000 transfer and later a ₦30,000 payment. The family now owes ₦15,000. Keeping both entries lets the bursar trace each receipt to a bank credit.',
        'steps' => [
            [
                'Prepare invoices',
                'Check the class, term and fee items. Confirm optional services such as transport before billing.',
            ],
            [
                'Choose how to collect',
                'Use a configured online gateway where available or record verified payments received through the school’s usual channels.',
            ],
            [
                'Review balances',
                'Match each payment reference to its invoice before following up with the guardian about the remaining amount.',
            ],
        ],
        'questions' => [
            [
                'Can parents pay online?',
                'Where the school has enabled a supported payment gateway, parents can open an eligible invoice in the portal and follow the payment link.',
            ],
            [
                'What if a transfer is still pending?',
                'Check the bank or gateway record first. Avoid recording a second payment until you know whether the original transaction settled.',
            ],
        ],
        'guide' => 'school-fee-management-software-nigeria',
        'related' => [
            'parent-student-portal',
            'online-school-admissions',
        ],
    ],
    'student-attendance-software' => [
        'guides' => [
            'termly-student-attendance' => 'How to calculate average attendance for the term in Nigeria',
        ],
        'resource' => ['slug' => 'monthly-attendance-calculator', 'label' => 'Calculate monthly attendance'],
        'label' => 'Student attendance',
        'title' => 'Student attendance tracking software for Nigerian schools',
        'description' => 'Mark morning and afternoon attendance, identify missing entries and review weekly class records in EduCoreNG before following up with families.',
        'example' => 'A missed afternoon',
        'story' => 'A pupil attends five mornings and four afternoons in an ordinary five-day week. The register shows nine of ten sessions attended. A daily tick alone would miss the afternoon absence.',
        'steps' => [
            [
                'Open the assigned class',
                'Check the class list against new admissions and transfers before taking the first register.',
            ],
            [
                'Record each session',
                'Choose Present or Absent independently for the morning and afternoon, then save the class register once.',
            ],
            [
                'Review the week',
                'Check blank entries before acting on an absence. Compare recurring missed sessions with the timetable and contact guardians privately.',
            ],
        ],
        'questions' => [
            [
                'How should a school closure be counted?',
                'Exclude a cancelled session from the expected total. A pupil who misses a scheduled session is a different case.',
            ],
            [
                'Can a teacher distinguish a missing entry from an absence?',
                'Use an explicit attendance status for each expected session. Review any unmarked session with the class teacher before calculating the percentage.',
            ],
        ],
        'guide' => 'school-attendance-register-nigeria',
        'related' => [
            'school-timetable-software',
            'parent-student-portal',
        ],
    ],
    'online-school-admissions' => [
        'resource' => ['slug' => 'school-admission-capacity', 'label' => 'Calculate admission capacity'],
        'label' => 'Admissions',
        'title' => 'Online school admissions for Nigerian schools',
        'description' => 'Collect applications, track applicants and enrol successful candidates with EduCoreNG. Follow the process from application number to class placement.',
        'example' => 'A parent submits twice',
        'story' => 'A parent sees a poor connection after submitting an application. Before asking the family to start again, the admissions officer looks up the application number and checks the existing record.',
        'steps' => [
            [
                'Receive applications',
                'Direct families to the school’s application portal and ask them to keep their application number.',
            ],
            [
                'Review candidates',
                'Check the submitted details and organise the entrance assessment where the school requires one.',
            ],
            [
                'Enrol successful applicants',
                'Confirm the admission decision, issue the admission letter and verify class placement and guardian details.',
            ],
        ],
        'questions' => [
            [
                'Does an application number mean admission is confirmed?',
                'No. It identifies the application. The family should wait for the school’s admission decision.',
            ],
            [
                'How can we test the process before opening admissions?',
                'Submit a fictitious application from a phone. Have the admissions officer retrieve it, record a decision and check the enrolled class list.',
            ],
        ],
        'guide' => 'online-school-admission-portal-nigeria',
        'related' => [
            'cbt-exam-software',
            'school-fees-management',
        ],
    ],
    'cbt-exam-software' => [
        'label' => 'CBT exams',
        'title' => 'CBT exam software for Nigerian schools',
        'description' => 'Run supervised computer-based tests with objective and theory questions in EduCoreNG. Review marking, local network setup and transfer to Score Entry.',
        'example' => 'One paper with two marking methods',
        'story' => 'A Biology paper has 40 objective marks and 20 theory marks. A candidate earns 32 and 16 respectively. The teacher checks the combined 48 out of 60 before applying the school’s exam weighting.',
        'steps' => [
            [
                'Build the paper',
                'Set the questions, answer key and marks. Let a second teacher review the marking scheme.',
            ],
            [
                'Rehearse the sitting',
                'Use test accounts on every planned device. Confirm that students can sign in, save answers and submit over the intended network.',
            ],
            [
                'Complete marking',
                'Review automatic objective scores, mark theory responses and confirm the combined score in Score Entry.',
            ],
        ],
        'questions' => [
            [
                'Can we run CBT on a local network?',
                'Yes, with a dedicated EduCoreNG LAN installation. Export the exam package online, import it into the compatible school LAN installation, run the supervised sitting locally and synchronize submitted attempts to the cloud when internet access returns. Rehearse this workflow on the planned devices before exam day.',
            ],
            [
                'Is this an official JAMB examination system?',
                'This page describes exams organised by your school. It does not claim JAMB accreditation or authorisation to deliver UTME.',
            ],
        ],
        'guide' => 'school-cbt-local-network-nigeria',
        'related' => [
            'exam-timetable-generation',
            'school-result-management',
            'school-timetable-software',
        ],
    ],
    'parent-student-portal' => [
        'resource' => ['slug' => 'parent-portal-rollout', 'label' => 'Plan a parent portal rollout'],
        'label' => 'Parent and student portals',
        'title' => 'Parent and student portal software for schools',
        'description' => 'Give families access to school information through EduCoreNG. Parents can check published reports and eligible invoices while students use their own accounts.',
        'example' => 'A family with two children',
        'story' => 'Before releasing reports, use a test guardian linked to two learners. Switch between the learners and confirm that each child’s class, term and report match the selected record.',
        'steps' => [
            [
                'Link the right records',
                'Check guardian details during enrolment. Confirm which children belong to the account before sharing access.',
            ],
            [
                'Check the student view',
                'Sign in with a test student and verify what the school has made available for that class.',
            ],
            [
                'Check the parent view',
                'Open a published report and inspect an invoice. Confirm the selected learner before downloading or making a payment.',
            ],
        ],
        'questions' => [
            [
                'Why might a report be missing?',
                'Check the selected child, academic session and term. Ask the school to confirm that it has published the report.',
            ],
            [
                'Should a family share one student login?',
                'Use the assigned parent and student accounts separately. Contact the school if the linked learners or access permissions look wrong.',
            ],
        ],
        'guide' => 'online-school-admission-portal-nigeria',
        'related' => [
            'school-result-management',
            'school-fees-management',
        ],
    ],
    'school-result-management' => [
        'guides' => [
            'report-card-average' => 'How to calculate a student’s report card average',
            'student-promotion-calculator' => 'How to check a student promotion decision',
        ],
        'resource' => ['slug' => 'weighted-exam-score-calculator', 'label' => 'Calculate weighted exam scores'],
        'label' => 'Results and reports',
        'title' => 'School result management and report cards in Nigeria',
        'description' => 'Combine continuous assessment and exam marks, review term results and prepare report cards for Nigerian schools with EduCoreNG.',
        'example' => 'From raw exam score to term total',
        'story' => 'A school assigns 30 marks to continuous assessment and 70 to the exam. A learner earns 24 out of 30 and 48 out of 60. The exam contributes 56 marks, giving a term total of 80 out of 100.',
        'steps' => [
            [
                'Confirm the assessment plan',
                'Check the subject list, maximum marks and grading scale for the class before teachers enter scores.',
            ],
            [
                'Review exceptions',
                'Investigate missing marks, exemptions and unexpected zeros. Compare one weighted CBT result with a manual calculation.',
            ],
            [
                'Publish the report',
                'Review a sample report card for the correct session and term. Confirm that parents can open the released report.',
            ],
        ],
        'questions' => [
            [
                'Does every school use a 30/70 split?',
                'No. The example illustrates one marking policy. Use the approved weights for each assessment.',
            ],
            [
                'How can we avoid weighting a CBT score twice?',
                'Check whether Score Entry already shows the converted exam mark. In this example, 56 is already the contribution out of 70.',
            ],
        ],
        'guide' => 'school-cbt-local-network-nigeria',
        'related' => [
            'cbt-exam-software',
            'parent-student-portal',
        ],
    ],
    'staff-attendance-management' => [
        'guides' => [
            'staff-attendance-qr-code' => 'How to track school staff attendance with QR codes',
        ],
        'label' => 'Staff attendance',
        'title' => 'School management software with staff attendance',
        'description' => 'Use EduCoreNG to record staff arrival and departure by QR code, review attendance by date and check monthly records for teachers and other staff.',
        'example' => 'A missing clock-out',
        'story' => 'A teacher signed in at 7:35 am, but the register has no departure time. Check for an offline scan and confirm the time with the teacher before closing the monthly report.',
        'steps' => [
            ['Set attendance hours', 'Confirm the expected arrival and closing times. Check the location settings where staff will scan the school QR code.'],
            ['Record both scans', 'Staff use the Android app to scan on arrival and again before leaving. Check that offline records have synced once the connection returns.'],
            ['Review exceptions', 'Compare the daily register with approved leave and any pending scans. Resolve missing entries before sharing the monthly summary.'],
        ],
        'questions' => [
            ['Does a staff scan mark pupils present?', 'No. Class teachers record pupil attendance separately for the morning and afternoon. A staff scan records only the staff member’s own attendance.'],
            ['What should we test in a school management system with staff attendance?', 'Use test staff accounts to record a normal arrival and departure, a missing departure and a scan without internet. Check pending offline uploads, then compare the daily entries with the monthly report. Keep approved leave and missing scans distinct from confirmed absence.'],
        ],
        'guide' => 'school-software-pilot',
        'related' => ['student-attendance-software', 'school-timetable-software', 'school-management-software-nigeria'],
    ],
    'exam-timetable-generation' => [
        'guides' => [
            'exam-timetable-clashes' => 'How to generate an exam timetable without clashes',
            'exam-supervision-roster' => 'How to allocate exam supervision duties fairly',
        ],
        'resource' => ['slug' => 'cbt-script-reconciliation', 'label' => 'Reconcile CBT scripts'],
        'label' => 'Exam timetable and supervision',
        'title' => 'Exam timetable generation and exam supervision',
        'description' => 'Schedule papers by class, date and session in EduCoreNG. Assign invigilators, check for uncovered sittings and share the exam timetable with staff.',
        'example' => 'Three papers, two supervisors',
        'story' => 'JSS 1, JSS 2 and JSS 3 each have a paper on Monday morning. With only two available invigilators, one sitting needs cover. Add another available staff member or move a paper to a free session.',
        'steps' => [
            ['Count available sessions', 'List the exam dates and sessions. Five days with two sessions each give a class ten slots. A class with eleven papers needs another slot.'],
            ['Generate the exam timetable', 'Check the subjects assigned to each class and review any papers left out. Finalise the timetable before assigning supervisors.'],
            ['Plan exam supervision', 'Select the staff pool and generate assignments. Review uncovered papers and distribute the duty roster alongside the final timetable.'],
        ],
        'questions' => [
            ['Can one teacher supervise two papers at the same time?', 'The generated supervision plan avoids assigning the same person twice on the same date and session. It favours staff with fewer duties and avoids the subject teacher when another suitable person is available. Check any uncovered sittings and review the roster before publishing to staff. The assignment tool does not replace in-person invigilators.'],
            ['What happens if we regenerate the timetable?', 'Generating a new timetable replaces the previous entries and clears their supervisor assignments. Save a copy of the old roster first, then generate and review supervision again.'],
        ],
        'guide' => 'cbt-batch-planner',
        'related' => ['school-timetable-software', 'cbt-exam-software', 'school-result-management'],
    ],
    'school-timetable-software' => [
        'guides' => [
            'generate-school-timetable' => 'How to generate a school timetable automatically',
        ],
        'resource' => ['slug' => 'school-period-calculator', 'label' => 'Calculate teaching periods'],
        'label' => 'Timetables',
        'title' => 'School management software with timetable generation',
        'description' => 'Plan weekly lessons in EduCoreNG. School timetable generation uses periods, breaks and teaching assignments to build a schedule you can check by class and teacher.',
        'example' => 'One teacher, two classes',
        'story' => 'A Biology teacher handles SS 1 and SS 2. Both classes need a double period in the laboratory. Allocate separate slots and check the teacher and room across both classes before printing.',
        'steps' => [
            [
                'Set the school day',
                'Enter opening and closing times, period length and breaks. Count the periods that remain available each week.',
            ],
            [
                'Assign teaching time',
                'Match subjects to teachers and classes. Specify lesson frequency and where double periods are needed.',
            ],
            [
                'Review the draft',
                'Generate a timetable and inspect the class and teacher views. Adjust conflicts before circulating the final version.',
            ],
        ],
        'questions' => [
            [
                'Can we prepare a separate exam timetable?',
                'Yes. Use the exam timetable for papers and sittings, then review hall availability and supervision separately.',
            ],
            [
                'How can a school management system with timetable generation help us spot overload?',
                'EduCoreNG generates a draft by class and reports skipped periods caused by clashes. Compare requested periods with actual capacity, review the class and teacher views, and check teachers and rooms shared across classes before publishing.',
            ],
        ],
        'guide' => 'teacher-workload-timetable',
        'related' => [
            'exam-timetable-generation',
            'staff-attendance-management',
            'student-attendance-software',
            'islamic-school-management',
        ],
    ],
    'islamic-school-management' => [
        'label' => 'Islamic schools',
        'title' => 'School management software for Islamic schools',
        'description' => 'Manage conventional and Islamic studies alongside each other in EduCoreNG with separate schedules, teaching assignments and parallel curriculum records.',
        'example' => 'Two programmes in one school day',
        'story' => 'A class finishes its conventional lessons at 2 pm. Qur’an and Arabic lessons start at 2:30 pm on selected days. The coordinator checks the afternoon teaching list without changing the morning subject assignments.',
        'steps' => [
            [
                'Define each programme',
                'Set the parallel curriculum weekdays, opening time and closing time around the conventional timetable.',
            ],
            [
                'Choose a teaching model',
                'Assign one teacher across a class or allocate individual subjects to specialists, such as separate Arabic and Tajwid teachers.',
            ],
            [
                'Review both records',
                'Check enrolment, attendance and marks within each programme. Preview the reports for one learner before wider release.',
            ],
        ],
        'questions' => [
            [
                'Can one teacher handle all parallel subjects?',
                'Yes. The all-subjects model suits a class taught by one teacher. Use subject-specific assignments when specialists share the class.',
            ],
            [
                'What should an Islamic school test during a demo?',
                'Ask to see the same learner in both programmes. Check the teaching list, attendance sessions and results for each programme independently.',
            ],
        ],
        'guide' => 'school-attendance-register-nigeria',
        'related' => [
            'school-timetable-software',
            'school-result-management',
        ],
    ],
];
