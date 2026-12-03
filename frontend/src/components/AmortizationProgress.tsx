import type { CreditOperation } from '@/lib/api';
import { paymentProgressPresentation, validPercentage } from '@/lib/amortization';

const BRL = (value: number) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

export default function AmortizationProgress({ operation }: { operation: CreditOperation }) {
  const percentage = validPercentage(operation.amortizationPercentage);
  const presentation = paymentProgressPresentation(operation.paymentProgressStatus);
  const principal = operation.principalAmortized;
  const hasPrincipal = principal != null && Number.isFinite(principal);

  return (
    <div className="min-w-40 space-y-1.5">
      <div className="flex items-center justify-between gap-2 text-xs">
        <span className="font-medium text-slate-700">
          {hasPrincipal ? BRL(principal) : 'Unavailable'} amortized
        </span>
        <span className="font-semibold text-slate-700">
          {percentage === null ? 'Unavailable' : `${percentage.toFixed(2)}%`}
        </span>
      </div>
      {percentage === null ? (
        <div className="h-2 w-full rounded-full bg-slate-100" aria-hidden="true" />
      ) : (
        <div
          className="h-2 w-full overflow-hidden rounded-full bg-slate-100"
          role="progressbar"
          aria-label="Amortization progress"
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={percentage}
          aria-valuetext={`${percentage.toFixed(2)}% amortized`}
        >
          <div
            className={`h-full rounded-full ${presentation.trackClass}`}
            style={{ width: `${percentage}%` }}
          />
        </div>
      )}
      <span className={`block text-xs ${presentation.textClass}`}>{presentation.label}</span>
    </div>
  );
}
