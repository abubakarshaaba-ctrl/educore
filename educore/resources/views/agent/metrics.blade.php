<dl class="agent-kpi-grid {{ $gridClass ?? '' }}" aria-label="{{ $summaryLabel ?? 'Overview' }}">
    @foreach($items as $item)
        @php [$label, $value, $icon, $note] = array_pad($item, 4, null); @endphp
        <div class="dashboard-kpi">
            <dt>{{ $label }}</dt>
            <dd class="dashboard-kpi-symbol" aria-hidden="true">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                    @switch($icon)
                        @case('people') <path d="M16 20v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2m20 0v-2a4 4 0 0 0-3-4m-3-10a4 4 0 0 1 0 8" /><circle cx="9" cy="8" r="4" /> @break
                        @case('check') <circle cx="12" cy="12" r="9" /><path d="m8 12 3 3 5-6" /> @break
                        @case('link') <path d="M9 12h6m-5 4-2 2a3 3 0 0 1-4-4l4-4m6 4 2-2m-2-4 2-2a3 3 0 0 1 4 4l-4 4"/> @break
                        @case('school') <path d="M3 21h18M5 21V7l7-4 7 4v14M10 21v-5h4v5M9 10h.01M15 10h.01" /> @break
                        @default <rect x="3" y="6" width="18" height="13" rx="2" /><path d="M3 10h18m-14 5h3" />
                    @endswitch
                </svg>
            </dd>
            <dd class="metric-value">{{ $value }}</dd>
            @if($note)<dd class="metric-note">{{ $note }}</dd>@endif
        </div>
    @endforeach
</dl>


