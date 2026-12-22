import { useEffect, useMemo, useState } from 'react';
import { Calculator, IndianRupee, Percent, CalendarDays, RotateCcw, LogOut, Save, Trash2, Eye, EyeOff, ShieldCheck, ArrowUpRight } from 'lucide-react';
import { apiRequest, refreshSession, setCurrentAccessToken } from './api.js';
import { calculateEmi, validateLoan } from './emi.js';
import { getPasswordStrength } from './authUtils.js';

const currency = new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', maximumFractionDigits: 0
});
const dateTime = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' });
const rememberedEmailKey = 'loanwise.rememberedEmail';

function getRememberedEmail() {
  try {
    return { email: window.localStorage.getItem(rememberedEmailKey) || '', error: '' };
  } catch (error) {
    if (!(error instanceof DOMException)) throw error;
    return { email: '', error: 'This browser blocked local storage, so your email cannot be remembered.' };
  }
}

function getAccountErrorMessage(error) {
  if (error instanceof TypeError) {
    return 'Cannot reach the account service. Start the Java backend to use sign-in and saved history; EMI calculations still work.';
  }
  if (error.status >= 500) {
    return `The account service returned HTTP ${error.status}. Check the Java backend and database; EMI calculations still work.`;
  }
  return error.message;
}

