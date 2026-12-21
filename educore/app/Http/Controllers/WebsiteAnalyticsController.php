<?php

namespace App\Http\Controllers;

use App\Services\MarketingAnalytics;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Schema;

final class WebsiteAnalyticsController extends Controller
{
    public function index(Request $request)
    {
        abort_unless($request->user()?->is_super_admin, 403);

        $period = $request->query('period', '28');
        $days = is_string($period) && in_array($period, ['1', '7', '28', '90'], true) ? (int) $period : 28;
        $end = now('Africa/Lagos')->startOfDay();
        $start = $end->copy()->subDays($days - 1);
        $previousEnd = $start->copy()->subDay();
        $previousStart = $start->copy()->subDays($days);
        $collectionEnabled = (bool) config('marketing-analytics.enabled');
        $metrics = array_fill_keys(MarketingAnalytics::METRICS, 0);
        $previous = $metrics;
        $firstRecorded = null;
        $channels = collect();
        $pages = collect();
        $daily = collect();
        $available = false;

        try {
            if (Schema::hasTable(MarketingAnalytics::TABLE)) {
                $available = true;
                $query = DB::table(MarketingAnalytics::TABLE)
                    ->whereBetween('day', [$start->toDateString(), $end->toDateString()]);
                $firstRecorded = DB::table(MarketingAnalytics::TABLE)->min('day');
                $metrics = array_replace($metrics, (clone $query)->selectRaw('event, SUM(hits) AS total')
                    ->groupBy('event')->pluck('total', 'event')->map(fn ($n) => (int) $n)->all());
                $previous = array_replace($previous, DB::table(MarketingAnalytics::TABLE)
                    ->whereBetween('day', [$previousStart->toDateString(), $previousEnd->toDateString()])
                    ->selectRaw('event, SUM(hits) AS total')->groupBy('event')
                    ->pluck('total', 'event')->map(fn ($n) => (int) $n)->all());

                $channels = (clone $query)->selectRaw('channel, event, SUM(hits) AS total')
                    ->groupBy('channel', 'event')->get()
                    ->groupBy('channel')->map(fn ($rows) => $rows->pluck('total', 'event'))
                    ->sortByDesc(fn ($row) => (int) ($row['visit'] ?? 0));
                $pages = (clone $query)->where('event', 'page_view')
                    ->selectRaw('path, SUM(hits) AS total')->groupBy('path')
                    ->orderByDesc('total')->orderBy('path')->limit(50)->get();
                $daily = (clone $query)->whereIn('event', ['visit', 'page_view', 'school_registered', 'agent_applied', 'apk_request', 'whatsapp_click'])
                    ->selectRaw('day, event, SUM(hits) AS total')->groupBy('day', 'event')->get()
                    ->groupBy('day')->map(fn ($rows) => $rows->pluck('total', 'event'));
            }
        } catch (\Throwable $error) {
            $available = false;
            Log::warning('Marketing analytics report unavailable', ['type' => get_class($error)]);
        }

        return view('super.website-analytics', compact(
            'days', 'start', 'end', 'previousStart', 'previousEnd', 'collectionEnabled',
            'available', 'firstRecorded', 'metrics', 'previous', 'channels', 'pages', 'daily'
        ));
    }
}
