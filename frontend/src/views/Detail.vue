<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ArrowLeft, Share2, Pencil, Check, ArrowRight, Shapes } from "lucide-vue-next";
import { api, state, notify, reviewNames } from "../api";
import type { App, Question, Answer } from "../types";
const route = useRoute(),
  router = useRouter(),
  app = ref<App>(),
  question = ref<Question | null>(null),
  choices = ref<string[]>([]),
  result = ref<Answer>(),
  busy = ref(false),
  error = ref(""),
  started = ref(false);
const canEdit = computed(
  () => state.user && (state.user.userRole === "admin" || state.user.id === app.value?.userId),
);
const submitError = ref("");
const aiAssessment = computed(() => app.value?.appType === 1 && app.value?.scoringStrategy === 1);
const answered = computed(() => choices.value.filter(Boolean).length);
async function load() {
  try {
    app.value = await api<App>(`/apps/${route.params.id}`);
    question.value = await api<Question | null>(`/questions/by-app/${route.params.id}`);
    choices.value = Array(question.value?.questionContent.length || 0).fill("");
  } catch (e) {
    error.value = (e as Error).message;
  }
}
onMounted(load);
async function share() {
  try {
    await navigator.clipboard.writeText(location.href);
    notify("分享链接已复制");
  } catch {
    notify("复制失败，请复制地址栏链接", true);
  }
}
async function start() {
  if (!state.user) {
    router.push({ path: "/login", query: { redirect: route.fullPath } });
    return;
  }
  started.value = true;
}
async function submit() {
  if (busy.value) return;
  submitError.value = "";
  busy.value = true;
  try {
    result.value = await api<Answer>("/answers", "POST", {
      appId: app.value!.id,
      choices: choices.value,
    });
    notify("答题完成，已保存你的结果");
  } catch (e) {
    submitError.value = e instanceof Error ? e.message : "提交失败，请重试";
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <RouterLink
    to="/"
    class="back-link"
  >
    <ArrowLeft :size="16" />
    返回应用列表
  </RouterLink>
  <p
    v-if="error"
    class="inline-error"
    role="alert"
  >
    {{ error }}
  </p>
  <div
    v-else-if="!app"
    class="empty"
  >
    正在加载应用…
  </div>
  <template v-else>
    <section class="panel detail-intro">
      <div class="detail-icon"><Shapes :size="45" /></div>
      <div class="detail-heading">
        <div class="inline-actions">
          <span class="pill">{{ app.appType === 1 ? "趣味测评" : "知识问答" }}</span>
          <span
            class="status"
            :class="`status-${app.reviewStatus}`"
          >
            {{ reviewNames[app.reviewStatus] }}
          </span>
        </div>
        <h1>{{ app.appName }}</h1>
        <p>{{ app.appDesc || "从回答第一个问题，开始这次探索。" }}</p>
        <p
          v-if="app.reviewMessage"
          class="muted"
        >
          审核意见：{{ app.reviewMessage }}
        </p>
        <span class="muted">
          {{ question?.questionContent.length || 0 }} 道题 ·
          {{
            app.scoringStrategy === 1
              ? aiAssessment
                ? "AI 测评"
                : "AI 得分 · 暂未支持"
              : "自定义评分"
          }}
        </span>
      </div>
      <div class="detail-actions">
        <RouterLink
          v-if="canEdit"
          :to="`/apps/${app.id}/edit`"
          class="button"
        >
          <Pencil :size="16" />
          编辑应用
        </RouterLink>
        <button
          v-if="app.reviewStatus === 1"
          @click="share"
        >
          <Share2 :size="16" />
          分享应用
        </button>
      </div>
    </section>
    <section
      v-if="result"
      class="panel result-panel"
    >
      <span class="result-check"><Check :size="30" /></span>
      <span class="eyebrow">YOUR RESULT</span>
      <h2>{{ result.resultName }}</h2>
      <strong
        v-if="result.resultScore != null"
        class="score"
      >
        {{ result.resultScore }}
        <small>分</small>
      </strong>
      <img
        v-if="result.resultPicture"
        :src="result.resultPicture"
        alt="测评结果图片"
        class="result-image"
      />
      <p class="preserve">{{ result.resultDesc }}</p>
      <div class="inline-actions">
        <RouterLink
          to="/records"
          class="button primary"
        >
          查看答题记录
          <ArrowRight :size="16" />
        </RouterLink>
        <button
          @click="
            result = undefined;
            started = false;
            choices.fill('');
          "
        >
          再答一次
        </button>
      </div>
    </section>
    <section
      v-else-if="!started"
      class="panel start-panel"
    >
      <h2>准备好，开始探索了吗？</h2>
      <p class="muted">选择最适合你的答案，完成后即可查看结果。</p>
      <p
        v-if="app.scoringStrategy === 1 && !aiAssessment"
        class="inline-error"
      >
        AI 得分类暂未支持，请选择 AI 测评或自定义评分应用。
      </p>
      <p
        v-else-if="app.reviewStatus !== 1"
        class="inline-error"
      >
        应用通过审核后才能作答。
      </p>
      <p
        v-else-if="!question"
        class="inline-error"
      >
        创建者还没有添加题目。
      </p>
      <button
        v-else
        class="primary"
        @click="start"
      >
        {{ state.user ? "开始答题" : "登录后开始答题" }}
        <ArrowRight :size="17" />
      </button>
    </section>
    <form
      :aria-busy="busy"
      v-else
      @submit.prevent="submit"
    >
      <div class="answer-progress">
        <span>已完成 {{ answered }} / {{ question?.questionContent.length }}</span>
        <progress
          :value="answered"
          :max="question?.questionContent.length"
        />
      </div>
      <section
        v-for="(item, i) in question?.questionContent"
        :key="i"
        class="panel question-panel"
      >
        <span class="eyebrow">QUESTION {{ String(i + 1).padStart(2, "0") }}</span>
        <h2>{{ item.title }}</h2>
        <label
          v-for="option in item.options"
          :key="option.key"
          class="answer-option"
          :class="{ chosen: choices[i] === option.key }"
        >
          <input
            v-model="choices[i]"
            type="radio"
            :name="`q-${i}`"
            :value="option.key"
            required
            :disabled="busy"
          />
          <span class="option-key">{{ option.key }}</span>
          {{ option.value }}
          <Check
            v-if="choices[i] === option.key"
            :size="18"
          />
        </label>
      </section>
      <p
        v-if="submitError"
        class="inline-error"
        role="alert"
      >
        {{ submitError }}，答案已保留，可重新提交。
      </p>
      <p
        v-if="busy && aiAssessment"
        class="hint"
        role="status"
      >
        AI 正在分析你的答案，请稍候，勿重复提交。
      </p>
      <div class="submit-bar">
        <span class="muted">
          {{
            aiAssessment ? "由 AI 根据你的回答生成个性化测评，仅供参考。" : "你的答案，只属于你。"
          }}
        </span>
        <button
          class="primary"
          :disabled="busy || answered !== question?.questionContent.length"
        >
          {{ busy ? (aiAssessment ? "AI 分析中…" : "正在提交…") : "提交答案，查看结果" }}
          <ArrowRight :size="17" />
        </button>
      </div>
    </form>
  </template>
</template>
