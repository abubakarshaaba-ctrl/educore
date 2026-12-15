<style>
    .quick-nav-skip { position:fixed;top:8px;left:8px;z-index:10000;padding:10px 14px;background:#fff;color:#0b1f3a;transform:translateY(-150%); }
    .quick-nav-skip:focus { transform:none; }
    button.quick-nav-trigger {
        display:inline-flex;align-items:center;justify-content:center;gap:8px;flex:none;
        min-height:40px;min-width:40px;padding:0 10px;background:#fff;color:#0b1f3a;
        border:1px solid #cbd6e3;border-radius:6px;cursor:pointer;font-weight:700;
    }
    #quick-navigation {
        width:min(540px,calc(100% - 24px));max-width:none;max-height:calc(100dvh - 32px);
        margin:auto;padding:18px;background:#fff;color:#0b1f3a;border:1px solid #cbd6e3;
        border-radius:12px;box-shadow:0 18px 54px #0b1f3a33;overflow:auto;
    }
    #quick-navigation::backdrop { background:#0b1f3a77; }
    .quick-nav-heading { display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:12px; }
    .quick-nav-heading h2 { margin:0; }
    button.quick-nav-close { padding:6px 12px;min-height:40px;background:#fff;color:#0b1f3a;border:1px solid #cbd6e3;border-radius:6px;cursor:pointer; }
    #quick-nav-query { width:100%;min-height:44px;padding:10px 12px;border:1px solid #9eafc3;border-radius:6px;color:#0b1f3a;background:#fff; }
    #quick-nav-results { list-style:none;margin:8px 0 0;padding:0; }
    #quick-nav-results a { display:flex;justify-content:space-between;align-items:center;min-height:44px;gap:8px;padding:8px 12px;color:#0b1f3a;text-decoration:none;border-radius:5px;font-weight:650; }
    #quick-nav-results a:hover,#quick-nav-results a:focus { background:#e8eff8; }
    #quick-navigation :focus-visible,.quick-nav-trigger:focus-visible { outline:2px solid #315da8;outline-offset:2px; }
    #quick-nav-status { margin:8px 0 0;color:#475569;font-size:12px; }
    @media(max-width:768px) { button.quick-nav-trigger { padding:0 8px; } .quick-nav-trigger span { display:none; } }
    @media print { .quick-nav-trigger,.quick-nav-skip,#quick-navigation { display:none!important; } }
</style>
