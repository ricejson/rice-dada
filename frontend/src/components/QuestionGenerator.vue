<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref } from "vue";
import { Sparkles } from "lucide-vue-next";
import { generateQuestionStream } from "../questionStream";
import type { Item, QuestionGenerateRequest } from "../types";
import Modal from "./Modal.vue";

const props = defineProps<{ appId: string; appType: number; existingCount: number }>();
const emit = defineEmits<{
  close: [];
  apply: [items: Item[], mode: "append" | "replace"];
}>();
const form = reactive({ questionCount: 5, optionCount: 4 });
const mode = ref<"append" | "replace">(props.existingCount ? "append" : "replace");
const generating = ref(false);
const error = ref("");
const generatedItems = ref<Item[]>([]);
const stopped = ref(false);
let controller: AbortController | undefined;
onBeforeUnmount(() => controller?.abort());

function stop() {
  controller?.abort();
}

function close() {
  stop();
  emit("close");
}
const exceedsLimit = computed(
  () => mode.value === "append" && props.existingCount + generatedItems.value.length > 100,
);

async function generate() {
  if (generating.value) return;
  error.value = "";
  if (
    !Number.isInteger(form.questionCount) ||
    form.questionCount < 1 ||
    form.questionCount > 20 ||
    !Number.isInteger(form.optionCount) ||
    form.optionCount < 2 ||
    form.optionCount > 26
  ) {
    error.value = "每次可生成 1–20 道题，每题 2–26 个选项，请填写整数。";
    return;
  }
  generating.value = true;
  stopped.value = false;
  generatedItems.value = [];
  const currentController = new AbortController();
  controller = currentController;
  try {
    const request: QuestionGenerateRequest = { appId: props.appId, ...form };
    await generateQuestionStream(
      request,
      (item) => generatedItems.value.push(item),
      currentController.signal,
    );
  } catch (exception) {
    if (currentController.signal.aborted) {
      stopped.value = true;
    } else {
      error.value = exception instanceof Error ? exception.message : "生成失败，请稍后重试。";
    }
  } finally {
    generating.value = false;
    controller = undefined;
  }
}

function apply() {
  if (!generating.value && generatedItems.value.length && !exceedsLimit.value) {
    emit(
      "apply",
      generatedItems.value.map((item) => ({
        title: item.title,
        options: item.options.map((option) => ({ ...option })),
      })),
      mode.value,
    );
  }
}
</script>

<template>
  <Modal @close="close">
    <span class="eyebrow">AI QUESTION STUDIO</span>
    <h2>
      <Sparkles :size="21" />
      AI 生成题目
    </h2>
    <p class="muted">
      根据已保存的应用信息生成题目，每收到一道题就会实时展示，确认后放入编辑草稿。
    </p>
    <form
      class="form-stack"
      @submit.prevent="generate"
      :aria-busy="generating"
    >
      <div class="form-row">
        <label>
          题目数量
          <input
            v-model.number="form.questionCount"
            type="number"
            min="1"
            max="20"
            step="1"
            required
            :disabled="generating"
          />
        </label>
        <label>
          每题选项数量
          <input
            v-model.number="form.optionCount"
            type="number"
            min="2"
            max="26"
            step="1"
            required
            :disabled="generating"
          />
        </label>
      </div>
      <p class="hint">每次最多生成 20 道题；应用总题数最多 100 道。生成需要一些时间。</p>
      <p
        v-if="error"
        class="inline-error"
        role="alert"
      >
        {{ error }}
      </p>
      <p
        v-if="generating"
        class="hint"
        role="status"
      >
        正在生成题目，已收到 {{ generatedItems.length }}/{{ form.questionCount }}
        道。当前草稿会完整保留。
      </p>
      <p
        v-else-if="stopped"
        class="hint"
        role="status"
      >
        已停止生成，保留了 {{ generatedItems.length }} 道题，可应用到草稿。
      </p>
      <p
        v-else-if="!error && generatedItems.length"
        class="hint"
        role="status"
      >
        生成完成，共收到 {{ generatedItems.length }} 道题。
      </p>
      <button
        class="primary full"
        :disabled="generating"
      >
        <Sparkles :size="16" />
        {{ generating ? "正在生成…" : generatedItems.length ? "重新生成" : "开始生成" }}
      </button>
      <button
        v-if="generating"
        type="button"
        @click="stop"
      >
        停止生成
      </button>
    </form>
    <section
      v-if="generatedItems.length"
      class="generation-preview"
      aria-label="生成题目预览"
    >
      <h3>生成预览 · {{ generatedItems.length }} 道题</h3>
      <ol class="generated-questions">
        <li
          v-for="(item, index) in generatedItems"
          :key="index"
        >
          <strong>{{ item.title }}</strong>
          <p
            v-for="option in item.options"
            :key="option.key"
          >
            {{ option.key }}. {{ option.value }}
          </p>
        </li>
      </ol>
      <p class="hint">
        {{
          appType === 0 ? "应用后，请为每个选项填写分数。" : "应用后，请为每个选项填写测评属性。"
        }}
        生成和应用草稿都不会自动保存。
      </p>
      <label v-if="existingCount">
        应用方式
        <select
          v-model="mode"
          :disabled="generating"
        >
          <option value="append">追加到当前 {{ existingCount }} 道题后</option>
          <option value="replace">替换当前全部 {{ existingCount }} 道题</option>
        </select>
      </label>
      <p
        v-if="mode === 'replace' && existingCount"
        class="inline-error"
      >
        确认应用后，当前编辑器内的题目（含未保存修改）会被替换；数据库中的题目要点击“保存题目”才会更新。
      </p>
      <p
        v-if="exceedsLimit"
        class="inline-error"
        role="alert"
      >
        追加后超过 100 道题，请减少生成数量或选择替换。
      </p>
      <div class="form-footer">
        <button
          :disabled="generating"
          @click="close"
        >
          取消
        </button>
        <button
          class="primary"
          :disabled="generating || exceedsLimit"
          @click="apply"
        >
          确认应用到草稿
        </button>
      </div>
    </section>
  </Modal>
</template>
