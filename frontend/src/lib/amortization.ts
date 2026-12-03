import type { CreditOperation, PaymentProgressStatus } from '@/lib/api';

export type SortDirection = 'asc' | 'desc';

export function sortByAmortization<T extends Pick<CreditOperation, 'amortizationPercentage'>>(
  operations: T[],
  direction: SortDirection,
): T[] {
  return operations
    .map((operation, index) => ({ operation, index }))
    .sort((left, right) => {
      const leftPercentage = validPercentage(left.operation.amortizationPercentage);
      const rightPercentage = validPercentage(right.operation.amortizationPercentage);
      if (leftPercentage === null || rightPercentage === null) {
        if (leftPercentage === rightPercentage) return left.index - right.index;
        return leftPercentage === null ? 1 : -1;
      }
      const difference = direction === 'asc'
        ? leftPercentage - rightPercentage
        : rightPercentage - leftPercentage;
      return difference || left.index - right.index;
    })
    .map(({ operation }) => operation);
}

export function validPercentage(value: number | null | undefined): number | null {
  if (value == null || !Number.isFinite(value)) return null;
  return Math.min(100, Math.max(0, value));
}

export function paymentProgressPresentation(status: PaymentProgressStatus | null | undefined) {
  switch (status) {
    case 'UP_TO_DATE':
      return { label: 'Payments up to date', trackClass: 'bg-blue-600', textClass: 'text-blue-700' };
    case 'NO_DUE_DATE':
      return { label: 'No installment due yet', trackClass: 'bg-slate-400', textClass: 'text-slate-600' };
    case 'OVERDUE_UNPAID':
      return { label: 'Overdue unpaid installment', trackClass: 'bg-amber-600', textClass: 'text-amber-700' };
    default:
      return { label: 'Payment status unavailable', trackClass: 'bg-slate-300', textClass: 'text-slate-600' };
  }
}
