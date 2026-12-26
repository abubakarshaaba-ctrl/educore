<?php
namespace App\Http\Controllers;

use App\Models\LibraryBook;
use App\Models\LibraryLoan;
use App\Models\Student;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\ValidationException;
use Illuminate\Validation\Rule;

class LibraryController extends Controller
{
    private function tenantId(): int
    {
        return (int) auth()->user()->tenant_id;
    }

    public function index(Request $request)
    {
        $search = trim($request->string('search')->limit(150, '')->toString());
        $category = $request->string('category')->toString();
        $books = LibraryBook::latest()->orderByDesc('id')
            ->when($category !== '', fn ($query) => $query->where('category', $category))
            ->when($search !== '', fn ($query) => $query->where(fn ($fields) => $fields
                ->where('title', 'like', "%{$search}%")
                ->orWhere('author', 'like', "%{$search}%")
                ->orWhere('isbn', 'like', "%{$search}%")))
            ->paginate(25)->withQueryString();
        $stats = [
            'total_books'   => LibraryBook::sum('total_copies'),
            'available'     => LibraryBook::sum('available_copies'),
            'issued'        => LibraryLoan::whereIn('status', ['issued', 'overdue'])->count(),
            'overdue'       => LibraryLoan::where('status','overdue')->orWhere(fn($q) => $q->where('status','issued')->where('due_date','<',today()->toDateString()))->count(),
        ];
        $categories = ['fiction','science','mathematics','religion','history','literature','technology','language','social_studies','other'];
        return view('library.index', compact('books', 'stats', 'categories', 'search', 'category'));
    }

    public function store(Request $request)
    {
        $data = $request->validate([
            'title'          => ['required','string','max:200'],
            'author'         => ['required','string','max:150'],
            'isbn'           => ['nullable','string','max:20'],
            'publisher'      => ['nullable','string'],
            'edition'        => ['nullable','string'],
            'year'           => ['nullable','integer','min:1900','max:'.date('Y')],
            'category'       => ['required','string'],
            'location'       => ['nullable','string'],
            'total_copies'   => ['required','integer','min:1'],
            'purchase_price' => ['nullable','numeric'],
            'condition'      => ['nullable','in:excellent,good,fair,poor'],
        ]);
        $data['available_copies'] = $data['total_copies'];
        LibraryBook::create($data);
        return back()->with('success', 'Book added to library.');
    }

    public function loans(Request $request)
    {
        $query = LibraryLoan::with(['book', 'student'])->latest();
        if ($request->filled('status')) $query->where('status', $request->status);

        // Auto-mark overdue
        LibraryLoan::where('status','issued')->where('due_date','<',now()->toDateString())
            ->update(['status' => 'overdue']);

        $loans   = $query->paginate(25)->withQueryString();
        $books   = LibraryBook::where('is_active', true)->where('available_copies','>',0)->orderBy('title')->get();
        $students= Student::where('status', Student::STATUS_ACTIVE)->orderBy('last_name')->get();
        return view('library.loans', compact('loans','books','students'));
    }

    public function issueBook(Request $request)
    {
        $data = $request->validate([
            'book_id'    => ['required', Rule::exists('library_books', 'id')->where('tenant_id', $this->tenantId())],
            'student_id' => ['required', Rule::exists('students', 'id')->where(fn ($query) => $query->where('tenant_id', $this->tenantId())->where('status', Student::STATUS_ACTIVE))],
            'due_date'   => ['required','date','after:today'],
        ]);
        DB::transaction(function () use ($data) {
            $book = LibraryBook::where('tenant_id', $this->tenantId())->lockForUpdate()->findOrFail($data['book_id']);
            if (!$book->is_active || $book->available_copies < 1) {
                throw ValidationException::withMessages(['book_id' => 'No copies are available for this book.']);
            }

            LibraryLoan::create(array_merge($data, [
                'issue_date' => today()->toDateString(),
                'status' => 'issued',
                'issued_by' => auth()->id(),
            ]));
            $book->decrement('available_copies');
        });

        return back()->with('success', 'Book issued successfully.');
    }

    public function returnBook(LibraryLoan $loan)
    {
        DB::transaction(function () use ($loan) {
            $record = LibraryLoan::where('tenant_id', $this->tenantId())->lockForUpdate()->findOrFail($loan->id);
            if (!in_array($record->status, ['issued', 'overdue'], true)) {
                throw ValidationException::withMessages(['loan' => 'Only active loans can be returned.']);
            }

            $book = LibraryBook::where('tenant_id', $this->tenantId())->lockForUpdate()->findOrFail($record->book_id);
            $record->update(['status' => 'returned', 'return_date' => today()->toDateString()]);
            $book->update(['available_copies' => min($book->total_copies, $book->available_copies + 1)]);
        });


        return back()->with('success', 'Book returned.');
    }
}
