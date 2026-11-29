<?php

namespace Tests\Unit;

use App\Support\TableHeaderPresentation;
use PHPUnit\Framework\TestCase;

final class TableHeaderPresentationTest extends TestCase
{
    public function test_column_labels_and_responsive_labels_use_sentence_case(): void
    {
        $html = '<table><thead><tr><th>Payment Due Date</th><th>STUDENT ID</th><th>CA1 Total</th></tr></thead>'
            .'<tbody><tr><th scope="row">Basic Class A</th><td data-label="Payment Due Date">READ ONLY</td></tr></tbody></table>';

        $result = TableHeaderPresentation::render($html);

        self::assertStringContainsString('<th>Payment due date</th><th>Student ID</th><th>CA1 total</th>', $result);
        self::assertStringContainsString('<th scope="row">Basic Class A</th><td data-label="Payment due date">READ ONLY</td>', $result);
    }

    public function test_scripts_blade_expressions_and_live_subject_codes_are_preserved(): void
    {
        $html = '<script>const example = "<th>Leave Me</th>";</script><th>{{ $subject->code }}</th><th>MATH</th>';

        self::assertSame($html, TableHeaderPresentation::render($html, preserveCodes: true));
    }

    public function test_css_is_added_once_and_only_to_documents_with_a_head(): void
    {
        $html = '<html><head><style>th{text-transform:uppercase}</style></head><body></body></html>';
        $result = TableHeaderPresentation::addStyles($html);
        self::assertSame(1, substr_count($result, 'data-educore-table-case'));
        self::assertSame($result, TableHeaderPresentation::addStyles($result));
        self::assertSame('<th>Example</th>', TableHeaderPresentation::addStyles('<th>Example</th>'));
    }
}

