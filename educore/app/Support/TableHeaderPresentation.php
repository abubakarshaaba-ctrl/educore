<?php

namespace App\Support;

use Illuminate\Support\Str;

final class TableHeaderPresentation
{
    private const STYLE = '<style data-educore-table-case>
        html body table th:not([scope="row"]):not([scope="rowgroup"]),
        html body [role="columnheader"],
        html body table td[data-label]::before,
        html body table td[data-label]::after { text-transform: none !important; }
    </style>';

    private const ACRONYMS = [
        'API', 'ASC', 'CBT', 'CGPA', 'CPU', 'CSV', 'DOB', 'FCT', 'GPA', 'GPS',
        'IBAN', 'ICT', 'ID', 'IDs', 'IGR', 'JSS', 'KG', 'LGA', 'LMS', 'NGN',
        'NIN', 'NUBAN', 'PDF', 'PIN', 'POS', 'QR', 'SMS', 'SSS', 'TIN',
        'UI', 'URL', 'VAT', 'WAEC', 'NECO', 'UTME', 'XML', 'YTD',
    ];

    public static function render(string $html, bool $preserveCodes = false): string
    {
        if (!str_contains($html, '<th') && !str_contains($html, 'columnheader') && !str_contains($html, 'data-label')) {
            return $html;
        }

        return preg_replace_callback(
            '~<script\b[^>]*>.*?</script\s*>|<!--.*?-->|\{\{--.*?--\}\}|'
            .'(?<open><th\b(?:"[^"]*"|\'[^\']*\'|[^\'">])*>)'
            .'(?<label>[^<>{}]*)(?<close></th\s*>)|'
            .'(?<attribute>\bdata-label=)(?<quote>["\'])(?<mobile>[^"\'<>\{\}]+)\k<quote>~is',
            static function (array $match) use ($preserveCodes): string {
                if (!empty($match['open'])) {
                    if (preg_match('~\bscope\s*=\s*["\']?row(?:group)?\b~i', $match['open'])) {
                        return $match[0];
                    }

                    if ($preserveCodes && preg_match('/^[A-Z]{2,8}(?:[.\/-][A-Z0-9]+)*$/D', trim($match['label']))) {
                        // Standalone uppercase identifiers may be live subject codes.
                        return $match[0];
                    }

                    return $match['open'].self::sentenceCase($match['label']).$match['close'];
                }

                if (!empty($match['attribute'])) {
                    return $match['attribute'].$match['quote'].self::sentenceCase($match['mobile']).$match['quote'];
                }

                return $match[0];
            },
            $html,
        ) ?? $html;
    }

    public static function addStyles(string $html): string
    {
        if (str_contains($html, 'data-educore-table-case')) {
            return $html;
        }

        return preg_replace('~</head>~i', self::STYLE."\n</head>", $html, 1) ?? $html;
    }

    private static function sentenceCase(string $label): string
    {
        if (str_contains($label, '@') || !preg_match('/^\s*[\p{L}\p{N}#№₦]/u', $label)) {
            return $label;
        }

        $first = true;
        return preg_replace_callback(
            '/&(?:\#\d+|\#x[\da-f]+|[a-z][a-z\d]+);|[\p{L}\p{N}]+(?:[’\'][\p{L}]+)?/iu',
            static function (array $match) use (&$first): string {
                $word = $match[0];
                if ($word[0] === '&' || ctype_digit($word)) {
                    return $word;
                }

                $isFirst = $first;
                $first = false;
                if (in_array($word, self::ACRONYMS, true)
                    || preg_match('/^[A-Z]{1,7}\d+[A-Z0-9]*$/D', $word)
                    || preg_match('/^[\p{Lu}]+[\p{Ll}]+[\p{Lu}]/u', $word)) {
                    return $word;
                }

                $lower = Str::lower($word);
                return $isFirst ? Str::ucfirst($lower) : $lower;
            },
            $label,
        ) ?? $label;
    }
}

