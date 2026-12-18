import { useEffect, useId, useRef, useState } from 'react';
import { useSession } from '@sanath-upadhya/auth';
import { session, usernameOf } from './session';

/**
 * A round user button that opens a small menu: who is signed in, and Sign out. It closes when
 * the button is pressed again, on a click anywhere else, or with Escape.
 */
export function UserMenu() {
  const token = useSession((s) => s.token);
  const username = usernameOf(token);
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const buttonRef = useRef<HTMLButtonElement>(null);
  const signOutRef = useRef<HTMLButtonElement>(null);
  const menuId = useId();

  useEffect(() => {
    if (!open) return;
    signOutRef.current?.focus();
    const onPointerDown = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false);
        buttonRef.current?.focus();
      } else if (event.key === 'Tab') {
        // Tabbing away closes the menu rather than leaving it open behind.
        setOpen(false);
      }
    };
    document.addEventListener('pointerdown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('pointerdown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [open]);

  return (
    <div className="user-menu" ref={rootRef}>
      <button
        type="button"
        ref={buttonRef}
        className={`user-button${open ? ' open' : ''}`}
        aria-label={username ? `Account menu for ${username}` : 'Account menu'}
        aria-haspopup="menu"
        aria-expanded={open}
        aria-controls={open ? menuId : undefined}
        onClick={() => setOpen((o) => !o)}
      >
        <UserIcon />
      </button>
      {open && (
        <div className="user-dropdown" id={menuId} role="menu" aria-label="Account">
          <div className="user-dropdown-who" role="none">
            <span className="user-dropdown-label">Signed in as</span>
            <span className="user-dropdown-name">{username ?? 'Unknown player'}</span>
          </div>
          <hr role="separator" />
          <button
            type="button"
            ref={signOutRef}
            role="menuitem"
            className="user-dropdown-signout"
            onClick={() => {
              setOpen(false);
              session.getState().signOut();
            }}
          >
            <SignOutIcon />
            Sign out
          </button>
        </div>
      )}
    </div>
  );
}

function UserIcon() {
  return (
    <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true" focusable="false">
      <circle cx="12" cy="8" r="4.2" fill="currentColor" />
      <path d="M3.8 21c0-4.6 3.7-7.6 8.2-7.6s8.2 3 8.2 7.6z" fill="currentColor" />
    </svg>
  );
}

function SignOutIcon() {
  return (
    <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" focusable="false"
      fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
      <path d="M10 4H5.5A1.5 1.5 0 0 0 4 5.5v13A1.5 1.5 0 0 0 5.5 20H10" />
      <path d="M15 8l4 4-4 4" />
      <path d="M19 12H9" />
    </svg>
  );
}
