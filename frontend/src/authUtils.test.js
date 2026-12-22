import assert from 'node:assert/strict';
import test from 'node:test';
import { getPasswordStrength } from './authUtils.js';

test('password guidance distinguishes empty, short, and varied passwords', () => {
  assert.deepEqual(getPasswordStrength(''), { score: 0, label: 'Add a password' });
  assert.deepEqual(getPasswordStrength('short'), { score: 0, label: 'Weak' });
  assert.deepEqual(getPasswordStrength('longpassword'), { score: 1, label: 'Weak' });
  assert.deepEqual(getPasswordStrength('Loanwise2026!Secure'), { score: 4, label: 'Very strong' });
});
