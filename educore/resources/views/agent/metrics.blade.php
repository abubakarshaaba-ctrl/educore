<div class="agent-stats">
    @foreach($items as $label => $value)
        <div class="agent-stat"><span>{{ $label }}</span><strong>{{ $value }}</strong></div>
    @endforeach
</div>

