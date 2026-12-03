import { describe, expect, it } from '@jest/globals';
import { paymentProgressPresentation, sortByAmortization, validPercentage } from './amortization';

describe('amortization progress presentation helpers', () => {
  it('sorts ascending and descending with missing percentages last in either direction', () => {
    const operations = [
      { id: 'missing', amortizationPercentage: null },
      { id: 'high', amortizationPercentage: 80 },
      { id: 'low', amortizationPercentage: 10 },
      { id: 'not-finite', amortizationPercentage: Number.NaN },
    ];

    expect(sortByAmortization(operations, 'asc').map(({ id }) => id))
      .toEqual(['low', 'high', 'missing', 'not-finite']);
    expect(sortByAmortization(operations, 'desc').map(({ id }) => id))
      .toEqual(['high', 'low', 'missing', 'not-finite']);
  });

  it('preserves original ordering for equal percentages', () => {
    const tied = [
      { id: 'first', amortizationPercentage: 40 },
      { id: 'second', amortizationPercentage: 40 },
      { id: 'third', amortizationPercentage: 40 },
    ];

    expect(sortByAmortization(tied, 'asc')).toEqual(tied);
    expect(sortByAmortization(tied, 'desc')).toEqual(tied);
  });

  it('clamps finite percentage values and rejects missing or invalid values', () => {
    expect(validPercentage(-3)).toBe(0);
    expect(validPercentage(120)).toBe(100);
    expect(validPercentage(25.5)).toBe(25.5);
    expect(validPercentage(Number.NaN)).toBeNull();
    expect(validPercentage(Number.POSITIVE_INFINITY)).toBeNull();
    expect(validPercentage(null)).toBeNull();
  });

  it('uses explicit payment status for label and color, with unknown status neutral', () => {
    expect(paymentProgressPresentation('UP_TO_DATE')).toMatchObject({
      label: 'Payments up to date', trackClass: 'bg-blue-600',
    });
    expect(paymentProgressPresentation('NO_DUE_DATE')).toMatchObject({
      label: 'No installment due yet', trackClass: 'bg-slate-400',
    });
    expect(paymentProgressPresentation('OVERDUE_UNPAID')).toMatchObject({
      label: 'Overdue unpaid installment', trackClass: 'bg-amber-600',
    });
    expect(paymentProgressPresentation(null)).toMatchObject({
      label: 'Payment status unavailable', trackClass: 'bg-slate-300',
    });
  });
});
