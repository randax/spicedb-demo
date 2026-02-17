"use client";

import { useCallback, useMemo } from "react";
import { clientApi, ApiError } from "@/lib/api-client";
import { useDebug } from "@/lib/debug-context";
import type { DebugInfo } from "@/types/api";

function captureDebug(addCheck: (info: DebugInfo) => void, debugInfo?: DebugInfo) {
  if (debugInfo) {
    addCheck(debugInfo);
  }
}

export function useApiClient() {
  const { addCheck } = useDebug();

  const get = useCallback(
    async <T>(path: string, options?: { signal?: AbortSignal }) => {
      try {
        const response = await clientApi.get<T>(path, options);
        captureDebug(addCheck, response.debugInfo);
        return response;
      } catch (error) {
        if (error instanceof ApiError && error.debugInfo) {
          captureDebug(addCheck, error.debugInfo);
        }
        throw error;
      }
    },
    [addCheck]
  );

  const post = useCallback(
    async <T>(path: string, body: unknown, options?: { signal?: AbortSignal }) => {
      try {
        const response = await clientApi.post<T>(path, body, options);
        captureDebug(addCheck, response.debugInfo);
        return response;
      } catch (error) {
        if (error instanceof ApiError && error.debugInfo) {
          captureDebug(addCheck, error.debugInfo);
        }
        throw error;
      }
    },
    [addCheck]
  );

  const patch = useCallback(
    async <T>(path: string, body: unknown, options?: { signal?: AbortSignal }) => {
      try {
        const response = await clientApi.patch<T>(path, body, options);
        captureDebug(addCheck, response.debugInfo);
        return response;
      } catch (error) {
        if (error instanceof ApiError && error.debugInfo) {
          captureDebug(addCheck, error.debugInfo);
        }
        throw error;
      }
    },
    [addCheck]
  );

  const del = useCallback(
    async <T>(path: string, options?: { signal?: AbortSignal }) => {
      try {
        const response = await clientApi.delete<T>(path, options);
        captureDebug(addCheck, response.debugInfo);
        return response;
      } catch (error) {
        if (error instanceof ApiError && error.debugInfo) {
          captureDebug(addCheck, error.debugInfo);
        }
        throw error;
      }
    },
    [addCheck]
  );

  return useMemo(
    () => ({ get, post, patch, delete: del }),
    [get, post, patch, del]
  );
}
