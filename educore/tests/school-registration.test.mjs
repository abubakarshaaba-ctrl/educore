// Run: node --test educore/tests/school-registration.test.mjs
// Source contracts complement Laravel rendering and registration feature tests.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';

const view = readFileSync(new URL('../resources/views/school-register.blade.php', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../app/Http/Controllers/SchoolRegistrationController.php', import.meta.url), 'utf8');
const form = view.split('id="regForm">')[1].split('</form>')[0];

const fields = [
    ['school_name', 'text', 'organization', 'maxlength="150"'],
    ['admin_name', 'text', 'name', 'maxlength="120"'],
    ['phone', 'tel', 'tel', 'maxlength="30"'],
    ['admin_email', 'email', 'email', 'maxlength="180"'],
    ['password', 'password', 'new-password', 'minlength="8"'],
    ['password_confirmation', 'password', 'new-password', 'minlength="8"'],
];

test('all six required visible inputs have matching label, id and autocomplete', () => {
    for (const [name, type, autocomplete, constraint] of fields) {
        const start = form.indexOf('<input type="' + type + '" name="' + name + '"');
        assert.ok(start >= 0, name);
        const input = form.slice(start).split(/\n\s*(?:<div|@if\(\$errors->has\('[\w_]+'\)\)<div|<\/div>)/)[0];
        assert.ok(input.includes('id="' + name + '"'), name + ': id');
        assert.ok(form.includes('for="' + name + '"'), name + ': label');
        assert.ok(input.includes('autocomplete="' + autocomplete + '"'), name + ': autofill');
        assert.ok(input.includes(constraint), name + ': limit');
        assert.match(input, /\brequired\b/, name + ': required');
    }
    assert.equal((form.match(/<input\b/g) || []).length, 7, 'six visible plus optional hidden referral');
});

test('field constraints reflect the current server validation policy', () => {
    for (const [name, max] of [['school_name', 150], ['admin_name', 120], ['phone', 30], ['admin_email', 180]]) {
        assert.match(controller, new RegExp("'" + name + "'\\s*=>\\s*\\[[^\\]]*'max:" + max + "'"));
    }
    assert.match(controller, /Password::min\(8\)/);
    assert.match(controller, /'confirmed'/);
    assert.match(form, /Use at least 8 characters/);
});

test('errors are associated with fields and the password hint is persistent', () => {
    for (const id of ['school-name-error', 'school-slug-error', 'admin-name-error', 'phone-error', 'admin-email-error', 'registration-password-error', 'registration-password-hint']) {
        assert.ok(form.includes('id="' + id + '"'), id + ': error or hint element');
        assert.ok(form.includes('aria-describedby=') && form.indexOf(id) !== form.lastIndexOf(id), id + ': reference');
    }
    assert.ok(form.includes('aria-invalid="true"'));
    assert.ok(view.includes('role="alert"'));
    assert.doesNotMatch(form, /This school name is already taken/);
});

test('registration preserves the POST route, CSRF and agent referral', () => {
    assert.ok(view.includes("method=\"POST\" action=\"{{ route('school.register.post') }}\""));
    assert.ok(form.includes('@csrf'));
    assert.ok(form.includes('type="hidden" name="ref" value="{{ old(\'ref\', $ref ?? \'\') }}"'));
    assert.doesNotMatch(form, /name="password(?:_confirmation)?"[^>]*value=/);
});

test('pricing uses the pricing service and explains the all-active-student threshold', () => {
    assert.match(view, /PricingService::FREE_THRESHOLD/);
    assert.match(view, /PricingService::paidRate\(\)/);
    assert.ok(view.includes('applies to every active student'));
    assert.ok(view.includes("route('legal.privacy')"));
    assert.ok(view.includes("route('legal.terms')"));
});

test('small screens get readable input sizes and a practical touch target', () => {
    assert.match(view, /@media\(max-width:480px\)[\s\S]*?\.fc\{font-size:16px;min-height:44px\}/);
    assert.match(view, /\.fc:focus\{[^}]*box-shadow/);
});
