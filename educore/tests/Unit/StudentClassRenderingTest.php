<?php
namespace Tests\Unit;

use Illuminate\Filesystem\Filesystem;
use Illuminate\View\Compilers\BladeCompiler;
use PHPUnit\Framework\TestCase;

class StudentClassRenderingTest extends TestCase
{
    public function test_student_class_labels_handle_missing_relationships(): void
    {
        $compiler = new BladeCompiler(new Filesystem(), sys_get_temp_dir());
        set_error_handler(static function ($severity, $message, $file, $line) {
            throw new \ErrorException($message, 0, $severity, $file, $line);
        });
        try {
            foreach (['index', 'show'] as $view) {
                $source = file_get_contents(__DIR__.'/../../resources/views/students/'.$view.'.blade.php');
                preg_match('/{{ ([^{}]*currentClassArm[^{}]*classLevel[^{}]*) }}/', $source, $match);
                self::assertNotEmpty($match, $view);
                foreach ([null, (object) ['classLevel' => null], (object) ['classLevel' => (object) ['name' => 'JSS 1']]] as $arm) {
                    $student = (object) ['currentClassArm' => $arm];
                    ob_start();
                    try {
                        eval('?>'.$compiler->compileString($match[0]));
                        $output = ob_get_contents();
                    } finally {
                        ob_end_clean();
                    }
                    self::assertSame($arm?->classLevel?->name ?? '—', $output);
                }
            }
            $source = file_get_contents(__DIR__.'/../../resources/views/students/index.blade.php');
            preg_match('/{{ ([^{}]*\$arm->classLevel[^{}]*) }}/', $source, $match);
            self::assertNotEmpty($match);
            foreach ([null, (object) ['name' => 'JSS 1']] as $level) {
                $arm = (object) ['classLevel' => $level];
                ob_start();
                try {
                    eval('?>'.$compiler->compileString($match[0]));
                    $output = ob_get_contents();
                } finally {
                    ob_end_clean();
                }
                self::assertSame($level?->name ?? '—', $output);
            }
        } finally {
            restore_error_handler();
        }
    }
}
