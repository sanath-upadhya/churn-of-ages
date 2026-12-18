import { useSession } from '@sanath-upadhya/auth';
import { session, usernameOf } from './session';

/** Who is signed in, and a way out. Shown beside every signed-in page. */
export function SignedInBar() {
  const token = useSession((s) => s.token);
  const username = usernameOf(token);
  return (
    <div className="signed-in-bar">
      {username && <span>Signed in as {username}</span>}
      <button type="button" className="link" onClick={() => session.getState().signOut()}>
        Sign out
      </button>
    </div>
  );
}
