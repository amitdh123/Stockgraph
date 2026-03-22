export type IntradayBar = {
  timeUtcEpochSeconds: number;
  timeLabelEt: string;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
};

export type IntradayResponse = {
  symbol: string;
  date: string;
  intervalMinutes: number;
  source: string;
  message: string | null;
  bars: IntradayBar[];
};

export async function fetchIntraday(symbol: string, date: string): Promise<IntradayResponse> {
  const q = new URLSearchParams({ symbol: symbol.trim(), date });
  const res = await fetch(`/api/intraday?${q.toString()}`);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error((err as { error?: string }).error ?? res.statusText);
  }
  return res.json() as Promise<IntradayResponse>;
}
