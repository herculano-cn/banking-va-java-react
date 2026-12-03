'use client';

import { useEffect, useMemo, useState } from 'react';
import { listOperations, CreditOperation } from '@/lib/api';
import AmortizationProgress from '@/components/AmortizationProgress';
import { sortByAmortization, SortDirection } from '@/lib/amortization';

const STATUS: Record<string, { label: string; cls: string }> = {
  A: { label: 'Active',     cls: 'badge-green' },
  I: { label: 'Delinquent', cls: 'badge-red'   },
  Q: { label: 'Settled',    cls: 'badge-slate'  },
};

const BRL = (v: number) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v);

function KpiCard({ label, value, sub, color }: { label: string; value: string; sub?: string; color: string }) {
  return (
    <div className="kpi-card">
      <div className={`w-11 h-11 rounded-xl flex items-center justify-center flex-shrink-0 ${color}`}>
        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
          <path strokeLinecap="round" strokeLinejoin="round" d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
        </svg>
      </div>
      <div className="min-w-0">
        <p className="text-xs font-semibold text-slate-500 uppercase tracking-wide">{label}</p>
        <p className="text-xl font-bold text-slate-900 mt-0.5 truncate">{value}</p>
        {sub && <p className="text-xs text-slate-400 mt-0.5">{sub}</p>}
      </div>
    </div>
  );
}

function EmptyState({ hasQuery }: { hasQuery: boolean }) {
  return (
    <tr>
      <td colSpan={9}>
        <div className="flex flex-col items-center justify-center py-16 text-center">
          <div className="w-14 h-14 rounded-2xl bg-slate-100 flex items-center justify-center mb-4">
            <svg xmlns="http://www.w3.org/2000/svg" className="h-7 w-7 text-slate-400" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.2}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-3 7h3m-3 4h3m-6-4h.01M9 16h.01" />
            </svg>
          </div>
          <p className="text-sm font-semibold text-slate-700">
            {hasQuery ? 'No operations found' : 'Enter an account to search'}
          </p>
          <p className="text-xs text-slate-400 mt-1">
            {hasQuery
              ? 'Check the account number and try again.'
              : 'Enter the account number above and click Search.'}
          </p>
        </div>
      </td>
    </tr>
  );
}

