<?php

namespace App\Services;

use Dompdf\Frame;

class PdfTableStyling
{
    public static function apply(Frame $frame): void
    {
        $style = $frame->get_style();
        $display = $style->display;

        if ($display === 'table' || $display === 'inline-table' || str_starts_with($display, 'table-')) {
            $style->set_prop('background_color', 'transparent', true);
            $style->set_prop('background_image', 'none', true);
        }

        // Preserve existing dark text. Light text needs a darker foreground on paper.
        if ($frame->get_node()->nodeName !== '#text' || !self::isLight($style->color)) {
            return;
        }

        for ($parent = $frame->get_parent(); $parent; $parent = $parent->get_parent()) {
            $parentStyle = $parent->get_style();
            if ($parentStyle->display === 'table-cell') {
                $style->set_prop('color', '#162b45', true);
                return;
            }

            if ($parentStyle->background_color !== 'transparent' || $parentStyle->background_image !== 'none') {
                return;
            }
        }
    }

    private static function isLight(mixed $color): bool
    {
        return is_array($color)
            && isset($color['r'], $color['g'], $color['b'])
            && (0.2126 * $color['r'] + 0.7152 * $color['g'] + 0.0722 * $color['b']) > 0.6;
    }
}
