<script>
    (() => {
        const sidebar = document.querySelector('[data-admin-sidebar]');
        const menu = document.querySelector('[data-sidebar-toggle]');
        const overlay = document.querySelector('[data-sidebar-overlay]');
        const main = document.querySelector('[data-sidebar-main]');
        const closeButton = sidebar.querySelector('[data-sidebar-close]');
        const navigation = sidebar.querySelector('[data-sidebar-scroll]');
        const activeLink = navigation.querySelector('.nav-item.active');
        const mobile = window.matchMedia('(max-width: 768px)');
        let previousOverflow = '';

        function revealActiveLink() {
            if (!activeLink) return;
            const link = activeLink.getBoundingClientRect();
            const viewport = navigation.getBoundingClientRect();
            if (link.top < viewport.top) navigation.scrollTop += link.top - viewport.top - 12;
            if (link.bottom > viewport.bottom) navigation.scrollTop += link.bottom - viewport.bottom + 12;
        }

        function setOpen(open) {
            if (sidebar.classList.contains('open') === open) return;
            sidebar.classList.toggle('open', open);
            overlay.classList.toggle('open', open);
            menu.setAttribute('aria-expanded', String(open));
            main.inert = open;

            if (open) {
                previousOverflow = document.body.style.overflow;
                document.body.style.overflow = 'hidden';
                sidebar.setAttribute('role', 'dialog');
                sidebar.setAttribute('aria-modal', 'true');
                revealActiveLink();
                closeButton.focus();
            } else {
                document.body.style.overflow = previousOverflow;
                sidebar.removeAttribute('role');
                sidebar.removeAttribute('aria-modal');
                if (mobile.matches) menu.focus();
            }
        }

        activeLink?.setAttribute('aria-current', 'page');
        if (!mobile.matches) revealActiveLink();

        menu.addEventListener('click', () => { if (mobile.matches) setOpen(true); });
        closeButton.addEventListener('click', () => setOpen(false));
        overlay.addEventListener('click', () => setOpen(false));
        mobile.addEventListener('change', () => {
            setOpen(false);
            if (!mobile.matches) revealActiveLink();
        });

        document.addEventListener('keydown', event => {
            if (!sidebar.classList.contains('open')) return;
            if (event.key === 'Escape') {
                event.preventDefault();
                setOpen(false);
            }
            if (event.key !== 'Tab') return;
            const items = [...sidebar.querySelectorAll('a[href], button:not([disabled])')]
                .filter(element => element.getClientRects().length > 0);
            const first = items[0];
            const last = items.at(-1);
            if (event.shiftKey && document.activeElement === first) {
                event.preventDefault();
                last.focus();
            } else if (!event.shiftKey && document.activeElement === last) {
                event.preventDefault();
                first.focus();
            }
        });

        document.querySelectorAll('.page-content table').forEach(table => {
            if (table.parentElement.closest('table, .tbl, .table-wrap, .responsive-table, .account-table-wrap, .pr-table-wrap, .billing-table')) return;
            const wrapper = document.createElement('div');
            wrapper.className = 'responsive-table';
            table.before(wrapper);
            wrapper.appendChild(table);
        });
    })();
</script>
