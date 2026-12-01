'use client';

import { useState } from 'react';
import { getStatementLog } from '@/lib/api';

function lineColor(line: string) {
  const u = line.toUpperCase();
  if (u.includes('ERRO') || u.includes('ERROR') || u.includes('FATAL')) return 'text-red-400';
  if (u.includes('WARN') || u.includes('AVISO'))                         return 'text-amber-400';
  if (u.includes('RC=') && (u.includes('RC=4') || u.includes('RC=8') || u.includes('RC=12'))) return 'text-amber-400';
  return 'text-slate-400';
}

export default function StatementLogPage() {
  const [account, setAccount] = useState('');
  const [agency,  setAgency]  = useState('');
  const [refDate, setRefDate] = useState('');
  const [lines,   setLines]   = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  const [error,   setError]   = useState<string | null>(null);
  const [loaded,  setLoaded]  = useState(false);

  const handleLoad = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!account.trim()) return;
    setLoading(true);
    setError(null);
    try {
      const { data } = await getStatementLog(
        account.trim(),
        agency.trim() || undefined,
        refDate || undefined,
      );
      setLines(data);
      setLoaded(true);
    } catch (err: any) {
      setError(err.response?.data?.message ?? 'Could not load the log.');
      setLines([]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Statement Log</h1>
        <p className="text-sm text-slate-500 mt-0.5">View statement processing records (LRECL=132 format)</p>
      </div>

      {/* Form */}
      <form onSubmit={handleLoad} className="card p-5">
        <div className="flex flex-wrap items-end gap-4">
          <div className="min-w-[180px]">
            <label className="form-label">Account Number <span className="text-red-400">*</span></label>
            <input type="text" value={account} onChange={e => setAccount(e.target.value)}
              maxLength={10} placeholder="0042000001" required className="form-input font-mono" />
          </div>
          <div className="min-w-[120px]">
            <label className="form-label">Branch <span className="text-slate-400 font-normal normal-case tracking-normal">(optional)</span></label>
            <input type="text" value={agency} onChange={e => setAgency(e.target.value)}
              maxLength={4} placeholder="0042" className="form-input font-mono" />
          </div>
          <div className="min-w-[160px]">
            <label className="form-label">Reference Date</label>
            <input type="date" value={refDate} onChange={e => setRefDate(e.target.value)}
              className="form-input" />
          </div>
          <button type="submit" disabled={loading || !account.trim()} className="btn-primary">
            {loading ? (
              <>
                <svg className="animate-spin h-4 w-4" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                </svg>
                Loading…
              </>
            ) : (
              <>
                <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                  <path strokeLinecap="round" strokeLinejoin="round" d="M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
                </svg>
                Load Log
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

      {/* Terminal */}
      <div className="card overflow-hidden">
        {/* Terminal top bar */}
        <div className="bg-slate-800 px-5 py-3 flex items-center justify-between border-b border-slate-700">
          <div className="flex items-center gap-3">
            <div className="flex gap-1.5">
              <span className="w-3 h-3 rounded-full bg-red-500" />
              <span className="w-3 h-3 rounded-full bg-amber-400" />
              <span className="w-3 h-3 rounded-full bg-emerald-400" />
            </div>
            <span className="text-xs text-slate-400 font-mono">bancoair — extrato.log · LRECL=132</span>
          </div>
          {loaded && lines.length > 0 && (
            <span className="text-xs text-slate-500 font-mono">{lines.length} line{lines.length !== 1 ? 's' : ''}</span>
          )}
        </div>

        {/* Log content */}
        <div className="bg-slate-900 min-h-[360px] max-h-[600px] overflow-y-auto p-5">
          {!loaded ? (
            <div className="flex flex-col items-center justify-center h-64 text-center">
              <div className="w-10 h-10 rounded-xl bg-slate-800 flex items-center justify-center mb-3">
                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 text-slate-500" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
                  <path strokeLinecap="round" strokeLinejoin="round" d="M8 9l3 3-3 3m5 0h3M5 20h14a2 2 0 002-2V6a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
                </svg>
              </div>
              <p className="text-sm text-slate-500">Enter account and click <strong className="text-slate-400">Load Log</strong></p>
              <p className="text-xs text-slate-600 mt-1">The log shows statement processing records</p>
            </div>
          ) : lines.length === 0 ? (
            <div className="flex flex-col items-center justify-center h-64 text-center">
              <p className="text-sm text-slate-500">No log records found for this account.</p>
              <p className="text-xs text-slate-600 mt-1">Generate a statement first to see the records.</p>
            </div>
          ) : (
            <pre className="font-mono text-xs leading-relaxed space-y-0">
              {lines.map((line, i) => (
                <div key={i} className="flex gap-4 hover:bg-slate-800/50 px-1 rounded group">
                  <span className="text-slate-700 select-none w-8 text-right flex-shrink-0 group-hover:text-slate-500">
                    {i + 1}
                  </span>
                  <span className={lineColor(line)}>{line}</span>
                </div>
              ))}
            </pre>
          )}
        </div>
      </div>
    </div>
  );
}
