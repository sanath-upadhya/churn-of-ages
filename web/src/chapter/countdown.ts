// The finale's countdown bar. No React, so it can be tested with plain Node.

/** "41:12" for minutes and seconds left. */
function clock(seconds: number): string {
  const m = Math.floor(seconds / 60);
  const sec = Math.floor(seconds % 60);
  return `${m}:${sec.toString().padStart(2, '0')}`;
}

export interface CountdownState {
  status: string;
  /** Seconds until the countdown ends. */
  secondsLeft: number;
  /** Seconds until the asuras next raid for the amrita while you hold it; null when none is due. */
  raidSeconds: number | null;
}

/** "About 6 min" for the next raid, never less than a minute while it is still to come. */
function aboutMinutes(seconds: number): string {
  return `about ${Math.max(1, Math.round(seconds / 60))} min`;
}

/** Who holds the amrita, as the bar says it. */
export function holderLine(s: CountdownState): string {
  switch (s.status) {
    case 'HELD_BY_YOU':
      return 'You hold the amrita';
    case 'HELD_BY_RIVAL':
      return 'The asuras hold the amrita';
    default:
      return 'The amrita waits on the shore altar';
  }
}

/** What to do or expect next, after the holder. */
export function nextLine(s: CountdownState): string {
  if (s.status === 'HELD_BY_YOU') {
    return s.raidSeconds !== null && s.raidSeconds > 0
      ? `Next asura raid in ${aboutMinutes(s.raidSeconds)}. They raid every 8 minutes.`
      : 'Hold it to the end and the churning is yours.';
  }
  if (s.status === 'HELD_BY_RIVAL') return 'Win a raid on their camp to take it back.';
  return 'Win the altar raid to take it.';
}

/** The countdown itself: "41:12", or that it has ended. */
export function timeLine(s: CountdownState): string {
  return s.secondsLeft > 0 ? `Amrita countdown ${clock(s.secondsLeft)}` : 'The countdown has ended';
}

/** How full the ring round the pot is: 1 at the start of the hour, 0 at the end. */
export function ringShare(secondsLeft: number, totalSeconds = 3_600): number {
  return Math.max(0, Math.min(1, secondsLeft / totalSeconds));
}
