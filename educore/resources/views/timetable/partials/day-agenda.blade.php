@php
    $currentWeekday = strtolower(now()->format('l'));
    $initialDay = in_array($currentWeekday, $days, true) ? $currentWeekday : $days[0];
@endphp
<div class="timetable-view-bar" aria-label="Timetable view" role="group">
    <button type="button" data-timetable-view="day" aria-pressed="false">Day</button>
    <button type="button" data-timetable-view="week" aria-pressed="true">Week</button>
</div>
<div class="timetable-agenda">
    <div class="timetable-agenda-head">
        <label for="timetable-agenda-day">Day of the week</label>
        <select id="timetable-agenda-day">
            @foreach($days as $day)
                <option value="{{ $day }}" @selected($day === $initialDay)>{{ ucfirst($day) }}</option>
            @endforeach
        </select>
    </div>
    @if($agendaType === 'class' && auth()->user()->canManage('timetable'))
        <p class="timetable-agenda-note">Use Week view to add or remove periods.</p>
    @endif
    @foreach($days as $day)
        <div data-timetable-day="{{ $day }}" @if($day !== $initialDay) hidden @endif>
            <ul class="timetable-day-list" aria-label="{{ ucfirst($day) }} periods">
                @forelse($periods->get($day, collect())->sortBy('start_time') as $period)
                    <li>
                        <div class="timetable-day-time">{{ substr((string) $period->start_time, 0, 5) }}–{{ substr((string) $period->end_time, 0, 5) }}</div>
                        <div>
                            <strong>{{ $period->subject?->name ?? 'Unassigned subject' }}</strong>
                            <div class="timetable-agenda-note">
                                @if($agendaType === 'teacher')
                                    {{ $period->classArm?->classLevel?->name }} {{ $period->classArm?->name }}
                                @else
                                    {{ $period->teacher?->name ?? 'No teacher assigned' }}
                                @endif
                                @if($period->venue) · {{ $period->venue }} @endif
                            </div>
                        </div>
                    </li>
                @empty
                    <li class="timetable-day-empty">No periods scheduled for {{ ucfirst($day) }}.</li>
                @endforelse
            </ul>
        </div>
    @endforeach
</div>
<script>
(() => {
    const timetable = document.currentScript.closest('[data-timetable]');
    const select = timetable.querySelector('#timetable-agenda-day');
    const days = timetable.querySelectorAll('[data-timetable-day]');
    const views = timetable.querySelectorAll('[data-timetable-view]');
    const phone = window.matchMedia('(max-width: 768px)');

    function syncViewButtons() {
        const display = timetable.dataset.display;
        const active = display === 'auto' ? (phone.matches ? 'day' : 'week') : display;
        views.forEach(button => button.setAttribute('aria-pressed', String(button.dataset.timetableView === active)));
    }

    views.forEach(button => button.addEventListener('click', () => {
        timetable.dataset.display = button.dataset.timetableView;
        syncViewButtons();
    }));
    select.addEventListener('change', () => {
        days.forEach(day => { day.hidden = day.dataset.timetableDay !== select.value; });
    });
    phone.addEventListener('change', syncViewButtons);
    syncViewButtons();
})();
</script>
