const WORDS = ['one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight'];

/** A chapter's number as a word: 2 is "two". */
export function chapterWord(n: number): string {
  return WORDS[n - 1] ?? String(n);
}

/** Who led the raid and what he did, from chapter three on, when the asura champion came. */
export function championLine(d: { champion?: string | null; astra?: string | null; championFell?: boolean }): string {
  if (!d.champion) return '';
  const did = d.astra ? ` and fired the ${d.astra} at your defenders` : '';
  return ` ${d.champion} led it${did}${d.championFell ? ', and fell' : ''}.`;
}
