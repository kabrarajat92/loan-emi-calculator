import assert from 'node:assert/strict';
import test from 'node:test';
import { calculateEmi, validateLoan } from './emi.js';

test('calculates reducing-balance EMI and handles zero interest', () => {
  assert.equal(calculateEmi(1000000, 9, 60).toFixed(2), '20758.36');
  assert.equal(calculateEmi(120000, 0, 12), 10000);
});

test('accepts supported loan details and rejects invalid precision and fractional tenure', () => {
  assert.deepEqual(validateLoan('1000000', '9', '5', 'years'), {});
  assert.deepEqual(validateLoan('1000000.001', '9.0001', '1.5', 'years'), {
    amount: 'Enter a loan amount with up to 2 decimal places.',
    rate: 'Enter an interest rate with up to 3 decimal places.',
    tenure: 'Enter a whole-number tenure greater than 0.'
  });
});

test('enforces tenure limits in years and months', () => {
  assert.equal(validateLoan('100000', '9', '31', 'years').tenure, 'Tenure cannot exceed 30 years.');
  assert.equal(validateLoan('100000', '9', '361', 'months').tenure, 'Tenure cannot exceed 360 months.');
  assert.deepEqual(validateLoan('100000', '9', '360', 'months'), {});
});
