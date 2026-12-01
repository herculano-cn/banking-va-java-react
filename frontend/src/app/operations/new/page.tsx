'use client';

import { useState } from 'react';
import { registerOperation, CreditOperationRequest } from '@/lib/api';

const MODALITIES = [
  { code: 'CPE', label: 'CPE — Personal Credit' },
  { code: 'CSG', label: 'CSG — Payroll Loan' },
  { code: 'CDC', label: 'CDC — Installment Plan' },
  { code: 'RF',  label: 'RF  — Real Estate Loan' },
  { code: 'VEI', label: 'VEI — Vehicle Loan' },
  { code: 'CHQ', label: 'CHQ — Overdraft' },
  { code: 'ANT', label: 'ANT — Receivables Adv.' },
  { code: 'OUT', label: 'OUT — Others' },
];

const BLANK: CreditOperationRequest = {
  accountNumber: '',
  contractNumber: '',
  modalityCode: 'CPE',
  originalValue: 0,
  totalInstallments: 1,
  paidInstallments: 0,
  outstandingBalance: 0,
  nextDueDate: '',
  status: 'A',
};

function Field({ label, required, children }: { label: string; required?: boolean; children: React.ReactNode }) {
  return (
    <div>
      <label className="form-label">
        {label}
        {required && <span className="text-red-400 ml-0.5">*</span>}
      </label>
      {children}
    </div>
  );
}

export default function NewOperationPage() {
  const [form, setForm]       = useState<CreditOperationRequest>(BLANK);
  const [loading, setLoading] = useState(false);
  const [success, setSuccess] = useState(false);
  const [error, setError]     = useState<string | null>(null);

  const set = (key: keyof CreditOperationRequest, val: string | number) =>
    setForm(f => ({ ...f, [key]: val }));

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    setSuccess(false);
    try {
      await registerOperation(form);
      setSuccess(true);
      setForm(BLANK);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err: any) {
      setError(err.response?.data?.message ?? 'Error registering operation. Check the data and try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">New Credit Operation</h1>
        <p className="text-sm text-slate-500 mt-0.5">Register a new operation in the credit portfolio</p>
      </div>

      {success && (
        <div className="alert-success">
          <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 mt-0.5 flex-shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <div>
            <p className="font-semibold">Operation registered successfully!</p>
            <p className="text-xs mt-0.5 opacity-80">The operation has been registered and is available for query.</p>
          </div>
        </div>
      )}

      {error && (
        <div className="alert-error">
          <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 mt-0.5 flex-shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-5">
        {/* Identification */}
        <div className="card p-6 space-y-5">
          <div className="flex items-center gap-2 pb-4 border-b border-slate-100">
            <div className="w-7 h-7 rounded-lg bg-blue-50 flex items-center justify-center">
              <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 text-blue-600" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                <path strokeLinecap="round" strokeLinejoin="round" d="M10 6H5a2 2 0 00-2 2v9a2 2 0 002 2h14a2 2 0 002-2V8a2 2 0 00-2-2h-5m-4 0V5a2 2 0 114 0v1m-4 0a2 2 0 104 0m-5 8a2 2 0 100-4 2 2 0 000 4zm0 0c1.306 0 2.417.835 2.83 2M9 14a3.001 3.001 0 00-2.83 2M15 11h3m-3 4h2" />
              </svg>
            </div>
            <h2 className="text-sm font-semibold text-slate-800">Identification</h2>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <Field label="Account Number" required>
              <input type="text" value={form.accountNumber} onChange={e => set('accountNumber', e.target.value)}
                maxLength={10} placeholder="0042000001" required className="form-input font-mono" />
            </Field>
            <Field label="Contract Number" required>
              <input type="text" value={form.contractNumber} onChange={e => set('contractNumber', e.target.value)}
                maxLength={14} placeholder="00423100000001" required className="form-input font-mono" />
            </Field>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <Field label="Modality" required>
              <select value={form.modalityCode} onChange={e => set('modalityCode', e.target.value)}
                className="form-select" required>
                {MODALITIES.map(m => <option key={m.code} value={m.code}>{m.label}</option>)}
              </select>
            </Field>
            <Field label="Status" required>
              <select value={form.status} onChange={e => set('status', e.target.value)}
                className="form-select" required>
                <option value="A">A — Active</option>
                <option value="I">I — Delinquent</option>
                <option value="Q">Q — Settled</option>
              </select>
            </Field>
          </div>
        </div>

        {/* Values */}
        <div className="card p-6 space-y-5">
          <div className="flex items-center gap-2 pb-4 border-b border-slate-100">
            <div className="w-7 h-7 rounded-lg bg-emerald-50 flex items-center justify-center">
              <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4 text-emerald-600" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
              </svg>
            </div>
            <h2 className="text-sm font-semibold text-slate-800">Values and Installments</h2>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <Field label="Original Value (R$)" required>
              <input type="number" min={0} step="0.01" value={form.originalValue || ''}
                onChange={e => set('originalValue', parseFloat(e.target.value) || 0)}
                placeholder="0,00" required className="form-input font-mono" />
            </Field>
            <Field label="Outstanding Balance (R$)" required>
              <input type="number" min={0} step="0.01" value={form.outstandingBalance || ''}
                onChange={e => set('outstandingBalance', parseFloat(e.target.value) || 0)}
                placeholder="0,00" required className="form-input font-mono" />
            </Field>
          </div>

          <div className="grid grid-cols-3 gap-4">
            <Field label="Total Installments" required>
              <input type="number" min={1} value={form.totalInstallments || ''}
                onChange={e => set('totalInstallments', parseInt(e.target.value) || 1)}
                required className="form-input text-center font-mono" />
            </Field>
            <Field label="Paid Installments">
              <input type="number" min={0} value={form.paidInstallments === 0 ? '' : form.paidInstallments}
                onChange={e => set('paidInstallments', parseInt(e.target.value) || 0)}
                placeholder="0" className="form-input text-center font-mono" />
            </Field>
            <Field label="Next Due Date" required>
              <input type="date" value={form.nextDueDate}
                onChange={e => set('nextDueDate', e.target.value)}
                required className="form-input" />
            </Field>
          </div>
        </div>

        {/* Actions */}
        <div className="flex items-center justify-between pt-1">
          <a href="/operations" className="btn-secondary">
            <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M10 19l-7-7m0 0l7-7m-7 7h18" />
            </svg>
            Cancel
          </a>
          <button type="submit" disabled={loading} className="btn-primary">
            {loading ? (
              <>
                <svg className="animate-spin h-4 w-4" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                </svg>
                Registering…
              </>
            ) : (
              <>
                <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
                  <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
                </svg>
                Register Operation
              </>
            )}
          </button>
        </div>
      </form>
    </div>
  );
}