export default function OperationsPage() {
  const [account, setAccount]     = useState('0042000001');
  const [ops, setOps]             = useState<CreditOperation[]>([]);
  const [loading, setLoading]     = useState(false);
  const [error, setError]         = useState<string | null>(null);
  const [hasSearched, setHasSearched] = useState(false);
  const [sortDirection, setSortDirection] = useState<SortDirection>('asc');

  const search = async () => {
    if (!account.trim()) return;
    setLoading(true);
    setError(null);
    setHasSearched(true);
    try {
      const { data } = await listOperations(account.trim());
      setOps(data);
    } catch (e: any) {
      setError(e.response?.data?.message ?? 'Could not load operations.');
      setOps([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { search(); }, []);

  const active      = ops.filter(o => o.status === 'A').length;
  const delinquent  = ops.filter(o => o.status === 'I').length;
  const totalBalance = ops.reduce((s, o) => s + (o.outstandingBalance || 0), 0);
  const sortedOps = useMemo(() => sortByAmortization(ops, sortDirection), [ops, sortDirection]);

  return (
    <div className="space-y-6">
      {/* Page header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0">
          <h1 className="text-2xl font-bold text-slate-900">Credit Operations</h1>
          <p className="text-sm text-slate-500 mt-0.5">Query the credit portfolio by account</p>
        </div>
        <a href="/operations/new" className="btn-primary">
          <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 4v16m8-8H4" />
          </svg>
          New Operation
        </a>
      </div>

      {/* Search */}
      <div className="card p-4">
        <div className="flex flex-col items-stretch gap-3 sm:flex-row sm:items-end">
          <div className="w-full flex-1 sm:max-w-xs">
            <label className="form-label">Account Number</label>
            <input
              type="text"
              value={account}
              onChange={e => setAccount(e.target.value)}
              onKeyDown={e => e.key === 'Enter' && search()}
              placeholder="Ex.: 0042000001"
              maxLength={10}
              className="form-input font-mono"
            />
          </div>
          <button onClick={search} disabled={loading} className="btn-primary self-start sm:self-auto">
            {loading ? (
              <>
                <svg className="animate-spin h-4 w-4" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                </svg>
                Searching…
              </>
            ) : (
              <>
                <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                  <path strokeLinecap="round" strokeLinejoin="round" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
                </svg>
                Search
              </>
            )}
          </button>
        </div>
      </div>

      {error && (
        <div className="alert-error">
          <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 mt-0.5 flex-shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          {error}
        </div>
      )}

      {/* KPIs */}
      {ops.length > 0 && (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          <KpiCard label="Total Operations" value={String(ops.length)} color="bg-blue-50 text-blue-600" />
          <KpiCard label="Total Balance"         value={BRL(totalBalance)} color="bg-violet-50 text-violet-600" />
          <KpiCard label="Active"              value={String(active)}    sub={`${Math.round(active / ops.length * 100)}% of total`} color="bg-emerald-50 text-emerald-600" />
          <KpiCard label="Delinquent"       value={String(delinquent)} sub={delinquent > 0 ? `${Math.round(delinquent / ops.length * 100)}% of total` : 'No delinquency'} color="bg-red-50 text-red-500" />
        </div>
      )}

      {/* Table */}
      <div className="table-container">
        <div className="table-header">
          <div>
            <h2 className="text-sm font-semibold text-slate-800">Credit Portfolio</h2>
            {ops.length > 0 && (
              <p className="text-xs text-slate-500 mt-0.5">Account {account} · {ops.length} operation{ops.length !== 1 ? 's' : ''}</p>
            )}
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="data-table w-max min-w-full">
            <thead>
              <tr>
                <th>Contract</th>
                <th>Modality</th>
                <th className="right">Original Value</th>
                <th className="center">Installments</th>
                <th className="center">Paid</th>
                <th className="right">Outstanding Bal.</th>
                <th className="center">Next Due</th>
                <th className="center">Status</th>
                <th aria-sort={sortDirection === 'asc' ? 'ascending' : 'descending'}>
                  <button
                    type="button"
                    className="inline-flex items-center gap-1 rounded focus:outline-none focus:ring-2 focus:ring-blue-500"
                    aria-label={`Sort by amortization percentage, currently ${sortDirection === 'asc' ? 'ascending' : 'descending'}`}
                    onClick={() => setSortDirection(current => current === 'asc' ? 'desc' : 'asc')}
                  >
                    Amortization progress
                    <span aria-hidden="true">{sortDirection === 'asc' ? '↑' : '↓'}</span>
                  </button>
                </th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={9} className="text-center py-16">
                    <div className="inline-flex items-center gap-2 text-slate-500 text-sm">
                      <svg className="animate-spin h-4 w-4" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                        <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                        <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                      </svg>
                      Loading operations…
                    </div>
                  </td>
                </tr>
              ) : ops.length === 0 ? (
                <EmptyState hasQuery={hasSearched} />
              ) : (
                sortedOps.map((op, i) => {
                  const st = STATUS[op.status] ?? { label: op.status, cls: 'badge-slate' };
                  return (
                    <tr key={i}>
                      <td>
                        <span className="font-mono text-xs bg-slate-100 text-slate-700 px-2 py-0.5 rounded">
                          {op.contractNumber}
                        </span>
                      </td>
                      <td>
                        <span className="font-medium text-slate-800">{op.modalityDescription}</span>
                        <span className="ml-1.5 text-xs text-slate-400">{op.modalityCode}</span>
                      </td>
                      <td className="right">{BRL(op.originalValue)}</td>
                      <td className="center text-slate-600">{op.totalInstallments}</td>
                      <td className="center">
                        <span className={`font-medium ${op.paidInstallments === op.totalInstallments ? 'text-emerald-600' : 'text-slate-700'}`}>
                          {op.paidInstallments}
                        </span>
                      </td>
                      <td className="right font-bold text-slate-900">{BRL(op.outstandingBalance)}</td>
                      <td className="center font-mono text-xs text-slate-600">{op.nextDueDate}</td>
                      <td className="center">
                        <span className={st.cls}>{st.label}</span>
                      </td>
                      <td>
                        <AmortizationProgress operation={op} />
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
            {ops.length > 0 && (
              <tfoot>
                <tr>
                  <td colSpan={5} className="font-semibold text-slate-700">
                    {ops.length} operation{ops.length !== 1 ? 's' : ''}
                  </td>
                  <td className="right font-bold text-slate-900">{BRL(totalBalance)}</td>
                  <td colSpan={3} />
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </div>
    </div>
  );
}
