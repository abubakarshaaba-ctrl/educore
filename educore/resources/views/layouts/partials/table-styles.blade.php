<style media="screen">
    table:where(:has(> thead):not([contenteditable] *)) {
        --table-divider: #e1e7ee;
        --table-heading: #f2f5f9;
        --table-ink: #0b1f3a;
        --table-tint: #f6f8fb;
        background: #fff;
    }

    table:where(:has(> thead):not([contenteditable] *)) :where(thead > tr) > th {
        background: var(--table-heading);
        color: var(--table-ink);
        border-bottom: 1px solid #cbd6e3;
        font-size: 11px;
        font-weight: 700;
        letter-spacing: .025em;
        text-transform: none;
        text-align: start;
        vertical-align: middle;
    }

    table:where(:has(> thead):not([contenteditable] *)) :where(tbody > tr) > :is(td, th) {
        border-bottom: 1px solid var(--table-divider);
    }

    table:where(:has(> thead):not([contenteditable] *)) :where(tbody > tr:last-child) > :is(td, th) {
        border-bottom-color: transparent;
    }

    table:where(:has(> thead):not([contenteditable] *)) :where(tbody > tr:focus-within) {
        background: var(--table-tint);
    }

    @media (hover: hover) {
        table:where(:has(> thead):not([contenteditable] *)) :where(tbody > tr:hover) {
            background: var(--table-tint);
        }
    }
</style>
