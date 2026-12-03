// API client — centralized Axios instance for all backend calls
// Replaces: extrato-cli.sh HTTP calls and COBOL CALL statements

import axios from 'axios';

const api = axios.create({
  baseURL: '/api/v1',
  headers: { 'Content-Type': 'application/json' },
  timeout: 30000, // 30s — mirrors JCL TIME=30 minutes max, API calls much shorter
});

// ─── Types ────────────────────────────────────────────────────────────────────

export interface CreditOperation {
  accountNumber:      string;
  contractNumber:     string;
  modalityCode:       string;
  modalityDescription:string;
  originalValue:      number;
  totalInstallments:  number;
  paidInstallments:   number;
  outstandingBalance: number;
  nextDueDate:        string;  // DD/MM/YYYY
  status:             string;
  statusDescription:  string;
  principalAmortized?: number | null;
  amortizationPercentage?: number | null;
  paymentProgressStatus?: PaymentProgressStatus | null;
}

export type PaymentProgressStatus = 'UP_TO_DATE' | 'NO_DUE_DATE' | 'OVERDUE_UNPAID';

export interface CreditOperationRequest {
  accountNumber:     string;
  contractNumber:    string;
  modalityCode:      string;
  originalValue:     number;
  totalInstallments: number;
  paidInstallments:  number;
  outstandingBalance:number;
  nextDueDate:       string;  // YYYY-MM-DD
  status:            string;
}

export interface StatementResult {
  returnCode:     number;
  operationCount: number;
  lineCount:      number;
  errorCount:     number;
  totalBalance:   number;
  statementFile:  string;
  logFile:        string;
  message:        string;
}

// ─── Credit Operations API ───────────────────────────────────────────────────
// Replaces: extrato-cli.sh menu options 1 and 2

/** Register a new credit operation — menu 1 (Register) */
export const registerOperation = (data: CreditOperationRequest) =>
  api.post<CreditOperation>('/operations', data);

/** List all operations for an account — menu 2 (List) */
export const listOperations = (accountNumber: string) =>
  api.get<CreditOperation[]>(`/operations/${accountNumber}`);

/** Query active/inactive portfolio — PGMLECRD cursor */
export const getPortfolio = (accountNumber: string, referenceDate?: string) =>
  api.get<CreditOperation[]>(`/operations/${accountNumber}/portfolio`, {
    params: referenceDate ? { referenceDate } : {},
  });

// ─── Statement API ────────────────────────────────────────────────────────────
// Replaces: extrato-cli.sh menu options 3, 4, 5 and EXTCRDJ JCL batch

/** Generate statement — menu 3 (Generate Statement) / EXTCRDJ STEP010 */
export const generateStatement = (accountNumber: string, agencyCode?: string, referenceDate?: string) =>
  api.post<StatementResult>('/statements/generate', null, {
    params: { accountNumber, ...(agencyCode && { agencyCode }), ...(referenceDate && { referenceDate }) },
  });

/** Get log lines — menu 5 (View Log) / list-log.sh */
export const getStatementLog = (accountNumber: string, agencyCode?: string, referenceDate?: string) =>
  api.get<string[]>('/statements/log', {
    params: { accountNumber, ...(agencyCode && { agencyCode }), ...(referenceDate && { referenceDate }) },
  });

/** Download URL — menu 4 (Raw File) / IEBGENER */
export const getDownloadUrl = (accountNumber: string, agencyCode?: string, referenceDate?: string) => {
  const params = new URLSearchParams({ accountNumber });
  if (agencyCode) params.append('agencyCode', agencyCode);
  if (referenceDate) params.append('referenceDate', referenceDate);
  return `/api/v1/statements/download?${params.toString()}`;
};

export default api;