export default function App() {
  const [amount, setAmount] = useState('1000000');
  const [rate, setRate] = useState('9');
  const [tenure, setTenure] = useState('5');
  const [tenureUnit, setTenureUnit] = useState('years');
  const [accessToken, setAccessToken] = useState(null);
  const [account, setAccount] = useState(null);
  const [authMode, setAuthMode] = useState(() => {
    if (window.location.pathname === '/verify-email') return 'verify';
    if (window.location.pathname === '/reset-password' && new URLSearchParams(window.location.search).has('token')) return 'reset';
    return 'login';
  });
  const [rememberedEmail] = useState(getRememberedEmail);
  const [email, setEmail] = useState(rememberedEmail.email);
  const [rememberEmail, setRememberEmail] = useState(Boolean(rememberedEmail.email));
  const [rememberEmailError, setRememberEmailError] = useState(rememberedEmail.error);
  const [password, setPassword] = useState('');
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [authMessage, setAuthMessage] = useState('');
  const [authError, setAuthError] = useState('');
  const [authBusy, setAuthBusy] = useState(false);
  const [saving, setSaving] = useState(false);
  const [saveMessage, setSaveMessage] = useState('');
  const [history, setHistory] = useState({ items: [], page: 0, totalPages: 0, totalItems: 0 });
  const [historyPage, setHistoryPage] = useState(0);
  const [historyVersion, setHistoryVersion] = useState(0);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [historyError, setHistoryError] = useState('');

  const errors = useMemo(() => {
    return validateLoan(amount, rate, tenure, tenureUnit);
  }, [amount, rate, tenure, tenureUnit]);

  const result = useMemo(() => {
    if (Object.keys(errors).length) return null;
    const principal = Number(amount);
    const months = Number(tenure) * (tenureUnit === 'years' ? 12 : 1);
    const emi = calculateEmi(principal, Number(rate), months);
    return {
      principal,
      annualRate: Number(rate),
      tenureMonths: months,
      emi,
      totalInterest: emi * months - principal,
      totalPayment: emi * months
    };
  }, [amount, rate, tenure, tenureUnit, errors]);
  const passwordStrength = getPasswordStrength(password);

  useEffect(() => {
    let active = true;
    refreshSession()
      .then(session => {
        if (!active) return;
        setCurrentAccessToken(session.accessToken);
        setAccessToken(session.accessToken);
        setAccount({ id: session.userId, email: session.email });
      })
      .catch(() => {
        // Session restoration is best-effort; show account errors after user-initiated actions.
      });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!accessToken) {
      setHistory({ items: [], page: 0, totalPages: 0, totalItems: 0 });
      return undefined;
    }

    let active = true;
    setHistoryLoading(true);
    setHistoryError('');
    apiRequest(`/calculations?page=${historyPage}&size=5`, { token: accessToken })
      .then(data => { if (active) setHistory(data); })
      .catch(error => { if (active) setHistoryError(getAccountErrorMessage(error)); })
      .finally(() => { if (active) setHistoryLoading(false); });
    return () => { active = false; };
  }, [accessToken, historyPage, historyVersion]);

  const update = setter => event => setter(event.target.value);
  const reset = () => {
    setAmount('1000000'); setRate('9'); setTenure('5'); setTenureUnit('years');
  };

  const handleAuth = async event => {
    event.preventDefault();
    setAuthBusy(true);
    setAuthError('');
    setAuthMessage('');
    try {
      if (authMode === 'login') {
        const session = await apiRequest('/auth/login', { method: 'POST', body: { email, password } });
        setCurrentAccessToken(session.accessToken);
        setAccessToken(session.accessToken);
        setAccount({ id: session.userId, email: session.email });
        setHistoryPage(0);
        setPassword('');
        setPasswordVisible(false);
        if (rememberEmail) {
          try {
            window.localStorage.setItem(rememberedEmailKey, email.trim());
            setRememberEmailError('');
            setAuthMessage('You are signed in. Your email will be remembered on this device.');
          } catch (error) {
            if (!(error instanceof DOMException)) throw error;
            setRememberEmailError('This browser blocked local storage, so your email was not remembered.');
            setAuthMessage('You are signed in.');
          }
        } else {
          setAuthMessage('You are signed in.');
        }
      } else if (authMode === 'register') {
        const response = await apiRequest('/auth/register', { method: 'POST', body: { email, password } });
        setAuthMode('login');
        setPassword('');
        setPasswordVisible(false);
        setAuthMessage(response.message);
      } else if (authMode === 'forgot') {
        const response = await apiRequest('/auth/password-reset', { method: 'POST', body: { email } });
        setAuthMessage(response.message);
      } else if (authMode === 'reset') {
        const token = new URLSearchParams(window.location.search).get('token');
        const response = await apiRequest('/auth/password-reset/confirm', {
          method: 'POST',
          body: { token, password }
        });
        window.history.replaceState(null, '', '/');
        setAuthMode('login');
        setPassword('');
        setPasswordVisible(false);
        setAuthMessage(response.message);
      } else if (authMode === 'verify') {
        const token = new URLSearchParams(window.location.search).get('token');
        const response = await apiRequest('/auth/verify-email', { method: 'POST', body: { token } });
        window.history.replaceState(null, '', '/');
        setAuthMode('login');
        setPasswordVisible(false);
        setAuthMessage(response.message);
      }
    } catch (error) {
      setAuthError(getAccountErrorMessage(error));
    } finally {
      setAuthBusy(false);
    }
  };

  const logout = async () => {
    setAuthError('');
    try {
      await apiRequest('/auth/logout', { method: 'POST' });
    } catch (error) {
      setAuthError(getAccountErrorMessage(error));
    } finally {
      setCurrentAccessToken(null);
      setAccessToken(null);
      setAccount(null);
      setHistoryPage(0);
    }
  };

  const resendVerification = async () => {
    setAuthError('');
    setAuthMessage('');
    if (!email.trim()) {
      setAuthError('Enter your email address first.');
      return;
    }
    try {
      const response = await apiRequest('/auth/resend-verification', { method: 'POST', body: { email } });
      setAuthMessage(response.message);
    } catch (error) {
      setAuthError(getAccountErrorMessage(error));
    }
  };

  const saveCalculation = async () => {
    if (!result || !accessToken) return;
    setSaving(true);
    setSaveMessage('');
    try {
      await apiRequest('/calculations', {
        method: 'POST',
        token: accessToken,
        body: {
          principal: result.principal.toFixed(2),
          annualRate: result.annualRate.toFixed(3),
          tenureMonths: result.tenureMonths
        }
      });
      setSaveMessage('Calculation saved to your history.');
      setHistoryPage(0);
      setHistoryVersion(version => version + 1);
    } catch (error) {
      setSaveMessage(getAccountErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const deleteCalculation = async id => {
    setHistoryError('');
    try {
      await apiRequest(`/calculations/${id}`, { method: 'DELETE', token: accessToken });
      setHistoryPage(0);
      setHistoryVersion(version => version + 1);
    } catch (error) {
      setHistoryError(getAccountErrorMessage(error));
    }
  };

  const switchAuthMode = mode => {
    setAuthMode(mode);
    setAuthMessage('');
    setAuthError('');
    setPassword('');
    setPasswordVisible(false);
  };

  const updateRememberEmail = event => {
    const shouldRemember = event.target.checked;
    setRememberEmail(shouldRemember);
    setRememberEmailError('');
    if (!shouldRemember) {
      try {
        window.localStorage.removeItem(rememberedEmailKey);
      } catch (error) {
        if (!(error instanceof DOMException)) throw error;
        setRememberEmailError('This browser blocked local storage, so the saved email could not be removed.');
      }
    }
  };

  const authHeading = {
    login: 'Sign in to your account',
    register: 'Create your account',
    forgot: 'Reset your password',
    reset: 'Choose a new password',
    verify: 'Verify your email'
  }[authMode];

  return (
    <main className="page">
      <header className="topbar">
        <a className="brand" href="/" aria-label="LoanWise home">
          <span className="brand-icon"><Calculator size={21} /><i /></span>
          <span className="brand-name">Loan<span className="brand-accent">Wise</span><small>SMARTER LOAN PLANNING</small></span>
        </a>
        <span className="tag"><ShieldCheck size={14} /> FINANCIAL PLANNING TOOL</span>
      </header>

      <section className="intro">
        <div className="eyebrow"><span /> PLAN YOUR NEXT MOVE</div>
        <h1>Borrow with clarity.<br /><span>Plan with confidence.</span></h1>
        <p>Know your monthly payment before you commit. Explore the numbers, compare scenarios, and make your next move confidently.</p>
        <div className="intro-points"><span><ShieldCheck size={15} /> Private by design</span><span><ArrowUpRight size={15} /> Results in seconds</span></div>
      </section>

      <section className="account-card" aria-labelledby="account-heading">
        {account ? (
          <div className="account-summary">
            <div>
              <h2 id="account-heading">Your account</h2>
              <p>Signed in as <strong>{account.email}</strong>. Save calculations to view them later.</p>
            </div>
            <button className="secondary-button" type="button" onClick={logout}><LogOut size={15} /> Sign out</button>
          </div>
        ) : (
          <>
            <div className="panel-heading">
              <div><h2 id="account-heading">{authHeading}</h2><p>Sign in to save and revisit your calculations.</p></div>
            </div>
            {authMode === 'verify' ? (
              <form className="auth-form" onSubmit={handleAuth}>
                <p>Confirm your email address to activate your account.</p>
                <button className="primary-button" type="submit" disabled={authBusy || !new URLSearchParams(window.location.search).has('token')}>
                  {authBusy ? 'Verifying…' : 'Verify email'}
                </button>
              </form>
            ) : (
              <form className="auth-form" onSubmit={handleAuth}>
                {(authMode === 'login' || authMode === 'register' || authMode === 'forgot') && (
                  <div className="auth-field">
                    <label htmlFor="account-email">Email address</label>
                    <input id="account-email" type="email" autoComplete="email" maxLength="320" required value={email} onChange={update(setEmail)} />
                  </div>
                )}
                {(authMode === 'login' || authMode === 'register' || authMode === 'reset') && (
                  <div className="auth-field">
                    <label htmlFor="account-password">{authMode === 'reset' ? 'New password' : 'Password'}</label>
                    <div className="password-input">
                      <input id="account-password" type={passwordVisible ? 'text' : 'password'} autoComplete={authMode === 'login' ? 'current-password' : 'new-password'} minLength={authMode === 'login' ? undefined : '12'} maxLength="72" required value={password} onChange={update(setPassword)} aria-describedby={authMode === 'login' ? undefined : 'password-strength-help'} />
                      <button className="password-toggle" type="button" onClick={() => setPasswordVisible(visible => !visible)} aria-label={passwordVisible ? 'Hide password' : 'Show password'} aria-pressed={passwordVisible} aria-controls="account-password">
                        {passwordVisible ? <EyeOff size={17} /> : <Eye size={17} />}
                      </button>
                    </div>
                    {(authMode === 'register' || authMode === 'reset') && (
                      <div className="password-strength" id="password-strength-help" aria-live="polite">
                        <div className="strength-meter" aria-hidden="true">
                          {[1, 2, 3, 4].map(level => <span className={passwordStrength.score >= level ? `strength-${passwordStrength.score}` : ''} key={level} />)}
                        </div>
                        <small>{password ? `${passwordStrength.label} · ` : ''}Use at least 12 characters and avoid reusing a password.</small>
                      </div>
                    )}
                  </div>
                )}
                {authMode === 'login' && (
                  <label className="remember-email">
                    <input type="checkbox" checked={rememberEmail} onChange={updateRememberEmail} />
                    <span>Remember my email on this device</span>
                  </label>
                )}
                <button className="primary-button" type="submit" disabled={authBusy}>
                  {authBusy ? 'Please wait…' : authMode === 'register' ? 'Create account' : authMode === 'forgot' ? 'Send reset link' : authMode === 'reset' ? 'Update password' : 'Sign in'}
                </button>
                {authMode === 'login' && (
                  <div className="auth-links">
                    <button className="text-button" type="button" onClick={() => switchAuthMode('forgot')}>Forgot password?</button>
                    <button className="text-button" type="button" onClick={resendVerification}>Resend verification email</button>
                  </div>
                )}
              </form>
            )}
            {authMode === 'login' && <p className="auth-switch">New here? <button className="text-button" type="button" onClick={() => switchAuthMode('register')}>Create an account</button></p>}
            {(authMode === 'register' || authMode === 'forgot' || authMode === 'reset' || authMode === 'verify') && <p className="auth-switch"><button className="text-button" type="button" onClick={() => switchAuthMode('login')}>Back to sign in</button></p>}
          </>
        )}
        {authMessage && <p className="status-message" role="status">{authMessage}</p>}
        {rememberEmailError && <p className="storage-message" role="status">{rememberEmailError}</p>}
        {authError && <p className="error" role="alert">{authError}</p>}
      </section>

      <section className="calculator-card" aria-label="Loan EMI calculator">
        <div className="form-panel">
          <div className="panel-heading">
            <div><h2>Loan details</h2><p>Enter the details to calculate your EMI.</p></div>
            <button className="reset-button" type="button" onClick={reset}><RotateCcw size={15} /> Reset</button>
          </div>

          <div className="field">
            <label htmlFor="amount">Loan amount</label>
            <div className="input-wrap"><IndianRupee size={18} /><input id="amount" type="number" min="1" max="1000000000" step="1000" value={amount} onChange={update(setAmount)} aria-invalid={Boolean(errors.amount)} aria-describedby={errors.amount ? 'amount-error' : undefined} /></div>
            {errors.amount && <small className="error" id="amount-error">{errors.amount}</small>}
          </div>

          <div className="field">
            <label htmlFor="rate">Annual interest rate</label>
            <div className="input-wrap"><Percent size={18} /><input id="rate" type="number" min="0" max="100" step="0.1" value={rate} onChange={update(setRate)} aria-invalid={Boolean(errors.rate)} aria-describedby={errors.rate ? 'rate-error' : undefined} /></div>
            {errors.rate && <small className="error" id="rate-error">{errors.rate}</small>}
          </div>

          <div className="field">
            <label htmlFor="tenure">Loan tenure</label>
            <div className="tenure-row">
              <div className="input-wrap tenure-input"><CalendarDays size={18} /><input id="tenure" type="number" min="1" max={tenureUnit === 'years' ? '30' : '360'} step="1" value={tenure} onChange={update(setTenure)} aria-invalid={Boolean(errors.tenure)} aria-describedby={errors.tenure ? 'tenure-error' : undefined} /></div>
              <select aria-label="Tenure unit" value={tenureUnit} onChange={event => setTenureUnit(event.target.value)}><option value="years">Years</option><option value="months">Months</option></select>
            </div>
            {errors.tenure && <small className="error" id="tenure-error">{errors.tenure}</small>}
          </div>
          <div className="note">Interest rate is entered as an annual percentage. Calculations assume a fixed rate throughout the loan.</div>
        </div>

        <div className="result-panel" aria-live="polite">
          <div className="result-kicker">YOUR MONTHLY PAYMENT</div>
          <div className="emi-value">{result ? currency.format(result.emi) : '—'}</div>
          <div className="result-caption">Estimated EMI per month</div>
          <div className="result-divider" />
          <div className="result-line"><span>Total interest</span><strong>{result ? currency.format(result.totalInterest) : '—'}</strong></div>
          <div className="result-line"><span>Total repayment</span><strong>{result ? currency.format(result.totalPayment) : '—'}</strong></div>
          <div className="result-line"><span>Number of instalments</span><strong>{result ? result.tenureMonths.toLocaleString('en-IN') : '—'}</strong></div>
          {!result && <p className="result-help">Correct the highlighted fields to see your estimate.</p>}
          {account && result
            ? <button className="save-button" type="button" onClick={saveCalculation} disabled={saving}><Save size={15} /> {saving ? 'Saving…' : 'Save calculation'}</button>
            : !account && <p className="save-hint">Sign in to save this calculation to your history.</p>}
          {saveMessage && <p className="status-message" role="status">{saveMessage}</p>}
          <div className="disclaimer">This is an estimate for planning purposes. Actual loan terms may vary by lender, fees and repayment conditions.</div>
        </div>
      </section>

      {account && (
        <section className="history-card" aria-labelledby="history-heading">
          <div className="history-heading">
            <div><h2 id="history-heading">Saved calculations</h2><p>{history.totalItems} {history.totalItems === 1 ? 'calculation' : 'calculations'}</p></div>
          </div>
          {historyLoading && <p className="muted">Loading your saved calculations…</p>}
          {historyError && <p className="error" role="alert">{historyError}</p>}
          {!historyLoading && history.items.length === 0 && !historyError && <p className="muted">Your saved calculations will appear here.</p>}
          {history.items.map(item => (
            <article className="history-item" key={item.id}>
              <div className="history-main">
                <strong>{currency.format(Number(item.emi))} <span>/ month</span></strong>
                <small>{currency.format(Number(item.principal))} · {Number(item.annualRate)}% · {item.tenureMonths} months · {dateTime.format(new Date(item.createdAt))}</small>
              </div>
              <div className="history-cost">Interest <strong>{currency.format(Number(item.totalInterest))}</strong></div>
              <button className="icon-button" type="button" aria-label="Delete saved calculation" onClick={() => deleteCalculation(item.id)}><Trash2 size={16} /></button>
            </article>
          ))}
          {history.totalPages > 1 && (
            <div className="pagination">
              <button className="secondary-button" type="button" disabled={historyPage === 0 || historyLoading} onClick={() => setHistoryPage(page => page - 1)}>Previous</button>
              <span>Page {historyPage + 1} of {history.totalPages}</span>
              <button className="secondary-button" type="button" disabled={historyPage + 1 >= history.totalPages || historyLoading} onClick={() => setHistoryPage(page => page + 1)}>Next</button>
            </div>
          )}
        </section>
      )}
      <footer>Simple calculations. Clearer financial decisions.</footer>
    </main>
  );
}
