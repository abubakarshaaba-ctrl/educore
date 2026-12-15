<form method="POST" action="{{ route($signOutRoute) }}" style="margin:0;flex-shrink:0">
    @csrf
    <button type="submit" style="display:inline-flex;align-items:center;justify-content:center;min-height:38px;padding:0 10px;background:#fff;border:1px solid #b8c7d9;border-radius:8px;color:#162d49;font:inherit;font-size:12px;font-weight:700;white-space:nowrap;cursor:pointer">Sign Out</button>
</form>
