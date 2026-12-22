/** The short note that shows after the player picks an art style. */
export function styleChangeNote(styleName: string, raidActive: boolean): string {
  return raidActive ? `Your camp will show in ${styleName} after this raid` : `Now showing your camp in ${styleName}`;
}
