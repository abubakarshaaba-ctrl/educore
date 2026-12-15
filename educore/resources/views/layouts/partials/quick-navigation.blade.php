<dialog id="quick-navigation" aria-labelledby="quick-nav-title">
    <div class="quick-nav-heading">
        <h2 id="quick-nav-title">Find a page</h2>
        <form method="dialog"><button type="submit" class="quick-nav-close">Close</button></form>
    </div>
    <input id="quick-nav-query" type="search" placeholder="Search pages" aria-label="Search pages" autocomplete="off" autofocus>
    <p id="quick-nav-status" role="status"></p>
    <ul id="quick-nav-results"></ul>
</dialog>

<script>
(() => {
    const dialog = document.getElementById('quick-navigation');
    const trigger = document.querySelector('[data-quick-nav-trigger]');
    const input = document.getElementById('quick-nav-query');
    const results = document.getElementById('quick-nav-results');
    const status = document.getElementById('quick-nav-status');
    const pages = new Map();
    const normalize = value => value.toLowerCase().replace(/[^\p{L}\p{N}]+/gu, ' ').trim();

    for (const link of document.querySelectorAll('[data-quick-nav-source] a[href]')) {
        const label = link.dataset.tip || link.textContent.trim().replace(/\s+/g, ' ');
        const href = link.getAttribute('href');
        if (!label || !href || href.startsWith('#') || link.hasAttribute('download')) continue;
        const url = new URL(href, window.location.href);
        if (url.origin !== window.location.origin || pages.has(url.href)) continue;
        pages.set(url.href, { label, href: url.href, search: normalize(label) });
    }

    function renderPages() {
        const query = normalize(input.value);
        const terms = query ? query.split(' ') : [];
        const matches = Array.from(pages.values()).filter(page => terms.every(term => page.search.includes(term)));
        matches.sort((a, b) => Number(b.search.startsWith(query)) - Number(a.search.startsWith(query)));
        const limit = query ? 12 : 6;

        results.replaceChildren();
        for (const page of matches.slice(0, limit)) {
            const item = document.createElement('li');
            const link = document.createElement('a');
            const arrow = document.createElement('span');
            link.href = page.href;
            link.textContent = page.label;
            arrow.textContent = '→';
            arrow.setAttribute('aria-hidden', 'true');
            link.append(arrow);
            item.append(link);
            results.append(item);
        }

        status.textContent = !matches.length
            ? 'No pages match your search.'
            : matches.length > limit
                ? 'Showing ' + limit + ' of ' + matches.length + ' pages. Type to narrow your search.'
                : matches.length === 1 ? '1 page found.' : matches.length + ' pages found.';
    }

    let previousFocus;
    function openSearch() {
        if (dialog.open) return;
        previousFocus = document.activeElement;
        input.value = '';
        renderPages();
        dialog.showModal();
        input.focus();
    }

    trigger.addEventListener('click', openSearch);
    dialog.addEventListener('close', () => previousFocus?.focus());
    input.addEventListener('input', renderPages);
    document.addEventListener('keydown', event => {
        if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k'
            && (dialog.open || !document.querySelector('dialog[open]'))) {
            event.preventDefault();
            openSearch();
        }
    });
    dialog.addEventListener('keydown', event => {
        if (event.key === 'Escape') {
            event.preventDefault();
            dialog.close();
            return;
        }

        const links = Array.from(results.querySelectorAll('a'));
        if (event.target === input && event.key === 'Enter') {
            event.preventDefault();
            links[0]?.click();
        }
        if (!links.length || !['ArrowDown', 'ArrowUp'].includes(event.key)) return;
        const index = links.indexOf(document.activeElement);
        if (index === -1 && event.target !== input) return;
        event.preventDefault();
        const next = event.key === 'ArrowDown' ? index + 1 : index - 1;
        (links[next] ?? input).focus();
    });
})();
</script>
