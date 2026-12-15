<nav class="workspace-nav" aria-label="Agent management">
    <a href="{{ route('super.agents.index') }}" @if(request()->routeIs('super.agents.index','super.agents.show')) aria-current="page" @endif>Agent directory</a>
    <a href="{{ route('super.agents.settings') }}" @if(request()->routeIs('super.agents.settings')) aria-current="page" @endif>Programme settings</a>
</nav>

