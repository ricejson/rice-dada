<script setup lang="ts">
import { reactive, ref, computed, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  ArrowLeft,
  Plus,
  Save,
  Trash2,
  ClipboardList,
  Settings2,
  Trophy,
  ArrowUpRight,
  Sparkles,
} from "lucide-vue-next";
import { api, failure, notify, reviewNames } from "../api";
import type { App, Question, Item, Rule } from "../types";
import Modal from "../components/Modal.vue";
import QuestionGenerator from "../components/QuestionGenerator.vue";
const route = useRoute(),
  router = useRouter(),
  id = computed(() => route.params.id as string | undefined),
  tab = ref(String(route.query.tab || "app")),
  busy = ref(false),
  loading = ref(true),
  error = ref(""),
  app = ref<App>(),
  question = ref<Question | null>(null),
  rules = ref<Rule[]>([]),
  items = ref<Item[]>([]),
  confirmDelete = ref(false),
  deletingApp = ref(false);
const appType = computed(() => app.value?.appType ?? form.appType);
const form = reactive({
  appName: "",
  appDesc: "",
  appIcon: "",
  appType: 0,
  scoringStrategy: 0,
});
const rule = reactive({
  id: "",
  resultName: "",
  resultDesc: "",
  resultPicture: "",
  props: "",
  resultScoreRange: 0,
});
const showRule = ref(false);
const showGenerator = ref(false);
function applyGeneratedQuestions(generatedItems: Item[], mode: "append" | "replace") {
  items.value = mode === "append" ? [...items.value, ...generatedItems] : generatedItems;
  showGenerator.value = false;
  notify("生成题目已放入草稿，请补充分数或属性后保存");
}
async function load() {
  try {
    if (id.value) {
      app.value = await api<App>(`/apps/${id.value}`);
      Object.assign(form, app.value);
      [question.value, rules.value] = await Promise.all([
        api<Question | null>(`/questions/by-app/${id.value}`),
        api<Rule[]>(`/scoring-results/by-app/${id.value}`),
      ]);
      items.value = question.value?.questionContent || [];
    }
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}
onMounted(load);
async function saveApp() {
  if (form.scoringStrategy === 1 && form.appType !== 1) {
    notify("AI 测评仅支持测评类应用，请修改应用类型或选择自定义评分", true);
    return;
  }
  busy.value = true;
  try {
    const a = await api<App>(
      id.value ? `/apps/${id.value}` : "/apps",
      id.value ? "PUT" : "POST",
      form,
    );
    notify("应用已保存，等待审核");
    if (!id.value) await router.replace(`/apps/${a.id}/edit`);
    else app.value = a;
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
function addQuestion() {
  items.value.push({
    title: "",
    options: [
      { key: "A", value: "", score: 0, prop: "" },
      { key: "B", value: "", score: 0, prop: "" },
    ],
  });
}
function addOption(i: number) {
  const options = items.value[i].options;
  const key = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".split("").find((k) => !options.some((o) => o.key === k));
  if (key) options.push({ key, value: "", score: 0, prop: "" });
}
async function saveQuestions() {
  busy.value = true;
  try {
    question.value = await api<Question>(
      question.value ? `/questions/${question.value.id}` : "/questions",
      question.value ? "PUT" : "POST",
      { appId: id.value, questionContent: items.value },
    );
    notify("题目已保存，应用需要重新审核");
    if (app.value) app.value.reviewStatus = 0;
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
async function deleteQuestions() {
  busy.value = true;
  try {
    await api(`/questions/${question.value!.id}`, "DELETE");
    question.value = null;
    items.value = [];
    confirmDelete.value = false;
    notify("题目已删除");
    if (app.value) app.value.reviewStatus = 0;
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
function editRule(r?: Rule) {
  Object.assign(
    rule,
    r
      ? {
          id: r.id,
          resultName: r.resultName,
          resultDesc: r.resultDesc,
          resultPicture: r.resultPicture,
          props: JSON.parse(r.resultProp || "[]").join(", "),
          resultScoreRange: r.resultScoreRange ?? 0,
        }
      : {
          id: "",
          resultName: "",
          resultDesc: "",
          resultPicture: "",
          props: "",
          resultScoreRange: 0,
        },
  );
  showRule.value = true;
}
async function saveRule() {
  busy.value = true;
  try {
    await api(
      rule.id ? `/scoring-results/${rule.id}` : "/scoring-results",
      rule.id ? "PUT" : "POST",
      {
        appId: id.value,
        resultName: rule.resultName,
        resultDesc: rule.resultDesc,
        resultPicture: rule.resultPicture,
        resultScoreRange: appType.value === 0 ? rule.resultScoreRange : null,
        resultProp:
          appType.value === 1
            ? rule.props
                .split(/[,，]/)
                .map((p) => p.trim())
                .filter(Boolean)
            : [],
      },
    );
    rules.value = await api<Rule[]>(`/scoring-results/by-app/${id.value}`);
    showRule.value = false;
    notify("评分规则已保存，应用需要重新审核");
    if (app.value) app.value.reviewStatus = 0;
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
const deletingRule = ref<Rule>();
async function deleteRule() {
  busy.value = true;
  try {
    await api(`/scoring-results/${deletingRule.value!.id}`, "DELETE");
    rules.value = rules.value.filter((r) => r.id !== deletingRule.value!.id);
    deletingRule.value = undefined;
    notify("评分规则已删除");
    if (app.value) app.value.reviewStatus = 0;
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}

async function deleteApp() {
  busy.value = true;
  try {
    await api(`/apps/${id.value}`, "DELETE");
    notify("应用已删除");
    await router.push("/?mine=true");
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <RouterLink
    to="/?mine=true"
    class="back-link"
  >
    <ArrowLeft :size="16" />
    返回我的应用
  </RouterLink>
  <p
    v-if="error"
    class="inline-error"
    role="alert"
  >
    {{ error }}
  </p>
  <div
    v-else-if="loading"
    class="empty"
  >
    正在加载…
  </div>
  <template v-else>
    <div class="section-heading">
      <div>
        <span class="eyebrow">CREATOR STUDIO</span>
        <h1>{{ id ? "编辑应用" : "创建一个新应用" }}</h1>
        <p class="muted">让你的好问题，拥有自己的舞台。</p>
      </div>
      <div
        v-if="id"
        class="inline-actions"
      >
        <button
          class="danger-text"
          @click="deletingApp = true"
        >
          <Trash2 :size="15" />
          删除应用
        </button>
        <RouterLink
          :to="`/apps/${id}`"
          class="button"
        >
          预览应用
          <ArrowUpRight :size="16" />
        </RouterLink>
      </div>
    </div>
    <div class="editor-layout">
      <aside class="editor-sidebar panel">
        <button
          :class="{ selected: tab === 'app' }"
          @click="tab = 'app'"
        >
          <Settings2 :size="18" />
          基本信息
          <span>01</span>
        </button>
        <button
          :disabled="!id"
          :class="{ selected: tab === 'questions' }"
          @click="tab = 'questions'"
        >
          <ClipboardList :size="18" />
          题目管理
          <span>02</span>
        </button>
        <button
          :disabled="!id"
          :class="{ selected: tab === 'rules' }"
          @click="tab = 'rules'"
        >
          <Trophy :size="18" />
          评分规则
          <span>03</span>
        </button>
        <div class="sidebar-tip">
          <strong>创作小提示</strong>
          <p>先保存应用信息，再添加题目和评分规则。审核通过后，其他人就能发现你的应用。</p>
          <span
            v-if="app"
            class="status"
            :class="`status-${app.reviewStatus}`"
          >
            {{ reviewNames[app.reviewStatus] }}
          </span>
          <p v-if="app?.reviewMessage">{{ app.reviewMessage }}</p>
        </div>
      </aside>
      <section class="editor-main">
        <form
          v-if="tab === 'app'"
          class="panel form-stack"
          @submit.prevent="saveApp"
        >
          <div class="panel-heading">
            <h2>基本信息</h2>
            <p class="muted">一个好的名字，是探索的第一步。</p>
          </div>
          <label>
            应用名称
            <span class="required">*</span>
            <input
              v-model="form.appName"
              required
              maxlength="128"
              placeholder="为你的应用取一个名字"
            />
          </label>
          <label>
            应用描述
            <textarea
              v-model="form.appDesc"
              rows="4"
              maxlength="2048"
              placeholder="介绍一下这个应用，大家会发现什么？"
            />
          </label>
          <label>
            封面图片地址
            <input
              v-model="form.appIcon"
              type="url"
              maxlength="1024"
              placeholder="https://example.com/cover.png"
            />
          </label>
          <div class="form-row">
            <label>
              应用类型
              <select v-model.number="form.appType">
                <option :value="0">得分类 · 知识问答</option>
                <option :value="1">测评类 · 属性匹配</option>
              </select>
            </label>
            <label>
              评分策略
              <select v-model.number="form.scoringStrategy">
                <option :value="0">自定义评分</option>
                <option
                  :value="1"
                  :disabled="form.appType !== 1"
                >
                  AI 测评（仅测评类）
                </option>
              </select>
            </label>
          </div>
          <p class="hint">
            已有题目或评分规则时，修改类型前需先删除它们。保存后应用进入待审核状态。
          </p>
          <div class="form-footer">
            <button
              class="primary"
              :disabled="busy"
            >
              <Save :size="16" />
              {{ busy ? "保存中…" : "保存应用" }}
            </button>
          </div>
        </form>
        <div v-if="tab === 'questions'">
          <div class="panel panel-heading">
            <h2>题目管理</h2>
            <p class="muted">
              {{
                appType === 0
                  ? "为每个选项设置分数，答题后自动累加。"
                  : "为每个选项设置属性，例如 I、E、N、S。"
              }}
            </p>
            <p class="hint">
              可手动编写或使用 AI 生成，每个应用最多 100 道题。AI 根据已保存的应用信息出题。
            </p>
            <button
              type="button"
              :disabled="busy"
              @click="showGenerator = true"
            >
              <Sparkles :size="16" />
              AI 生成题目
            </button>
          </div>
          <form @submit.prevent="saveQuestions">
            <section
              v-for="(item, i) in items"
              :key="i"
              class="panel question-editor"
            >
              <div class="section-heading">
                <h3>题目 {{ String(i + 1).padStart(2, "0") }}</h3>
                <button
                  type="button"
                  class="icon-button danger-text"
                  @click="items.splice(i, 1)"
                  :aria-label="`移除题目${i + 1}`"
                >
                  <Trash2 :size="17" />
                </button>
              </div>
              <label>
                题目标题
                <input
                  v-model="item.title"
                  required
                  maxlength="512"
                  placeholder="写下你的问题"
                />
              </label>
              <div
                v-for="(option, j) in item.options"
                :key="j"
                class="option-editor"
              >
                <span class="option-key">{{ option.key }}</span>
                <input
                  v-model="option.value"
                  required
                  maxlength="512"
                  :aria-label="`题目${i + 1}选项${option.key}内容`"
                  placeholder="选项内容"
                />
                <label
                  v-if="appType === 0"
                  class="option-extra"
                >
                  分数
                  <input
                    v-model.number="option.score"
                    required
                    type="number"
                    min="0"
                    max="10000"
                    :aria-label="`题目${i + 1}选项${option.key}分数`"
                  />
                </label>
                <label
                  v-else
                  class="option-extra"
                >
                  属性
                  <input
                    v-model="option.prop"
                    required
                    maxlength="32"
                    placeholder="I"
                    :aria-label="`题目${i + 1}选项${option.key}属性`"
                  />
                </label>
                <button
                  type="button"
                  class="icon-button"
                  :disabled="item.options.length <= 2"
                  @click="item.options.splice(j, 1)"
                  :aria-label="`删除选项${option.key}`"
                >
                  ×
                </button>
              </div>
              <button
                type="button"
                class="text-button"
                :disabled="item.options.length >= 26"
                @click="addOption(i)"
              >
                <Plus :size="15" />
                添加选项
              </button>
            </section>
            <button
              type="button"
              class="add-question"
              :disabled="items.length >= 100"
              @click="addQuestion"
            >
              <Plus :size="18" />
              添加一道题目
            </button>
            <div class="submit-bar">
              <button
                v-if="question"
                type="button"
                class="danger-text"
                @click="confirmDelete = true"
              >
                <Trash2 :size="16" />
                删除全部题目
              </button>
              <span
                v-else
                class="muted"
              >
                {{ items.length }} 道题目
              </span>
              <button
                class="primary"
                :disabled="busy || !items.length"
              >
                <Save :size="16" />
                保存题目
              </button>
            </div>
          </form>
        </div>
        <div
          v-if="tab === 'rules'"
          class="panel"
        >
          <div class="section-heading">
            <div>
              <h2>评分规则</h2>
              <p class="muted">
                {{
                  appType === 0
                    ? "按总分匹配最高的可用分数阈值。建议添加一条 0 分兜底结果。"
                    : "按所选属性的匹配次数计分，次数最多的结果优先，同分时按创建顺序。"
                }}
              </p>
            </div>
            <button
              class="primary"
              @click="editRule()"
            >
              <Plus :size="16" />
              添加规则
            </button>
          </div>
          <p
            v-if="form.scoringStrategy === 1"
            class="hint"
          >
            AI 测评根据题目与答案生成结果，无需配置自定义评分规则。当前题目保存仍需填写选项属性。
          </p>
          <div
            v-if="!rules.length"
            class="empty"
          >
            还没有评分规则，添加你的第一个结果。
          </div>
          <div
            v-for="r in rules"
            :key="r.id"
            class="rule-row"
          >
            <span class="rule-icon"><Trophy :size="20" /></span>
            <div>
              <h3>{{ r.resultName }}</h3>
              <p class="muted">{{ r.resultDesc || "暂无描述" }}</p>
              <span class="pill">
                {{
                  appType === 0
                    ? `≥ ${r.resultScoreRange} 分`
                    : JSON.parse(r.resultProp || "[]").join(" · ")
                }}
              </span>
            </div>
            <div class="inline-actions">
              <button @click="editRule(r)">编辑</button>
              <button
                class="danger-text"
                @click="deletingRule = r"
              >
                删除
              </button>
            </div>
          </div>
        </div>
      </section>
    </div>
  </template>
  <QuestionGenerator
    v-if="showGenerator && id"
    :app-id="id"
    :app-type="appType"
    :existing-count="items.length"
    @close="showGenerator = false"
    @apply="applyGeneratedQuestions"
  />
  <Modal
    v-if="showRule"
    @close="showRule = false"
  >
    <h2>{{ rule.id ? "编辑" : "添加" }}评分规则</h2>
    <form
      class="form-stack"
      @submit.prevent="saveRule"
    >
      <label>
        结果名称
        <input
          v-model="rule.resultName"
          required
          maxlength="128"
          placeholder="例如：知识达人 / 物流师"
        />
      </label>
      <label>
        结果描述
        <textarea
          v-model="rule.resultDesc"
          rows="3"
          maxlength="4000"
        />
      </label>
      <label>
        结果图片地址
        <input
          v-model="rule.resultPicture"
          type="url"
          maxlength="1024"
        />
      </label>
      <label v-if="appType === 0">
        最低分数（含）
        <input
          v-model.number="rule.resultScoreRange"
          type="number"
          required
          min="0"
          max="1000000"
        />
      </label>
      <label v-else>
        属性集合
        <input
          v-model="rule.props"
          required
          placeholder="I, N, F, P"
        />
        <span class="hint">使用逗号分隔每个属性。</span>
      </label>
      <button
        class="primary full"
        :disabled="busy"
      >
        保存规则
      </button>
    </form>
  </Modal>
  <Modal
    v-if="confirmDelete"
    @close="confirmDelete = false"
  >
    <h2>删除全部题目？</h2>
    <p>已保存的题目将被删除，应用也会重新进入待审核状态。</p>
    <button
      class="danger"
      :disabled="busy"
      @click="deleteQuestions"
    >
      确认删除
    </button>
  </Modal>
  <Modal
    v-if="deletingRule"
    @close="deletingRule = undefined"
  >
    <h2>删除评分规则？</h2>
    <p>确认删除「{{ deletingRule.resultName }}」？已产生的答题结果不会受影响。</p>
    <button
      class="danger"
      :disabled="busy"
      @click="deleteRule"
    >
      确认删除
    </button>
  </Modal>
  <Modal
    v-if="deletingApp"
    @close="deletingApp = false"
  >
    <h2>确认删除应用？</h2>
    <p>应用及其题目和评分规则将一起删除，历史答题结果会保留。</p>
    <button
      class="danger"
      :disabled="busy"
      @click="deleteApp"
    >
      确认删除应用
    </button>
  </Modal>
</template>
