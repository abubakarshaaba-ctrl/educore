<?php
namespace App\Http\Controllers;

use App\Models\User;
use App\Models\Student;
use App\Models\ClassArm;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\Rule;
use Illuminate\Validation\ValidationException;

class SmsCampaignController extends Controller
{
    public function index()
    {
        $campaigns  = \App\Models\SmsCampaign::latest()->paginate(15);
        $classArms  = ClassArm::with('classLevel')->get();
        return view('sms.index', compact('campaigns', 'classArms'));
    }

    public function create()
    {
        $classArms = ClassArm::with('classLevel')->get();
        return view('sms.create', compact('classArms'));
    }

    public function store(Request $request)
    {
        $data = $request->validate([
            'title'       => ['required', 'string', 'max:120'],
            'message'     => ['required', 'string', 'max:1600'],
            'audience'    => ['required', 'in:all_parents,all_staff,class_parents,custom'],
            'class_arm_id'=> ['required_if:audience,class_parents', 'nullable', Rule::exists('class_arms', 'id')->where('tenant_id', $request->user()->tenant_id)],
            'phones'      => ['required_if:audience,custom', 'nullable', 'string'],
            'schedule_at' => ['prohibited_if:audience,custom', 'nullable', 'date', 'after:now'],
        ]);

        // Resolve recipient phone numbers
        $phones = $this->resolvePhones($data);
        if ($phones === []) {
            throw ValidationException::withMessages(['audience' => 'No eligible phone numbers were found for this audience.']);
        }

        $scheduleAt = $data['schedule_at'] ?? null;

        $campaign = \App\Models\SmsCampaign::create([
            'title'        => $data['title'],
            'message'      => $data['message'],
            'audience'     => $data['audience'],
            'class_arm_id' => $data['class_arm_id'] ?? null,
            'recipient_count' => count($phones),
            'status'       => $scheduleAt ? 'scheduled' : 'draft',
            'schedule_at'  => $scheduleAt,
        ]);

        if (!$scheduleAt) {
            $this->sendCampaign($campaign, $phones);
        }

        return redirect()->route('sms.show', $campaign);
    }

    public function show(\App\Models\SmsCampaign $campaign)
    {
        $logs = \App\Models\SmsLog::where('campaign_id', $campaign->id)->paginate(30);
        return view('sms.show', compact('campaign', 'logs'));
    }

    public function send(\App\Models\SmsCampaign $campaign)
    {
        abort_unless((int) $campaign->tenant_id === (int) auth()->user()->tenant_id, 404);
        abort_unless(in_array($campaign->status, ['draft', 'scheduled'], true)
            && $campaign->audience !== 'custom'
            && (!$campaign->schedule_at || !$campaign->schedule_at->isFuture()), 422, 'This campaign is not ready to send.');

        $phones = $this->resolvePhones(['audience' => $campaign->audience, 'class_arm_id' => $campaign->class_arm_id]);
        if ($phones === []) {
            throw ValidationException::withMessages(['audience' => 'No eligible phone numbers were found for this audience.']);
        }

        $this->sendCampaign($campaign, $phones);
        return redirect()->route('sms.show', $campaign);
    }

    public function destroy(\App\Models\SmsCampaign $campaign)
    {
        $campaign->delete();
        return back()->with('success', 'Campaign deleted.');
    }

    private function resolvePhones(array $data): array
    {
        $phones = [];
        $tid    = auth()->user()->tenant_id;

        if ($data['audience'] === 'all_parents') {
            $phones = DB::table('guardians')
                ->join('guardian_student', 'guardian_student.guardian_id', '=', 'guardians.id')
                ->join('students', 'students.id', '=', 'guardian_student.student_id')
                ->where('guardians.tenant_id', $tid)
                ->where('students.tenant_id', $tid)
                ->where('students.status', Student::STATUS_ACTIVE)
                ->whereNotNull('guardians.phone')
                ->pluck('guardians.phone')
                ->unique()
                ->toArray();
        } elseif ($data['audience'] === 'all_staff') {
            $phones = User::activeStaff($tid)
                ->whereNotNull('phone')
                ->pluck('phone')
                ->toArray();
        } elseif ($data['audience'] === 'class_parents' && !empty($data['class_arm_id'])) {
            $studentIds = Student::where('current_class_arm_id', $data['class_arm_id'])
                ->where('status', Student::STATUS_ACTIVE)
                ->pluck('id');
            $phones = DB::table('guardian_student')
                ->join('guardians','guardians.id','=','guardian_student.guardian_id')
                ->where('guardians.tenant_id', $tid)
                ->whereIn('guardian_student.student_id', $studentIds)
                ->whereNotNull('guardians.phone')
                ->pluck('guardians.phone')->unique()->toArray();
        } elseif ($data['audience'] === 'custom' && !empty($data['phones'])) {
            $phones = array_filter(array_map('trim', explode(',', $data['phones'])));
        }

        return array_values(array_unique($phones));
    }

    private function sendCampaign(\App\Models\SmsCampaign $campaign, array $phones): void
    {
        $claimed = \App\Models\SmsCampaign::whereKey($campaign->id)
            ->whereIn('status', ['draft', 'scheduled'])->whereNull('sent_at')
            ->update(['status' => 'failed', 'sent_at' => now()]);
        abort_unless($claimed, 422, 'This campaign has already been processed.');

        $gateway = \App\Models\PlatformSetting::valueFor('default_sms_gateway', 'termii');
        $notifier = new NotificationController();
        $sent = 0;

        foreach ($phones as $phone) {
            $result = $gateway === 'africas_talking'
                ? $notifier->sendSmsViaAfricasTalking($phone, $campaign->message)
                : $notifier->sendSmsViaTermii($phone, $campaign->message, (string) auth()->user()->tenant_id);

            if (($result['status'] ?? null) === 'sent') {
                $sent++;
            }

            \App\Models\SmsLog::create([
                'campaign_id' => $campaign->id,
                'phone'       => $phone,
                'message'     => $campaign->message,
                'status'      => $result['status'] ?? 'failed',
                'error'       => $result['error'] ?? null,
            ]);
        }

        $campaign->update([
            'status'          => $sent > 0 ? 'sent' : 'failed',
            'sent_at'         => now(),
            'recipient_count' => count($phones),
        ]);
    }
}
