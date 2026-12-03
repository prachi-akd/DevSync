import { useCallback, useEffect, useRef, useState } from 'react';

/**
 * Loads data from an async function. With `pollMs`, reloads periodically while `shouldPoll(data)`
 * returns true (used for scan and experiment progress).
 */
export function useResource(loader, deps = [], { pollMs, shouldPoll } = {}) {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const loaderRef = useRef(loader);
  loaderRef.current = loader;

  const reload = useCallback(async () => {
    try {
      const result = await loaderRef.current();
      setData(result);
      setError(null);
      return result;
    } catch (e) {
      setError(e);
      return null;
    } finally {
      setLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  useEffect(() => {
    let cancelled = false;
    let timer;
    setLoading(true);
    const tick = async () => {
      const result = await reload();
      if (!cancelled && pollMs && result && (!shouldPoll || shouldPoll(result))) {
        timer = setTimeout(tick, pollMs);
      }
    };
    tick();
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [reload, pollMs]);

  return { data, error, loading, reload, setData };
}
