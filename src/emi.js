export function calculateEmi(principal, annualRate, months) {
  const monthlyRate = annualRate / 1200;
  if (monthlyRate === 0) return principal / months;

  const factor = (1 + monthlyRate) ** months;
  return principal * monthlyRate * factor / (factor - 1);
}

export function validateLoan(amount, rate, tenure, tenureUnit) {
  const errors = {};
  const principal = Number(amount);
  const annualRate = Number(rate);
  const duration = Number(tenure);

  if (amount.trim() === '' || !Number.isFinite(principal) || principal <= 0) {
    errors.amount = 'Enter a loan amount greater than ₹0.';
  } else if (principal > 1000000000) {
    errors.amount = 'Loan amount cannot exceed ₹100 crore.';
  } else if (Number(principal.toFixed(2)) !== principal) {
    errors.amount = 'Enter a loan amount with up to 2 decimal places.';
  }

  if (rate.trim() === '' || !Number.isFinite(annualRate) || annualRate < 0) {
    errors.rate = 'Enter a valid annual interest rate (0% or more).';
  } else if (annualRate > 100) {
    errors.rate = 'Interest rate cannot exceed 100%.';
  } else if (Number(annualRate.toFixed(3)) !== annualRate) {
    errors.rate = 'Enter an interest rate with up to 3 decimal places.';
  }

  if (tenure.trim() === '' || !Number.isFinite(duration) || !Number.isInteger(duration) || duration <= 0) {
    errors.tenure = 'Enter a whole-number tenure greater than 0.';
  } else if (tenureUnit === 'years' && duration > 30) {
    errors.tenure = 'Tenure cannot exceed 30 years.';
  } else if (tenureUnit === 'months' && duration > 360) {
    errors.tenure = 'Tenure cannot exceed 360 months.';
  }

  return errors;
}
