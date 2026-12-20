const WORDS = ['one', 'two', 'three', 'four', 'five', 'six', 'seven', 'eight'];

/** A chapter's number as a word: 2 is "two". */
export function chapterWord(n: number): string {
  return WORDS[n - 1] ?? String(n);
}
