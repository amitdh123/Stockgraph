import { useCallback, useMemo, useState } from "react";
import {
  CartesianGrid,
  Line,
  LineChart,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { fetchIntraday, type IntradayBar, type IntradayResponse } from "./api";
import "./App.css";

function lastUsableWeekdayIso(): string {
  const d = new Date();
  d.setDate(d.getDate() - 1);
  while (d.getDay() === 0 || d.getDay() === 6) {
    d.setDate(d.getDate() - 1);
  }
  return d.toISOString().slice(0, 10);
}

function TooltipBody({ active, payload }: { active?: boolean; payload?: { payload: IntradayBar }[] }) {
  if (!active || !payload?.length) return null;
  const b = payload[0].payload;
  return (
    <div className="chart-tooltip">
      <div className="chart-tooltip__time mono">{b.timeLabelEt} ET</div>
      <div>O {b.open.toFixed(2)}</div>
      <div>H {b.high.toFixed(2)}</div>
      <div>L {b.low.toFixed(2)}</div>
      <div>C {b.close.toFixed(2)}</div>
      <div className="muted">Vol {b.volume.toLocaleString()}</div>
    </div>
  );
}

export default function App() {
  const [symbol, setSymbol] = useState("AAPL");
  const [date, setDate] = useState(lastUsableWeekdayIso);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [data, setData] = useState<IntradayResponse | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await fetchIntraday(symbol, date);
      setData(res);
    } catch (e) {
      setData(null);
      setError(e instanceof Error ? e.message : "Request failed");
    } finally {
      setLoading(false);
    }
  }, [symbol, date]);

  const chartData = useMemo(() => data?.bars ?? [], [data]);

  const yDomain = useMemo(() => {
    if (!chartData.length) return [0, 1];
    let lo = Infinity;
    let hi = -Infinity;
    for (const b of chartData) {
      lo = Math.min(lo, b.low);
      hi = Math.max(hi, b.high);
    }
    const pad = (hi - lo) * 0.06 || hi * 0.002;
    return [lo - pad, hi + pad];
  }, [chartData]);

  const firstClose = chartData[0]?.close;
  const lastClose = chartData[chartData.length - 1]?.close;
  const change =
    firstClose != null && lastClose != null && chartData.length > 1
      ? lastClose - firstClose
      : null;

  return (
    <div className="app">
      <header className="header">
        <div>
          <h1>US equities — 5-minute intraday</h1>
          <p className="subtitle">
            Regular session (09:30–16:00 ET), one chart per date. Data via Yahoo Finance (no key);
            optional Finnhub on the server extends history.
          </p>
        </div>
      </header>

      <section className="panel">
        <div className="controls">
          <label className="field">
            <span>Symbol</span>
            <input
              className="input mono"
              value={symbol}
              onChange={(e) => setSymbol(e.target.value.toUpperCase())}
              placeholder="AAPL"
              maxLength={32}
              spellCheck={false}
            />
          </label>
          <label className="field">
            <span>Date</span>
            <input
              className="input mono"
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </label>
          <button type="button" className="btn" onClick={() => void load()} disabled={loading}>
            {loading ? "Loading…" : "Load chart"}
          </button>
        </div>

        {error ? <div className="banner banner--error">{error}</div> : null}
        {data?.message ? <div className="banner banner--info">{data.message}</div> : null}

        {data && chartData.length > 0 ? (
          <div className="meta">
            <span className="mono">{data.symbol}</span>
            <span className="muted">{data.date}</span>
            <span className="pill">5m</span>
            <span className="pill pill--src">{data.source}</span>
            {change != null ? (
              <span className={change >= 0 ? "delta pos" : "delta neg"}>
                Session Δ {change >= 0 ? "+" : ""}
                {change.toFixed(2)}
              </span>
            ) : null}
          </div>
        ) : null}

        <div className="chart-wrap">
          {chartData.length > 0 ? (
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={chartData} margin={{ top: 8, right: 16, left: 0, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--chart-grid)" vertical={false} />
                <XAxis
                  dataKey="timeLabelEt"
                  tick={{ fill: "var(--muted)", fontSize: 11 }}
                  tickLine={false}
                  axisLine={{ stroke: "var(--border)" }}
                  interval="preserveStartEnd"
                />
                <YAxis
                  domain={yDomain as [number, number]}
                  tick={{ fill: "var(--muted)", fontSize: 11 }}
                  tickLine={false}
                  axisLine={{ stroke: "var(--border)" }}
                  tickFormatter={(v) => Number(v).toFixed(2)}
                  width={56}
                />
                {firstClose != null ? (
                  <ReferenceLine
                    y={firstClose}
                    stroke="var(--muted)"
                    strokeDasharray="4 4"
                    strokeOpacity={0.5}
                  />
                ) : null}
                <Tooltip content={<TooltipBody />} />
                <Line
                  type="monotone"
                  dataKey="close"
                  stroke="var(--accent)"
                  strokeWidth={2}
                  dot={false}
                  activeDot={{ r: 4, fill: "var(--accent)" }}
                />
              </LineChart>
            </ResponsiveContainer>
          ) : (
            <div className="chart-placeholder">
              {loading
                ? "Fetching bars…"
                : "Enter a US ticker and a trading date, then load the chart."}
            </div>
          )}
        </div>
      </section>

      <footer className="footer muted">
        For deployment, use the included Dockerfile on{" "}
        <a href="https://render.com" target="_blank" rel="noreferrer">
          Render
        </a>{" "}
        or similar. Set <code className="mono">FINNHUB_API_KEY</code> for older 5m history.
      </footer>
    </div>
  );
}
