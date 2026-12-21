import client from './client.js'

/** LoanRules = { loanDays, maxBooksStudent, maxBooksLecturer, finePerDay, damageFineRate, lostFineRate, holdDays, maxRenewals } */
export const fetchLoanRules = () => client.get('/api/loan-rules').then((r) => r.data)

export const updateLoanRules = (data) => client.put('/api/loan-rules', data).then((r) => r.data)
