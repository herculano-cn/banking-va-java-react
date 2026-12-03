import { describe, expect, it } from '@jest/globals';
import { render, screen } from '@testing-library/react';
import AmortizationProgress from './AmortizationProgress';
import type { CreditOperation } from '@/lib/api';

const operation = (overrides: Partial<CreditOperation> = {}): CreditOperation => ({
  accountNumber: '0042000001',
  contractNumber: '00423100000001',
  modalityCode: 'CPE',
  modalityDescription: 'PERSONAL CREDIT',
  originalValue: 1000,
  totalInstallments: 12,
  paidInstallments: 2,
  outstandingBalance: 800,
  nextDueDate: '',
  status: 'A',
  statusDescription: 'ACTIVE',
  principalAmortized: 250,
  amortizationPercentage: 25,
  paymentProgressStatus: 'OVERDUE_UNPAID',
  ...overrides,
});

describe('AmortizationProgress', () => {
  it('renders financial labels, accessible value, and explicit overdue state without losing percent', () => {
    render(<AmortizationProgress operation={operation()} />);

    expect(screen.getByText(/R\$\s*250,00 amortized/)).toBeTruthy();
    expect(screen.getByText('25.00%')).toBeTruthy();
    expect(screen.getByRole('progressbar', { name: 'Amortization progress' })
      .getAttribute('aria-valuenow')).toBe('25');
    expect(screen.getByText('Overdue unpaid installment')).toBeTruthy();
  });

  it('shows unavailable labels and no progress value when financial data is missing or invalid', () => {
    render(<AmortizationProgress operation={operation({
      principalAmortized: null,
      amortizationPercentage: Number.NaN,
      paymentProgressStatus: null,
    })} />);

    expect(screen.getByText('Unavailable amortized')).toBeTruthy();
    expect(screen.getByText('Unavailable')).toBeTruthy();
    expect(screen.queryByRole('progressbar')).toBeNull();
    expect(screen.getByText('Payment status unavailable')).toBeTruthy();
  });

  it('uses explicit no-due-date styling rather than inferring from missing due date', () => {
    const { container } = render(<AmortizationProgress operation={operation({
      nextDueDate: '',
      paymentProgressStatus: 'NO_DUE_DATE',
    })} />);

    expect(screen.getByText('No installment due yet')).toBeTruthy();
    expect(container.querySelector('[role="progressbar"] > div')?.classList.contains('bg-slate-400'))
      .toBe(true);
  });
});
