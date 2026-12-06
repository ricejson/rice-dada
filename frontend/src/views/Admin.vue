<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import { useRouter } from "vue-router";
import { ShieldCheck, Plus, ExternalLink } from "lucide-vue-next";
import { api, query, date, failure, notify, reviewNames, state, restoreSession } from "../api";
import type { User, App, Rule, Answer, Page } from "../types";
import Modal from "../components/Modal.vue";
import Pagination from "../components/Pagination.vue";
type Row = Partial<User & App & Rule & Answer> & {
  id: string;
  appId?: string;
  questionContent?: string;
};
const router = useRouter(),
  tab = ref("apps"),
  records = ref<Row[]>([]),
  current = ref(1),
  total = ref(0),
  search = ref(""),
  busy = ref(false),
  error = ref(""),
  deleting = ref<Row>(),
  reviewing = ref<Row>(),
  editing = ref<Row>(),
  creating = ref(false),
  answerDetail = ref<Answer>();
const tabs = [
  { key: "apps", name: "应用审核" },
  { key: "users", name: "用户管理" },
  { key: "questions", name: "题目管理" },
  { key: "scoring-results", name: "评分规则" },
  { key: "answers", name: "答题记录" },
];
const userForm = reactive({
  userAccount: "",
  userPassword: "",
  userName: "",
  userAvatar: "",
  userProfile: "",
  userRole: "user",
});
const review = reactive({ reviewStatus: 1, reviewMessage: "" });
async function load(page = 1) {
  busy.value = true;
  error.value = "";
  current.value = page;
  try {
    const p = await api<Page<Row>>(
      "/" +
        tab.value +
        query({
          current: page,
          pageSize: 10,
          manage: tab.value === "apps" || tab.value === "answers",
          search: search.value,
        }),
    );
    records.value = p.records;
    total.value = p.total;
  } catch (e) {
    error.value = (e as Error).message;
    records.value = [];
  } finally {
    busy.value = false;
  }
}
function switchTab(value: string) {
  tab.value = value;
  search.value = "";
  load();
}
function editUser(row?: Row) {
  editing.value = row;
  creating.value = !row;
  Object.assign(userForm, {
    userAccount: row?.userAccount || "",
    userPassword: "",
    userName: row?.userName || "",
    userAvatar: row?.userAvatar || "",
    userProfile: row?.userProfile || "",
    userRole: row?.userRole || "user",
  });
}
async function saveUser() {
  busy.value = true;
  try {
    await api(
      editing.value ? `/users/${editing.value.id}` : "/users",
      editing.value ? "PUT" : "POST",
      userForm,
    );
    const self = editing.value?.id === state.user?.id;
    editing.value = undefined;
    creating.value = false;
    notify("用户已保存");
    if (self) {
      await restoreSession();
      if (state.user?.userRole !== "admin") {
        router.push("/");
        return;
      }
    }
    await load(current.value);
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
async function saveReview() {
  busy.value = true;
  try {
    await api(`/apps/${reviewing.value!.id}/review`, "POST", review);
    reviewing.value = undefined;
    notify("审核结果已保存");
    await load(current.value);
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
async function remove() {
  busy.value = true;
  try {
    await api(`/${tab.value}/${deleting.value!.id}`, "DELETE");
    deleting.value = undefined;
    notify("已删除");
    await load(records.value.length === 1 && current.value > 1 ? current.value - 1 : current.value);
  } catch (e) {
    failure(e);
  } finally {
    busy.value = false;
  }
}
function openReview(row: Row) {
  reviewing.value = row;
  review.reviewStatus = 1;
  review.reviewMessage = "";
}
async function showAnswer(id: string) {
  try {
    answerDetail.value = await api<Answer>(`/answers/${id}`);
  } catch (e) {
    failure(e);
  }
}
onMounted(() => load());
</script>
<template>
  <div class="section-heading">
    <div>
      <span class="eyebrow">ADMINISTRATION</span>
      <h1>
        <ShieldCheck :size="28" />
        管理后台
      </h1>
      <p class="muted">维护良好的内容，让每一次探索都值得信赖。</p>
    </div>
    <button
      v-if="tab === 'users'"
      class="primary"
      @click="editUser()"
    >
      <Plus :size="16" />
      新增用户
    </button>
    <RouterLink
      v-else-if="tab === 'apps'"
      to="/apps/new"
      class="button primary"
    >
      <Plus :size="16" />
      创建应用
    </RouterLink>
  </div>
  <div class="tabs admin-tabs">
    <button
      v-for="t in tabs"
      :key="t.key"
      :class="{ selected: tab === t.key }"
      @click="switchTab(t.key)"
    >
      {{ t.name }}
    </button>
  </div>
  <section class="panel">
    <form
      v-if="tab === 'users' || tab === 'apps'"
      class="admin-search search"
      @submit.prevent="load()"
    >
      <input
        v-model="search"
        maxlength="128"
        :placeholder="tab === 'users' ? '搜索账号或昵称' : '搜索应用名称'"
        aria-label="管理列表搜索"
      />
      <button>搜索</button>
    </form>
    <p
      v-if="error"
      role="alert"
      class="inline-error"
    >
      {{ error }}
    </p>
    <div
      v-if="busy"
      class="empty"
    >
      正在加载…
    </div>
    <div
      v-else-if="!records.length"
      class="empty"
    >
      暂无数据
    </div>
    <div
      v-else
      class="table-wrap"
    >
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>
              {{
                tab === "users"
                  ? "用户"
                  : tab === "apps"
                    ? "应用名称"
                    : tab === "questions"
                      ? "所属应用"
                      : "结果名称"
              }}
            </th>
            <th>
              {{
                tab === "users"
                  ? "角色"
                  : tab === "apps"
                    ? "审核状态"
                    : tab === "answers"
                      ? "得分"
                      : "所属应用"
              }}
            </th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="r in records"
            :key="r.id"
          >
            <td class="muted">#{{ r.id }}</td>
            <td>
              <template v-if="tab === 'users'">
                <strong>{{ r.userName }}</strong>
                <p class="muted">{{ r.userAccount }}</p>
              </template>
              <RouterLink
                v-else-if="tab === 'apps'"
                :to="`/apps/${r.id}`"
              >
                {{ r.appName }}
              </RouterLink>
              <RouterLink
                v-else-if="tab === 'questions'"
                :to="`/apps/${r.appId}/edit?tab=questions`"
              >
                应用 #{{ r.appId }} 的题目
              </RouterLink>
              <span v-else>{{ r.resultName }}</span>
            </td>
            <td>
              <span
                v-if="tab === 'apps'"
                class="status"
                :class="`status-${r.reviewStatus}`"
              >
                {{ reviewNames[r.reviewStatus!] }}
              </span>
              <span
                v-else-if="tab === 'users'"
                class="pill"
              >
                {{ { admin: "管理员", user: "普通用户", ban: "已封禁" }[r.userRole!] }}
              </span>
              <span v-else-if="tab === 'answers'">{{ r.resultScore ?? "测评" }}</span>
              <span v-else>#{{ r.appId }}</span>
            </td>
            <td>{{ date(r.createTime || "") }}</td>
            <td>
              <div class="inline-actions">
                <button
                  v-if="tab === 'users'"
                  class="text-button"
                  @click="editUser(r)"
                >
                  编辑
                </button>
                <template v-if="tab === 'apps'">
                  <button
                    class="text-button"
                    @click="openReview(r)"
                  >
                    审核
                  </button>
                  <RouterLink
                    :to="`/apps/${r.id}/edit`"
                    class="text-button"
                  >
                    编辑
                  </RouterLink>
                </template>
                <RouterLink
                  v-if="tab === 'questions' || tab === 'scoring-results'"
                  :to="`/apps/${r.appId}/edit?tab=${tab === 'questions' ? 'questions' : 'rules'}`"
                  class="text-button"
                >
                  编辑
                  <ExternalLink :size="13" />
                </RouterLink>
                <button
                  v-if="tab === 'answers'"
                  class="text-button"
                  @click="showAnswer(r.id)"
                >
                  查看详情
                </button>
                <button
                  class="text-button danger-text"
                  @click="deleting = r"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pagination
      :current="current"
      :total="total"
      :size="10"
      @change="load"
    />
  </section>
  <Modal
    v-if="editing || creating"
    @close="
      editing = undefined;
      creating = false;
    "
  >
    <h2>{{ creating ? "新增" : "编辑" }}用户</h2>
    <form
      class="form-stack"
      @submit.prevent="saveUser"
    >
      <template v-if="creating">
        <label>
          账号
          <input
            v-model="userForm.userAccount"
            required
            pattern="[a-zA-Z0-9_]{4,32}"
            minlength="4"
            maxlength="32"
          />
        </label>
        <label>
          初始密码
          <input
            v-model="userForm.userPassword"
            type="password"
            required
            minlength="8"
            maxlength="72"
            autocomplete="new-password"
          />
        </label>
      </template>
      <label>
        用户昵称
        <input
          v-model="userForm.userName"
          required
          maxlength="128"
        />
      </label>
      <template v-if="editing">
        <label>
          头像地址
          <input
            v-model="userForm.userAvatar"
            type="url"
            maxlength="1024"
          />
        </label>
        <label>
          简介
          <textarea
            v-model="userForm.userProfile"
            maxlength="512"
          />
        </label>
      </template>
      <label>
        角色
        <select v-model="userForm.userRole">
          <option value="user">普通用户</option>
          <option value="admin">管理员</option>
          <option value="ban">封禁</option>
        </select>
      </label>
      <button
        class="primary full"
        :disabled="busy"
      >
        保存用户
      </button>
    </form>
  </Modal>
  <Modal
    v-if="reviewing"
    @close="reviewing = undefined"
  >
    <h2>审核「{{ reviewing.appName }}」</h2>
    <p class="muted">请先检查题目与评分规则，再决定是否向所有用户公开。</p>
    <form
      class="form-stack"
      @submit.prevent="saveReview"
    >
      <label>
        审核结果
        <select v-model.number="review.reviewStatus">
          <option :value="1">通过审核</option>
          <option :value="2">拒绝</option>
        </select>
      </label>
      <label>
        审核意见
        <textarea
          v-model="review.reviewMessage"
          maxlength="512"
          rows="3"
        />
      </label>
      <button
        class="primary full"
        :disabled="busy"
      >
        提交审核结果
      </button>
    </form>
  </Modal>
  <Modal
    v-if="deleting"
    @close="deleting = undefined"
  >
    <h2>确认删除？</h2>
    <p>
      即将删除记录 #{{ deleting.id }}。{{
        tab === "apps"
          ? "关联题目和评分规则会一起删除，历史答题结果将保留。"
          : "此操作会从列表移除这条记录。"
      }}
    </p>
    <button
      class="danger"
      :disabled="busy"
      @click="remove"
    >
      确认删除
    </button>
  </Modal>
  <Modal
    v-if="answerDetail"
    @close="answerDetail = undefined"
  >
    <span class="eyebrow">ANSWER #{{ answerDetail.id }}</span>
    <h2>{{ answerDetail.resultName }}</h2>
    <p
      v-if="answerDetail.resultScore !== null"
      class="score"
    >
      {{ answerDetail.resultScore }}
      <small>分</small>
    </p>
    <p class="preserve">{{ answerDetail.resultDesc }}</p>
    <p class="muted">选项：{{ JSON.parse(answerDetail.choices).join(" / ") }}</p>
    <p class="muted">用户 #{{ answerDetail.userId }} · {{ date(answerDetail.createTime) }}</p>
  </Modal>
</template>
