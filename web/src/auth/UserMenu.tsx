import { useEffect, useId, useRef, useState } from 'react';
import { useSession } from '@sanath-upadhya/auth';
import { session, usernameOf } from './session';
import { api } from '../api';
import { artUrl, useArtStyle } from '../game/artStyleStore';
import { ART_STYLES, readyArtStyles, type ArtStyleId } from '../game/artStyles';
import { styleChangeNote } from '../game/styleNote';

/** How long the note after switching styles stays up, in milliseconds. */
const NOTE_MS = 3500;

/**
 * A round user button that opens a small menu: who is signed in, the art style the game is drawn
 * in (once there is more than one to pick), and Sign out. Every style has a tile, three across;
 * a style whose art isn't finished yet shows "Coming soon" and can't be picked. It closes when the button is pressed
 * again, on a click anywhere else, or with Escape. Up and down arrows move between its items.
 *
 * raidActive: a raid is under way, which keeps the style it started in until it ends.
 */
export function UserMenu({ raidActive = false }: { raidActive?: boolean }) {
  const token = useSession((s) => s.token);
  const username = usernameOf(token);
  const style = useArtStyle((s) => s.style);
  const pickable = readyArtStyles();
  const [open, setOpen] = useState(false);
  const [note, setNote] = useState<string | null>(null);
  const rootRef = useRef<HTMLDivElement>(null);
  const buttonRef = useRef<HTMLButtonElement>(null);
  const signOutRef = useRef<HTMLButtonElement>(null);
  const dropdownRef = useRef<HTMLDivElement>(null);
  const menuId = useId();

  useEffect(() => {
    if (!note) return;
    const timer = window.setTimeout(() => setNote(null), NOTE_MS);
    return () => window.clearTimeout(timer);
  }, [note]);

  const choose = (next: ArtStyleId) => {
    if (next === style) return;
    useArtStyle.getState().setStyle(next);
    setNote(styleChangeNote(pickable.find((s) => s.id === next)?.name ?? next, raidActive));
    // Saved to the account so it follows the player; if that fails, this browser still keeps it.
    api.saveSettings({ artStyle: next }).catch(() => {
      setNote('Saved on this computer only, since the server could not be reached.');
    });
  };

  useEffect(() => {
    if (!open) return;
    const checked = dropdownRef.current?.querySelector<HTMLElement>('[role="menuitemradio"][aria-checked="true"]');
    (checked ?? signOutRef.current)?.focus();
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
      } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
        const items = Array.from(dropdownRef.current?.querySelectorAll<HTMLElement>('[role^="menuitem"]') ?? []);
        if (items.length === 0) return;
        event.preventDefault();
        const at = items.indexOf(document.activeElement as HTMLElement);
        const step = event.key === 'ArrowDown' ? 1 : -1;
        items[(at + step + items.length) % items.length].focus();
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
        <div className="user-dropdown" id={menuId} role="menu" aria-label="Account" ref={dropdownRef}>
          <div className="user-dropdown-who" role="none">
            <span className="user-dropdown-label">Signed in as</span>
            <span className="user-dropdown-name">{username ?? 'Unknown player'}</span>
          </div>
          <hr role="separator" />
          {pickable.length > 1 && (
            <>
              <div className="art-style-section" role="group" aria-labelledby={`${menuId}-style`}>
                <span className="user-dropdown-label" id={`${menuId}-style`}>Art style</span>
                <div className="art-style-tiles">
                  {ART_STYLES.map((s) =>
                    s.ready ? (
                      <button
                        key={s.id}
                        type="button"
                        role="menuitemradio"
                        aria-checked={s.id === style}
                        className={`art-style-tile${s.id === style ? ' chosen' : ''}`}
                        onClick={() => choose(s.id)}
                      >
                        <img src={artUrl('sabha-0.svg', s.id)} alt="" width={72} height={74} />
                        <span>{s.name}</span>
                      </button>
                    ) : (
                      // Still focusable, so the arrow keys pass over it, but it does nothing.
                      <button
                        key={s.id}
                        type="button"
                        role="menuitemradio"
                        aria-checked={false}
                        aria-disabled="true"
                        aria-label={`${s.name}, coming soon`}
                        className="art-style-tile coming-soon"
                      >
                        <span className="art-style-soon" aria-hidden="true">Coming soon</span>
                        <span>{s.name}</span>
                      </button>
                    ),
                  )}
                </div>
                <p className="art-style-hint">
                  {raidActive
                    ? 'Your raid keeps its look. A new style shows when it ends.'
                    : 'Changes only the drawings. Saved to your account.'}
                </p>
              </div>
              <hr role="separator" />
            </>
          )}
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
      {note && (
        <div className="art-style-note" role="status">
          {note}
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
