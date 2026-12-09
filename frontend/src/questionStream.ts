import { state } from "./api";
import type { Item, QuestionGenerateRequest } from "./types";

function parseQuestion(data: string, optionCount: number): Item {
  let item;
  try {
    item = JSON.parse(data);
  } catch {
    throw new Error("生成结果不是有效的题目 JSON，请重试。");
  }
  if (
    !item ||
    typeof item.title !== "string" ||
    !item.title.trim() ||
    item.title.length > 512 ||
    !Array.isArray(item.options) ||
    item.options.length !== optionCount
  ) {
    throw new Error("生成结果中的题目或选项格式不完整，请重试。");
  }
  const keys = new Set<string>();
  const options = item.options.map((option: { key?: unknown; value?: unknown } | null) => {
    if (
      !option ||
      typeof option.key !== "string" ||
      !option.key.trim() ||
      option.key.length > 16 ||
      keys.has(option.key) ||
      typeof option.value !== "string" ||
      !option.value.trim() ||
      option.value.length > 512
    ) {
      throw new Error("生成结果中存在缺失或重复的选项，请重试。");
    }
    keys.add(option.key);
    return { key: option.key, value: option.value, score: null, prop: null };
  });
  return { title: item.title, options };
}

export async function generateQuestionStream(
  request: QuestionGenerateRequest,
  onQuestion: (item: Item) => void,
  signal: AbortSignal,
): Promise<void> {
  const controller = new AbortController();
  const abort = () => controller.abort();
  signal.addEventListener("abort", abort, { once: true });
  if (signal.aborted) controller.abort();
  let timedOut = false;
  let timeout: ReturnType<typeof setTimeout>;
  function resetTimeout() {
    clearTimeout(timeout);
    timeout = setTimeout(() => {
      timedOut = true;
      controller.abort();
    }, 120_000);
  }
  let reader: ReadableStreamDefaultReader<Uint8Array> | undefined;
  let receivedCount = 0;
  resetTimeout();
  try {
    const response = await fetch("/api/questions/ai/generate/sse", {
      method: "POST",
      credentials: "include",
      headers: { "Content-Type": "application/json", Accept: "text/event-stream" },
      body: JSON.stringify(request),
      signal: controller.signal,
    });
    if (response.status === 401) state.user = null;
    if (!response.ok) {
      const result = await response.json().catch(() => null);
      throw new Error(result?.message || `生成请求失败（HTTP ${response.status}），请稍后重试。`);
    }
    if (!response.headers.get("Content-Type")?.includes("text/event-stream") || !response.body) {
      const result = await response.json().catch(() => null);
      throw new Error(result?.message || "服务未返回题目流，请确认后端 SSE 接口已启动。");
    }
    reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";
    let eventType = "";
    let dataLines: string[] = [];

    function dispatch() {
      const data = dataLines.join("\n");
      const type = eventType;
      dataLines = [];
      eventType = "";
      if (!data) return;
      if (type === "error") {
        let message = data;
        try {
          message = JSON.parse(data).message || data;
        } catch {
          // SSE 错误也可能以纯文本发送。
        }
        throw new Error(message);
      }
      if (data === "[DONE]" || type === "complete" || type === "done") return;
      if (receivedCount >= request.questionCount) {
        throw new Error("生成题目数量超过请求数量，请重试。");
      }
      const question = parseQuestion(data, request.optionCount);
      onQuestion(question);
      receivedCount++;
    }

    function consumeLines(final = false) {
      while (buffer.length) {
        const match = /[\r\n]/.exec(buffer);
        if (!match) break;
        const index = match.index;
        // CRLF 可以跨两个网络分片，先等待下一个分片。
        if (buffer[index] === "\r" && index === buffer.length - 1 && !final) break;
        const line = buffer.slice(0, index);
        const separatorLength = buffer[index] === "\r" && buffer[index + 1] === "\n" ? 2 : 1;
        buffer = buffer.slice(index + separatorLength);
        if (!line) {
          dispatch();
        } else if (!line.startsWith(":")) {
          const colon = line.indexOf(":");
          const field = colon < 0 ? line : line.slice(0, colon);
          let value = colon < 0 ? "" : line.slice(colon + 1);
          if (value.startsWith(" ")) value = value.slice(1);
          if (field === "data") dataLines.push(value);
          if (field === "event") eventType = value;
        }
      }
      if (buffer.length + dataLines.join("").length > 1_000_000) {
        throw new Error("生成消息过大，请减少题目或选项数量。");
      }
    }

    while (true) {
      const { value, done } = await reader.read();
      if (done) {
        buffer += decoder.decode();
        consumeLines(true);
        // SSE 事件必须以空行结束；丢弃未完整发送的最后一条。
        if (buffer.trim() || dataLines.length || eventType) {
          throw new Error("生成连接中断，最后一道题未完整接收。已接收的题目可以保留。");
        }
        break;
      }
      resetTimeout();
      buffer += decoder.decode(value, { stream: true });
      consumeLines();
    }
    if (receivedCount !== request.questionCount) {
      throw new Error(
        `生成提前结束，仅收到 ${receivedCount}/${request.questionCount} 道题。可保留已收到的题目或重新生成。`,
      );
    }
  } catch (exception) {
    if (signal.aborted) throw new DOMException("生成已停止", "AbortError");
    if (timedOut) throw new Error("长时间未收到生成数据，已停止等待。可保留已收到的题目或重试。");
    if (exception instanceof TypeError) {
      throw new Error("生成连接中断或服务不可用。可保留已收到的题目，稍后重试。");
    }
    throw exception;
  } finally {
    clearTimeout(timeout!);
    signal.removeEventListener("abort", abort);
    if (reader) {
      await reader.cancel().catch(() => {});
      reader.releaseLock();
    }
    controller.abort();
  }
}
