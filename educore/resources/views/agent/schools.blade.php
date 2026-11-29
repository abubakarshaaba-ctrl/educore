@extends('agent.layout')
@section('title','Referred Schools')
@section('content')
@include('agent.referrals-table', ['tableId' => 'all-referrals', 'heading' => 'School referrals ('.$referrals->total().')', 'emptyMessage' => 'No schools referred yet.'])
<a href="{{ route('agent.portal.dashboard') }}">Get your referral link</a>
@endsection

