<?php

namespace App\Console\Commands;

use App\Http\Controllers\SelfDeployController;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Console\Command;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;

class CheckEduCoreDeployment extends Command
{
    protected $signature = 'educore:deploy-check';
    protected $description = 'Deploy a newer GitHub master revision on shared hosting';

    public function handle(): int
    {
        $dir = storage_path('app/self-deploy');
        if (! is_dir($dir) && ! @mkdir($dir, 0755, true) && ! is_dir($dir)) {
            $this->error('Cannot create deployment workspace.');
            return self::FAILURE;
        }

        $lock = @fopen($dir . '/cron.lock', 'c');
        if (! $lock || ! flock($lock, LOCK_EX | LOCK_NB)) {
            $this->warn('Deployment check already running.');
            if ($lock) fclose($lock);
            return self::SUCCESS;
        }

        try {
            $token = (string) config('app.deploy_gh_token');
            if ($token === '') {
                $this->error('DEPLOY_GH_TOKEN is not configured.');
                return self::FAILURE;
            }

            $response = Http::withToken($token)
                ->withHeaders(['Accept' => 'application/vnd.github+json', 'User-Agent' => 'educore-cron-deploy'])
                ->timeout(30)
                ->get('https://api.github.com/repos/abubakarshaaba-ctrl/educoreng/commits/master');

            if (! $response->successful()) {
                $this->error('GitHub commit check failed: HTTP ' . $response->status());
                return self::FAILURE;
            }

            $sha = (string) $response->json('sha');
            if (! preg_match('/^[a-f0-9]{40}$/', $sha)) {
                $this->error('GitHub returned an invalid commit SHA.');
                return self::FAILURE;
            }

            $marker = $dir . '/deployed-master.sha';
            if (trim((string) @file_get_contents($marker)) === $sha) {
                $this->line('EduCoreNG is up to date.');
                return self::SUCCESS;
            }

            // Invoke the existing, proven deployment controller internally.
            // No deployment secret is passed through URLs, shell arguments, or logs.
            $deployToken = (string) (config('app.deploy_token') ?: SelfDeployController::derivedToken());
            $request = Request::create('/deploy/pull', 'GET', ['token' => $deployToken]);
            $result = app(SelfDeployController::class)->pull($request, app(PushNotificationService::class));
            $data = $result->getData(true);

            if ($result->getStatusCode() >= 400 || ! ($data['ok'] ?? false)) {
                $this->error('Deployment failed at step: ' . ($data['step'] ?? 'unknown'));
                Log::error('EduCoreNG cron deployment failed', ['step' => $data['step'] ?? 'unknown', 'status' => $data['status'] ?? null]);
                return self::FAILURE;
            }

            // Mark success only after deployment and migrations completed.
            if (@file_put_contents($marker, $sha . PHP_EOL, LOCK_EX) === false) {
                $this->error('Deployment succeeded but commit marker could not be saved.');
                return self::FAILURE;
            }

            $this->info('EduCoreNG deployed commit ' . substr($sha, 0, 12));
            return self::SUCCESS;
        } catch (\Throwable $e) {
            Log::error('EduCoreNG cron deployment exception', ['error' => $e->getMessage()]);
            $this->error('Deployment check failed; see Laravel log.');
            return self::FAILURE;
        } finally {
            flock($lock, LOCK_UN);
            fclose($lock);
        }
    }
}
