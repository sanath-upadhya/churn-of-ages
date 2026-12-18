import type { ReactNode } from 'react';

/** Frames every sign-in screen: the game's title above the form, in a painted panel. */
export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <main className="auth-page">
      <div className="auth-title">
        <h1>Churn of Ages</h1>
        <p>The devas and the asuras churn the cosmic ocean. Sign in to command your camp.</p>
      </div>
      <div className="auth-card">{children}</div>
    </main>
  );
}
