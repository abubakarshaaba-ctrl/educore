<!DOCTYPE html>
<html lang="en-NG">
<head>
<meta charset="UTF-8">
<meta property="og:site_name" content="EduCoreNG">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<meta name="description" content="Guides on school management, admissions, fees, and running a Nigerian K-12 school more efficiently — from the EduCoreNG team.">
<meta name="robots" content="index, follow">
<link rel="canonical" href="https://educoreng.online/blog">
<title>School guides and calculators | EduCoreNG</title>
<link rel="icon" type="image/svg+xml" href="/brand/favicon.svg">
<link rel="preconnect" href="https://fonts.bunny.net">
<link href="https://fonts.bunny.net/css?family=plus-jakarta-sans:400,500,600,700,800" rel="stylesheet">
<style>
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:'Plus Jakarta Sans',system-ui,sans-serif;color:#0B1D3A;background:#F8FAFC;line-height:1.6}
.nav{background:#071E45;padding:16px 5vw;display:flex;align-items:center;justify-content:space-between}
.nav a{color:white;text-decoration:none;font-size:14px;font-weight:600}
.brand{display:flex;align-items:center;gap:10px;color:white;font-weight:800;font-size:17px}
.brand span{color:#D79A21}
.wrap{max-width:800px;margin:0 auto;padding:64px 24px}
h1{font-size:36px;font-weight:800;letter-spacing:-0.02em;margin-bottom:12px}
.sub{color:#64748B;font-size:15px;margin-bottom:24px}
.post{background:white;border:1px solid #E2E8F0;border-radius:14px;padding:28px;margin-bottom:18px;text-decoration:none;display:block;transition:box-shadow 150ms}
.post:hover{box-shadow:0 8px 24px rgba(11,29,58,0.08)}
.post h2{font-size:19px;font-weight:700;color:#0B1D3A;margin-bottom:8px}
.post p{color:#475569;font-size:14px}
.post .cta{color:#1A56DB;font-size:13px;font-weight:700;margin-top:12px;display:inline-block}
footer{text-align:center;padding:32px;color:#94A3B8;font-size:12px}
.tools{background:#102441;color:white;border-radius:16px;padding:24px;margin:0 0 32px}
.tools h2{font-size:21px;margin-bottom:14px}
.tools nav{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,245px),1fr));gap:8px 20px}
.tools a{color:#ffda82;padding:10px 0;font-size:15px;border-top:1px solid #415067;text-underline-offset:4px}
</style>
</head>
<body>
<nav class="nav">
    <a href="/" class="brand">Edu<span>CoreNG</span></a>
    <a href="/get-started">Register your school →</a>
</nav>
<div class="wrap">
    <h1>School guides and calculators</h1>
    <p class="sub">Practical guides and free calculators from <a href="/#about">EduCoreNG</a>, the Nigerian school management software at educoreng.online. Check a score, plan a CBT sitting or reconcile fees using sample figures.</p>

    <section id="tools" class="tools">
        <h2>Free school tools</h2>
        <nav aria-label="Free school tools">
            <a href="/blog/generate-school-timetable#tool">Weekly class timetable</a>
            <a href="/blog/exam-supervision-roster#tool">Exam supervision planner</a>
            <a href="/blog/school-fee-management-software-nigeria#tool">School fee balance</a>
            <a href="/blog/teacher-workload-timetable#tool">Teacher workload</a>
            <a href="/blog/staff-attendance-qr-code#tool">Staff attendance</a>
            <a href="/blog/student-promotion-calculator#tool">Student promotion check</a>
            <a href="/blog/report-card-average#tool">Report card average</a>
            <a href="/blog/school-cbt-local-network-nigeria#tool">CBT infrastructure planner</a>
        </nav>
    </section>

    @forelse($posts as $post)
    <a href="{{ route('blog.show', $post['slug']) }}" class="post">
        <h2>{{ $post['title'] }}</h2>
        <p>{{ $post['description'] }}</p>
        <span class="cta">Read more →</span>
    </a>
    @empty
    <p style="color:#94A3B8">No posts published yet.</p>
    @endforelse
</div>
<footer>&copy; {{ date('Y') }} EduCoreNG. All rights reserved.</footer>
</body>
</html>
