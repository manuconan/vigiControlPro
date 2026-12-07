import { useState, type ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { ShieldCheck } from 'lucide-react';
import { theftsApi } from '../../api/endpoints';
import type { TheftAnalysis } from '../../api/types';
import { BarList, ColumnChart } from '../../components/Charts';
import { MiniStat } from '../../components/ui/Kit';
import { Card, LoadingRows } from '../../components/ui/Table';
import { AGE_LABEL, GROUP_LABEL, METHOD_LABEL, SECTION_LABEL, SEX_LABEL, WEEKDAY_SHORT, ZONE_LABEL } from '../../lib/labels';
import { formatMoney } from '../../lib/format';

const PERIODS = { 30: '30 días', 90: '3 meses', 365: '1 año' } as const;

function Panel({ title, subtitle, children }: { title: string; subtitle?: string; children: ReactNode }) {
  return (
    <Card className="p-5">
      <h3 className="text-sm font-semibold text-slate-900">{title}</h3>
      {subtitle && <p className="mt-0.5 text-xs text-slate-500">{subtitle}</p>}
      <div className="mt-4">{children}</div>
    </Card>
  );
}

/** Convierte un recuento con clave posiblemente nula en filas de BarList */
function rows(counts: { key: string | null; count: number }[], labels: Record<string, string>) {
  return counts.map((c) => ({
    key: c.key ?? '__none',
    label: c.key ? (labels[c.key] ?? c.key) : 'No consta',
    value: c.count,
    muted: c.key === null,
  }));
}

/** Frase con el rasgo más repetido (sin contar "No consta") */
function top(counts: { key: string | null; count: number }[], labels: Record<string, string>) {
  const known = counts.filter((c) => c.key !== null && c.count > 0);
  if (known.length === 0) return null;
  const best = known.reduce((a, b) => (b.count > a.count ? b : a));
  return labels[best.key!] ?? best.key;
}

export function AnalysisTab() {
  const [days, setDays] = useState<keyof typeof PERIODS>(90);
  const { data, isLoading } = useQuery({ queryKey: ['thefts', 'analysis', days], queryFn: () => theftsApi.analysis(days) });

  return (
    <>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-slate-500">Datos de hurtos registrados y envoltorios encontrados en el periodo.</p>
        <div className="inline-flex rounded-lg border border-slate-200 bg-white p-0.5" role="group" aria-label="Periodo">
          {(Object.keys(PERIODS) as unknown as (keyof typeof PERIODS)[]).map((d) => (
            <button
              key={d}
              type="button"
              onClick={() => setDays(Number(d) as keyof typeof PERIODS)}
              aria-pressed={Number(days) === Number(d)}
              className={`rounded-md px-3 py-1.5 text-sm ${Number(days) === Number(d) ? 'bg-brand-600 font-medium text-white' : 'text-slate-600 hover:bg-slate-50'}`}
            >
              {PERIODS[d]}
            </button>
          ))}
        </div>
      </div>

      {isLoading || !data ? (
        <Card>
          <LoadingRows />
        </Card>
      ) : (
        <AnalysisContent data={data} />
      )}
    </>
  );
}

function AnalysisContent({ data }: { data: TheftAnalysis }) {
  const sections = data.bySection
    .filter((s) => s.thefts + s.finds > 0)
    .sort((a, b) => b.thefts + b.finds - (a.thefts + a.finds));
  const profilePct = data.thefts ? Math.round((data.withProfile / data.thefts) * 100) : 0;

  const summary = [
    top(data.bySex, SEX_LABEL),
    top(data.byAge, AGE_LABEL) && `${top(data.byAge, AGE_LABEL)} años`,
    top(data.byGroup, GROUP_LABEL)?.toLowerCase(),
  ].filter(Boolean);
  const topMethod = top(data.byMethod, METHOD_LABEL);
  const topHour = data.byHour.reduce((a, b) => (b.count > a.count ? b : a), data.byHour[0]);
  const topDay = data.byWeekday.reduce((a, b) => (b.count > a.count ? b : a), data.byWeekday[0]);

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <MiniStat label="Hurtos" value={data.thefts} hint={`últimos ${data.days} días`} />
        <MiniStat label="Envoltorios encontrados" value={data.finds} tone="amber" />
        <MiniStat label="Reincidentes" value={data.repeatOffenders} tone="red" hint={data.thefts ? `${Math.round((data.repeatOffenders / data.thefts) * 100)} % de los hurtos` : undefined} />
        <MiniStat label="Con perfil anotado" value={`${profilePct} %`} tone="blue" hint={`${data.withProfile} de ${data.thefts}`} />
      </div>

      {data.thefts > 0 && (summary.length > 0 || topMethod || topHour?.count) && (
        <Card className="border-brand-200 bg-brand-50/50 p-5">
          <h3 className="text-sm font-semibold text-slate-900">Resumen del periodo</h3>
          <ul className="mt-2 space-y-1 text-sm text-slate-700">
            {summary.length > 0 && (
              <li>
                Perfil más repetido: <strong>{summary.join(', ')}</strong>.
              </li>
            )}
            {topMethod && (
              <li>
                Forma más habitual: <strong>{topMethod.toLowerCase()}</strong>.
              </li>
            )}
            {topHour && topHour.count > 0 && (
              <li>
                Franja con más hurtos: <strong>{topHour.key}:00 – {Number(topHour.key) + 1}:00</strong>
                {topDay && topDay.count > 0 && (
                  <>
                    {' '}y el día con más casos, el <strong>{WEEKDAY_SHORT[Number(topDay.key) - 1].toLowerCase()}</strong>
                  </>
                )}
                .
              </li>
            )}
            {sections[0] && (
              <li>
                Sección más afectada: <strong>{SECTION_LABEL[sections[0].section]}</strong>.
              </li>
            )}
          </ul>
        </Card>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <Panel title="Secciones con más robos" subtitle="Hurtos registrados + envoltorios encontrados de cada sección">
          <BarList
            items={sections.map((s) => ({
              key: s.section,
              label: SECTION_LABEL[s.section],
              value: s.thefts + s.finds,
              detail: [
                `${s.thefts} hurto${s.thefts === 1 ? '' : 's'}${s.theftValue ? ` (${formatMoney(s.theftValue)})` : ''}`,
                `${s.finds} hallazgo${s.finds === 1 ? '' : 's'} · ${s.findItems} uds.${s.findValue ? ` (${formatMoney(s.findValue)})` : ''}`,
              ].join(' · '),
            }))}
            empty="Aún no hay hurtos ni envoltorios con sección en este periodo."
          />
        </Panel>

        <div className="space-y-6">
          <Panel title="Dónde dejan los blísteres" subtitle="Sitios exactos que más se repiten">
            <BarList
              items={data.topFindLocations.map((l) => ({
                key: `${l.zone}|${l.location}`,
                label: l.location,
                value: l.finds,
                detail: `${ZONE_LABEL[l.zone]} · ${l.items} envoltorio${l.items === 1 ? '' : 's'}`,
              }))}
              empty="Todavía no se han registrado envoltorios."
            />
          </Panel>
          <Panel title="Envoltorios por zona">
            <BarList items={data.findsByZone.map((z) => ({ key: z.key, label: ZONE_LABEL[z.key], value: z.count }))} empty="Sin envoltorios en este periodo." />
          </Panel>
        </div>
      </div>

      <div>
        <h2 className="mb-1 text-base font-semibold text-slate-900">Perfil de las intervenciones</h2>
        <p className="mb-4 text-sm text-slate-500">
          Rasgos observables anotados en cada hurto. "No consta" son los casos en que no se rellenó; cuantos menos haya, más fiable es el perfil.
        </p>
        <div className="grid gap-6 md:grid-cols-2 xl:grid-cols-4">
          <Panel title="Sexo">
            <BarList items={rows(data.bySex, SEX_LABEL)} />
          </Panel>
          <Panel title="Edad aproximada">
            <BarList items={rows(data.byAge, AGE_LABEL)} />
          </Panel>
          <Panel title="Actúan">
            <BarList items={rows(data.byGroup, GROUP_LABEL)} />
          </Panel>
          <Panel title="Cómo lo hacen">
            <BarList items={rows(data.byMethod, METHOD_LABEL)} />
          </Panel>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Panel title="Hurtos por hora del día">
          <ColumnChart data={data.byHour.map((h) => ({ label: `${h.key}h`, value: h.count }))} />
        </Panel>
        <Panel title="Hurtos por día de la semana">
          <ColumnChart data={data.byWeekday.map((d) => ({ label: WEEKDAY_SHORT[Number(d.key) - 1], value: d.count }))} />
        </Panel>
      </div>

      <p className="flex items-start gap-2 text-xs text-slate-500">
        <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0" />
        Por protección de datos (RGPD) y la Ley 15/2022 de igualdad de trato, la aplicación no recoge nacionalidad, origen ni otros datos sensibles: solo rasgos observables y la forma de actuar, que son lo útil para prevenir.
      </p>
    </div>
  );
}
