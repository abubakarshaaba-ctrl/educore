<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

class HideUnavailableModules
{
    public function handle(Request $request, Closure $next): Response
    {
        $surfaces = [
            'parallel-curriculum' => [
                'parallel-curriculum', 'parallel-curriculum/*', '*/parallel-results/*',
                'api/*/parallel-curriculum', 'api/*/parallel-curriculum/*',
            ],
            'academic-repository' => [
                'academic-repository', 'academic-repository/*', 'academic-knowledge-base',
                'super/curriculum-sources', 'super/curriculum-sources/*',
                'api/*/academic-repository', 'api/*/academic-repository/*',
            ],
            'lesson-planner' => ['lesson-planner', 'lesson-planner/*', 'api/*/lesson-plans', 'api/*/lesson-plans/*', '*/save-to-lesson-planner'],
        ];
        foreach ($surfaces as $module => $patterns) {
            abort_if(!config("edu_modules.$module") && $request->is(...$patterns), 404);
        }

        return $next($request);
    }
}
