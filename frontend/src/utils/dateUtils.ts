function addDays(base: Date, days: number): string {
  const d = new Date(base)
  d.setDate(d.getDate() + days)
  return d.toISOString().slice(0, 10)
}

export function getDefaultRecruitStart(): string {
  return `${addDays(new Date(), 0)}T09:00`
}

export function getDefaultRecruitEnd(): string {
  return `${addDays(new Date(), 9)}T23:59`
}

export function getDefaultPaymentDeadline(): string {
  return `${addDays(new Date(), 11)}T23:59`
}
