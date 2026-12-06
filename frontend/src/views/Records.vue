<script setup lang="ts">
import { ref, onMounted } from "vue";
import { BookOpen, ArrowUpRight, Trophy } from "lucide-vue-next";
import { api, query, date } from "../api";
import type { Answer, Page } from "../types";
import Pagination from "../components/Pagination.vue";
import Modal from "../components/Modal.vue";
const records = ref<Answer[]>([]),
  total = ref(0),
  current = ref(1),
  busy = ref(false),
  error = ref(""),
  detail = ref<Answer>();
async function load(page = 1) {
  busy.value = true;
  error.value = "";
  current.value = page;
  try {
    const p = await api<Page<Answer>>("/answers" + query({ current: page, pageSize: 10 }));
    records.value = p.records;
    total.value = p.total;
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    busy.value = false;
  }
}
async function show(id: string) {
  try {
    detail.value = await api<Answer>(`/answers/${id}`);
  } catch (e) {
    error.value = (e as Error).message;
  }
}
onMounted(() => load());
</script>
<template>
  <div class="section-heading">
    <div>
      <span class="eyebrow">YOUR EXPLORATION JOURNAL</span>
      <h1>
        我的答题记录
        <span class="count">{{ total }}</span>
      </h1>
      <p class="muted">每一次探索，都留下了自己的答案。</p>
    </div>
    <RouterLink
      to="/"
      class="button"
    >
      发现更多应用
      <ArrowUpRight :size="16" />
    </RouterLink>
  </div>
  <p
    v-if="error"
    role="alert"
    class="inline-error"
  >
    {{ error }}
  </p>
  <section class="panel">
    <div
      v-if="busy"
      class="empty"
    >
      正在加载记录…
    </div>
    <div
      v-else-if="!records.length"
      class="empty"
    >
      <BookOpen :size="40" />
      <h3>还没有答题记录</h3>
      <p>去发现一个感兴趣的应用，开启第一次探索。</p>
      <RouterLink
        to="/"
        class="button primary"
      >
        去发现应用
      </RouterLink>
    </div>
    <div
      v-else
      class="table-wrap"
    >
      <table>
        <thead>
          <tr>
            <th>答题结果</th>
            <th>应用 ID</th>
            <th>得分</th>
            <th>答题时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="a in records"
            :key="a.id"
          >
            <td>
              <span class="table-title">
                <Trophy :size="17" />
                {{ a.resultName }}
              </span>
            </td>
            <td>
              <RouterLink :to="`/apps/${a.appId}`">#{{ a.appId }}</RouterLink>
            </td>
            <td>{{ a.resultScore ?? "测评结果" }}</td>
            <td>{{ date(a.createTime) }}</td>
            <td>
              <button
                class="text-button"
                @click="show(a.id)"
              >
                查看详情
              </button>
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
    v-if="detail"
    @close="detail = undefined"
  >
    <span class="eyebrow">ANSWER RESULT #{{ detail.id }}</span>
    <h2>{{ detail.resultName }}</h2>
    <p
      v-if="detail.resultScore !== null"
      class="score"
    >
      {{ detail.resultScore }}
      <small>分</small>
    </p>
    <img
      v-if="detail.resultPicture"
      :src="detail.resultPicture"
      class="result-image"
      alt="结果图片"
    />
    <p class="preserve">{{ detail.resultDesc }}</p>
    <p class="muted">我的选项：{{ JSON.parse(detail.choices).join(" / ") }}</p>
    <p class="muted">{{ date(detail.createTime) }}</p>
  </Modal>
</template>
