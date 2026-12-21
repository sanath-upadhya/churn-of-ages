const WORDS = ['one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight'];

/** A chapter's number as a word: 2 is "two". */
export function chapterWord(n: number): string {
  return WORDS[n - 1] ?? String(n);
}

/** Who led the raid and what he did, from chapter three on, when the asura champion came. */
export function championLine(d: {
  champion?: string | null;
  astra?: string | null;
  championFell?: boolean;
  astrasFired?: number;
}): string {
  if (!d.champion) return '';
  const twice = (d.astrasFired ?? 0) >= 2 ? ' twice' : '';
  const did = d.astra ? ` and fired the ${d.astra}${twice} at your defenders` : '';
  return ` ${d.champion} led it${did}${d.championFell ? ', and fell' : ''}.`;
}

/** Troops of a type, as in "2 Guardians"; empty when the list has none. */
export function troopsLine(list: { name: string; count: number }[] | null | undefined): string {
  return (list ?? [])
    .filter((l) => l.count > 0)
    .map((l) => `${l.count} ${l.count === 1 ? l.name : `${l.name}s`}`)
    .join(', ');
}

/** Who came back under the Parijata tree after a raid (chapter five); empty when nobody did. */
export function cameBackLine(list: { name: string; count: number }[] | null | undefined): string {
  const who = troopsLine(list);
  if (!who) return '';
  const one = (list ?? []).reduce((n, l) => n + Math.max(0, l.count), 0) === 1;
  return ` ${who} ${one ? 'was' : 'were'} brought back by the Parijata tree.`;
}
