<style media="screen">
    table:not(:where([role="presentation"], [contenteditable] *, #notesContent *)) {
        margin: 0 !important;
    }

    :where(table:not([role="presentation"], [contenteditable] *, #notesContent *))
        > :where(thead, tbody, tfoot) > :where(tr) > :is(th, td) {
        padding-inline: 12px;
        text-align: start;
    }

    table:where(:has(> thead):not([role="presentation"], [contenteditable] *, #notesContent *)) {
        --table-divider: #e1e7ee;
        --table-tint: #f6f8fb;
        background: #fff;
    }

    table:where(:not([role="presentation"], [contenteditable] *, #notesContent *)) > thead > tr > :is(th, td),
    table:where(:not([role="presentation"], [contenteditable] *, #notesContent *)) > tbody:first-child > tr:first-child:where(:not(:has(> td))) > th {
        background-color: #e4ecf6 !important;
        color: #0b1f3a !important;
        border-bottom: 1px solid #b8c9dd !important;
        font-size: 12px !important;
        font-weight: 750 !important;
        letter-spacing: .02em;
        text-transform: none;
        vertical-align: middle;
    }

    table:where(:not([role="presentation"], [contenteditable] *, #notesContent *)) > thead > tr + tr > :is(th, td) {
        background-color: #f2f6fb !important;
        font-size: 11px !important;
    }

    table:where(:has(> thead):not([role="presentation"], [contenteditable] *, #notesContent *)) :where(tbody > tr) > :is(td, th) {
        border-bottom: 1px solid var(--table-divider);
    }

    table:where(:has(> thead):not([role="presentation"], [contenteditable] *, #notesContent *)) :where(tbody > tr:last-child) > :is(td, th) {
        border-bottom-color: transparent;
    }

    table:where(:has(> thead):not([role="presentation"], [contenteditable] *, #notesContent *)) :where(tbody > tr:focus-within) {
        background: var(--table-tint);
    }

    @media (hover: hover) {
        table:where(:has(> thead):not([role="presentation"], [contenteditable] *, #notesContent *)) :where(tbody > tr:hover) {
            background: var(--table-tint);
        }
    }
</style>
