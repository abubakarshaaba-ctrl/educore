@if(!empty($agentHighlights))
    <ul class="agent-brand-highlights">
        @foreach($agentHighlights as [$icon, $label, $description])
            <li>
                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    @switch($icon)
                        @case('school') <path d="M3 21h18M5 21V8l7-5 7 5v13M10 21v-5h4v5M9 10h.01M15 10h.01"/> @break
                        @case('application') <rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h6m-6 4h6m-6 4h3"/> @break
                        @case('link') <path d="M10 13a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-2 2m3 5a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l2-2"/> @break
                        @case('earnings') <rect x="3" y="6" width="18" height="13" rx="2"/><path d="M3 10h18M7 15h4"/> @break
                    @endswitch
                </svg>
                <div><strong>{{ $label }}</strong><span>{{ $description }}</span></div>
            </li>
        @endforeach
    </ul>
@endif

