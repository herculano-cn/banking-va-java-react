import { describe, expect, it } from '@jest/globals';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { listOperations } from '@/lib/api';
import OperationsPage from './page';

declare const jest: typeof import('@jest/globals').jest;

jest.mock('@/lib/api', () => ({
  listOperations: jest.fn(),
}));

const operations = [
  {
    accountNumber: '0042000001', contractNumber: 'UNKNOWN', modalityCode: 'CPE', modalityDescription: 'Personal Credit',
    originalValue: 1000, totalInstallments: 12, paidInstallments: 12, outstandingBalance: 0,
    nextDueDate: '', status: 'I', statusDescription: 'DELINQUENT',
  },
  {
    accountNumber: '0042000001', contractNumber: 'OVERDUE', modalityCode: 'CPE', modalityDescription: 'Personal Credit',
    originalValue: 1000, totalInstallments: 12, paidInstallments: 3, outstandingBalance: 700,
    nextDueDate: '01/01/2026', status: 'A', statusDescription: 'ACTIVE',
    principalAmortized: 250, amortizationPercentage: 25, paymentProgressStatus: 'OVERDUE_UNPAID',
  },
  {
    accountNumber: '0042000001', contractNumber: 'NO-DUE', modalityCode: 'CPE', modalityDescription: 'Personal Credit',
    originalValue: 1000, totalInstallments: 12, paidInstallments: 1, outstandingBalance: 900,
    nextDueDate: '', status: 'A', statusDescription: 'ACTIVE',
    principalAmortized: 100, amortizationPercentage: 10, paymentProgressStatus: 'NO_DUE_DATE',
  },
  {
    accountNumber: '0042000001', contractNumber: 'UP-TO-DATE', modalityCode: 'CPE', modalityDescription: 'Personal Credit',
    originalValue: 1000, totalInstallments: 12, paidInstallments: 5, outstandingBalance: 500,
    nextDueDate: '15/12/2026', status: 'I', statusDescription: 'DELINQUENT',
    principalAmortized: 500, amortizationPercentage: 50, paymentProgressStatus: 'UP_TO_DATE',
  },
] as Awaited<ReturnType<typeof listOperations>>['data'];
const mockedListOperations = jest.mocked(listOperations);

const rowContracts = () => screen.getAllByRole('row').slice(1, -1)
  .map(row => within(row).getAllByRole('cell')[0].textContent?.trim());

describe('OperationsPage amortization progress', () => {
  it('renders explicit states without inferring financial progress and sorts rows accessibly', async () => {
    mockedListOperations.mockResolvedValue({ data: operations } as Awaited<ReturnType<typeof listOperations>>);
    render(<OperationsPage />);

    await screen.findByText('Payment status unavailable');
    expect(rowContracts()).toEqual(['NO-DUE', 'OVERDUE', 'UP-TO-DATE', 'UNKNOWN']);
    expect(screen.getByText('No installment due yet')).toBeTruthy();
    expect(screen.getByText('Overdue unpaid installment')).toBeTruthy();
    expect(screen.getByText('Payments up to date')).toBeTruthy();

    const overdueRow = screen.getByText('OVERDUE').closest('tr');
    expect(within(overdueRow!).getByRole('progressbar', { name: 'Amortization progress' })
      .getAttribute('aria-valuenow')).toBe('25');
    expect(within(overdueRow!).getByText('25.00%')).toBeTruthy();

    const unknownRow = screen.getByText('UNKNOWN').closest('tr');
    expect(within(unknownRow!).getByText('Unavailable')).toBeTruthy();
    expect(within(unknownRow!).queryByRole('progressbar')).toBeNull();

    const sortButton = screen.getByRole('button', { name: 'Sort by amortization percentage, currently ascending' });
    fireEvent.click(sortButton);
    await waitFor(() => expect(rowContracts()).toEqual(['UP-TO-DATE', 'OVERDUE', 'NO-DUE', 'UNKNOWN']));
    expect(sortButton.closest('th')?.getAttribute('aria-sort')).toBe('descending');
  });
});
