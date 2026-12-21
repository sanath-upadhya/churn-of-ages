import type { CampView } from '../types';
import type { AstrasView } from './types';

interface Props {
  astras: AstrasView;
  camp: CampView;
}

/** The ritual ground's Astras section, from chapter five: what tapas buys your champion in a raid. */
export function AstrasPanel({ astras, camp }: Props) {
  const tapas = Math.floor(camp.resources.TAPAS?.amount ?? 0);
  const extra = Math.min(astras.maxBlasts - 1, Math.floor(tapas / Math.max(1, astras.tapasPerExtra)));
  return (
    <section className="panel astras-panel" aria-labelledby="astras-title">
      <h3 id="astras-title">Astras</h3>
      <p>
        Your champion&rsquo;s first astra in a raid is free. Tapas pays for up to {astras.maxBlasts - 1} more in
        the same raid, <span className="cost-tapas">{astras.tapasPerExtra} tapas</span> each, paid when the raid
        ends and only for blasts fired. Each extra blast needs {astras.rechargeSeconds} seconds to recharge.
      </p>
      {astras.gem && (
        <p className="astras-gem">Vira wears the Kaustubha gem: recharge and tapas are halved.</p>
      )}
      <p className={extra > 0 ? 'astras-ok' : 'hint'}>
        {extra === astras.maxBlasts - 1
          ? `Your ${tapas} tapas covers both extra blasts.`
          : extra === 1
            ? `Your ${tapas} tapas covers one extra blast.`
            : `You need ${astras.tapasPerExtra} tapas for an extra blast.`}
      </p>
    </section>
  );
}
