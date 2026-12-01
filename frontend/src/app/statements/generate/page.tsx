'use client';

import { useState } from 'react';
import { generateStatement, getDownloadUrl, StatementResult } from '@/lib/api';

const BRL = (v: number) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v);

function rcMeta(rc: number) {
  if (rc === 0)  return { label: 'Success',          cls: 'bg-emerald-50 border-emerald-200', badge: 'badge-green', icon: '✓' };
  if (rc < 12)   return { label: 'Warning',           cls: 'bg-amber-50  border-amber-200',   badge: 'badge-amber', icon: '⚠' };
  return           { label: 'Processing Error',       cls: 'bg-red-50    border-red-200',     badge: 'badge-red',   icon: '✗' };
}

function Metric({ label, value, mono }: { label: string; value: string; mono?: boolean }) {
  return (
    <div className="bg-white rounded-xl border border-slate-100 p-4">
      <p className="text-xs font-semibold text-slate-500 uppercase tracking-wide">{label}</p>
      <p className={`text-xl font-bold text-slate-900 mt-1 ${mono ? 'font-mono' : ''}`}>{value}</p>
    </div>
  );
}

export default function GenerateStatementPage() {
  const [account,   setAccount]   = useState('');
  const [agency,    setAgency]    = useState('');
  const [refDate,   setRefDate]   = useState('');
  const [loading,   setLoading]   = useState(false);
  const [result,    setResult]    = useState<StatementResult | null>(null);
  const [error,     setError]     = useState<string | null>(null);

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!account.trim()) return;
    setLoading(true);
    setError(null);
    setResult(null);
    try {
      const { data } = await generateStatement(
        account.trim(),
        agency.trim() || undefined,
        refDate || undefined,
      );
      setResult(data);
    } catch (err: any) {
      setError(err.response?.data?.message ?? 'Error generating statement. Check the data and try again.');
    } finally {
      setLoading(false);
    }
  };

  const meta = result ? rcMeta(result.returnCode) : null;

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Generate Statement</h1>
        <p className="text-sm text-slate-500 mt-0.5">Processes credit statement in legacy LRECL=132 format</p>
      </div>

      {/* Form */}
      <form onSubmit={handleGenerate} className="card p-6 space-y-5">
        <div className="flex items-center gap-2 pb-4 border-b border-slate-100">
          <div className="w-7 h-7 rounded-lg bg-violet-50 flex items-center justify-center">
            <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 text-violet-600" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z" />
            </svg>
          </div>
          <h2 className="text-sm font-semibold text-slate-800">Statement Parameters</h2>
        </div>

        <div className="grid grid-cols-2 gap-4">
          <div className="col-span-2">
            <label className="form-label">Account Number <span className="text-red-400">*</span></label>
            <input type="text" value={account} onChange={e => setAccount(e.target.value)}
              maxLength={10} placeholder="0042000001" required className="form-input font-mono" />
          </div>
          <div>
            <label className="form-label">Branch <span className="text-slate-400 font-normal normal-case tracking-normal">(optional)</span></label>
            <input type="text" value={agency} onChange={e => setAgency(e.target.value)}
              maxLength={4} placeholder="0042" className="form-input font-mono" />
          </div>
          <div>
            <label className="form-label">Reference Date <span className="text-slate-400 font-normal normal-case tracking-normal">(optional)</span></label>
            <input type="date" value={refDate} onChange={e => setRefDate(e.target.value)}
              className="form-input" />
          </div>
        </div>

        <div className="flex justify-end pt-1">
          <button type="submit" disabled={loading || !account.trim()} className="btn-primary">
            {loading ? (
              <>
                <svg className="animate-spin h-4 w-4" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                </svg>
                Processing…
              </>
            ) : (
              <>
                <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                  <path strokeLinecap="round" strokeLinejoin="round" d="M13 10V3L4 14h7v7l9-11h-7z" />
                </svg>
                Generate Statement
              </>
            )}
          </button>
        </div>
      </form>

      {error && (
        <div className="alert-error">
          <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 mt-0.5 flex-shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          {error}
        </div>
      )}

      {/* Result */}
      {result && meta && (
        <div className={`card border overflow-hidden ${meta.cls}`}>
          {/* Result header */}
          <div className={`px-6 py-4 border-b ${meta.cls} flex items-center justify-between`}>
            <div className="flex items-center gap-3">
              <div className="text-lg font-bold">{meta.icon}</div>
              <div>
                <p className="font-semibold text-slate-900">{meta.label}</p>
                <p className="text-xs text-slate-500 mt-0.5">{result.message}</p>
              </div>
            </div>
            <span className={meta.badge}>RC = {result.returnCode}</span>
          </div>

          {/* Metrics */}
          <div className="p-6 space-y-4 bg-white/60">
            <div className="grid grid-cols-2 gap-3">
              <Metric label="Operations Processed" value={String(result.operationCount)} />
              <Metric label="Lines Generated"       value={String(result.lineCount)} />
              <Metric label="Errors"                value={String(result.errorCount)} />
              <Metric label="Total Balance"          value={BRL(result.totalBalance)} mono />
            </div>

            {/* Download */}
            {result.returnCode < 12 && result.statementFile && (
              <div className="pt-2 flex items-center gap-3">
                <a
                  href={getDownloadUrl(account, agency || undefined, refDate || undefined)}
                  download
                  className="btn-primary"
                >
                  <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                    <path strokeLinecap="round" strokeLinejoin="round" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4" />
                  </svg>
                  Download File (LRECL=132)
                </a>
                <a href="/statements/log" className="btn-secondary btn-sm">View Log</a>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
