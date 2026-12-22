// The forge's words, shared by the forge panel and the raid tray. No React, so it can be tested
// with plain Node.
import type { ForgeView } from '../types';

/** "Weapons 2, armour 1" for forged troops, or null when the forge has done nothing yet. */
export function forgeNote(forge: ForgeView | undefined | null): string | null {
  if (!forge || (forge.weapons === 0 && forge.armor === 0)) return null;
  const parts: string[] = [];
  if (forge.weapons > 0) parts.push(`weapons ${forge.weapons}`);
  if (forge.armor > 0) parts.push(`armour ${forge.armor}`);
  const text = parts.join(', ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** How much stronger a level makes troops: "+20% damage" for weapons 2 at 10% a level. */
export function forgeBonus(line: 'WEAPONS' | 'ARMOR', level: number, percentPerLevel: number): string {
  return `+${level * percentPerLevel}% ${line === 'WEAPONS' ? 'damage' : 'hitpoints'}`;
}
