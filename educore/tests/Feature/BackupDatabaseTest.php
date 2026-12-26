<?php

namespace Tests\Feature;

use App\Console\Commands\BackupDatabase;
use Illuminate\Support\Facades\File;
use Tests\TestCase;

class BackupDatabaseTest extends TestCase
{
    public function test_socket_and_tcp_backups_use_the_configured_connection(): void
    {
        $command = app(BackupDatabase::class);
        $build = new \ReflectionMethod($command, 'buildCommand');
        $db = ['database' => 'fixture', 'host' => 'example.test', 'port' => 3336, 'password' => 'fixture-secret'];
        $tcp = $build->invoke($command, $db, 'dump');
        $this->assertContains('--host=example.test', $tcp);
        $this->assertContains('--port=3336', $tcp);
        $this->assertStringNotContainsString('fixture-secret', implode(' ', $tcp));

        $socket = $build->invoke($command, $db + ['unix_socket' => '/tmp/fixture.sock'], 'dump');
        $this->assertContains('--protocol=SOCKET', $socket);
        $this->assertContains('--socket=/tmp/fixture.sock', $socket);
        $this->assertNotContains('--host=example.test', $socket);
        $this->assertNotContains('--port=3336', $socket);
    }

    public function test_failed_dump_leaves_no_partial_backup_or_pruned_files(): void
    {
        if (PHP_OS_FAMILY === 'Windows') {
            $this->markTestSkipped('The fake dump executable uses a POSIX shell.');
        }

        $path = 'private/backup-test-'.bin2hex(random_bytes(8));
        $directory = storage_path('app/'.$path);
        File::ensureDirectoryExists($directory);
        $original = $_ENV['MYSQLDUMP_PATH'] ?? null;
        $binary = $directory.'/dump';
        try {
            File::put($binary, <<<'SH'
#!/bin/sh
for arg do
    case "$arg" in --result-file=*) echo called > "$0.called"; echo partial > "${arg#*=}"; exit 1;; esac
done
exit 2
SH);
            chmod($binary, 0700);
            $_ENV['MYSQLDUMP_PATH'] = $binary;
            config(['database.default' => 'mysql', 'database.connections.mysql' => [
                'driver' => 'mysql', 'database' => 'fixture', 'host' => 'invalid.test',
            ]]);
            File::put($directory.'/previous.sql', 'previous');
            touch($directory.'/previous.sql', now()->subMonth()->timestamp);
            $this->artisan('backup:database', ['--path' => $path])->assertFailed();
            $this->assertSame('previous', File::get($directory.'/previous.sql'));
            $this->assertFileExists($binary.".called");
            $this->assertCount(3, File::files($directory));
        } finally {
            unset($_ENV['MYSQLDUMP_PATH']);
            if ($original !== null) {
                $_ENV['MYSQLDUMP_PATH'] = $original;
            }
            File::deleteDirectory($directory);
        }
    }
}
