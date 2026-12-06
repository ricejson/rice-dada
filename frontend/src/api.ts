import { reactive } from "vue";
import type { User } from "./types";
export const state = reactive({
  user: null as User | null,
  notice: "",
  error: false,
});
let noticeTimer: ReturnType<typeof setTimeout>;
export function notify(message: string, error = false) {
  state.notice = message;
  state.error = error;
  clearTimeout(noticeTimer);
  noticeTimer = setTimeout(() => (state.notice = ""), 5000);
}
export async function api<T>(path: string, method = "GET", body?: unknown): Promise<T> {
  const response = await fetch("/api" + path, {
    method,
    credentials: "include",
    headers: body === undefined ? {} : { "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  let result: { code: number; data: T; message: string };
  try {
    result = await response.json();
  } catch {
    throw new Error("无法连接服务，请确认后端已启动");
  }
  if (response.status === 401) state.user = null;
  if (!response.ok || result.code !== 0) throw new Error(result.message || "操作失败");
  return result.data;
}
export async function restoreSession() {
  try {
    state.user = await api<User>("/users/me");
  } catch {
    state.user = null;
  }
}
export function query(values: Record<string, unknown>) {
  const p = new URLSearchParams();
  Object.entries(values).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") p.set(k, String(v));
  });
  return "?" + p;
}
export function failure(e: unknown) {
  notify(e instanceof Error ? e.message : "操作失败", true);
}
export const reviewNames = ["待审核", "已通过", "已拒绝"];
export function date(value: string) {
  return value ? new Date(value).toLocaleString("zh-CN") : "—";
}
