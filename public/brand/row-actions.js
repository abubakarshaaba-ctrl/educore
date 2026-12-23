(() => {
    const actionLabels = /^(actions|section actions)$/i;
    const controls = 'a[href], button:not([disabled]), input:not([disabled]):not([type=hidden]), select:not([disabled]), textarea:not([disabled])';
    let active;
    let nextId = 0;
    const menus = new WeakMap();

    function register(trigger) {
        if (menus.has(trigger)) return menus.get(trigger);
        const details = trigger.parentElement;
        if (!details.matches('details') || !actionLabels.test(trigger.textContent.trim())) return;

        const panel = document.createElement('div');
        panel.className = 'row-action-popover';
        do {
            panel.id = 'row-action-popover-' + ++nextId;
        } while (document.getElementById(panel.id));
        if (typeof panel.showPopover === 'function') panel.setAttribute('popover', 'manual');
        panel.hidden = true;

        for (const child of Array.from(details.childNodes)) {
            if (child !== trigger) panel.appendChild(child);
        }
        details.appendChild(panel);
        details.dataset.rowActionDropdown = '';
        details.open = false;
        trigger.setAttribute('aria-controls', panel.id);
        trigger.setAttribute('aria-expanded', 'false');
        const menu = { trigger, details, panel };
        menus.set(trigger, menu);
        return menu;
    }

    function close(restoreFocus = false) {
        if (!active) return;
        const { trigger, details, panel } = active;
        active = undefined;
        if (panel.hasAttribute('popover') && panel.matches(':popover-open')) panel.hidePopover();
        panel.hidden = true;
        details.open = false;
        trigger.setAttribute('aria-expanded', 'false');
        if (restoreFocus) trigger.focus({ preventScroll: true });
    }

    function open(menu, keyboard) {
        close();
        const { trigger, details, panel } = menu;
        active = menu;
        details.open = true;
        panel.hidden = false;
        if (panel.hasAttribute('popover')) panel.showPopover();
        trigger.setAttribute('aria-expanded', 'true');

        position(menu);
        if (keyboard) panel.querySelector(controls)?.focus({ preventScroll: true });
    }

    function position({ trigger, panel }) {
        const gap = 6;
        const edge = 8;
        const anchor = trigger.getBoundingClientRect();
        if (anchor.bottom <= 0 || anchor.top >= window.innerHeight) {
            close();
            return;
        }
        const below = window.innerHeight - anchor.bottom - gap - edge;
        const above = anchor.top - gap - edge;
        const placeAbove = panel.scrollHeight > below && above > below;
        panel.style.maxHeight = Math.max(0, placeAbove ? above : below) + 'px';
        panel.style.left = Math.max(edge, Math.min(anchor.right - panel.offsetWidth, window.innerWidth - panel.offsetWidth - edge)) + 'px';
        panel.style.top = (placeAbove ? anchor.top - panel.offsetHeight - gap : anchor.bottom + gap) + 'px';

    }

    document.addEventListener('click', event => {
        const trigger = event.target.closest('summary');
        const menu = trigger && register(trigger);
        if (menu) {
            event.preventDefault();
            if (active === menu) close();
            else open(menu, event.detail === 0);
        } else if (active && !active.panel.contains(event.target)) {
            close();
        }
    });

    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && active) {
            event.preventDefault();
            event.stopPropagation();
            close(true);
        }
    }, true);

    document.addEventListener('focusin', event => {
        if (active && event.target !== active.trigger && !active.panel.contains(event.target)) close();
    });
    window.addEventListener('resize', () => close());
    document.addEventListener('scroll', event => {
        if (active && !active.panel.contains(event.target)) position(active);
    }, true);
    document.querySelectorAll('details > summary').forEach(register);
})();
