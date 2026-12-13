<script setup lang="ts">
import { ref, watch, computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import {
  Search,
  ArrowUpRight,
  ArrowRight,
  Plus,
  Shapes,
  Sparkles,
  ClipboardList,
  Share2,
  Pencil,
} from "lucide-vue-next";
import { api, query, failure, reviewNames, state, notify } from "../api";
import type { App, Page } from "../types";
import Pagination from "../components/Pagination.vue";
const route = useRoute(),
  router = useRouter(),
  mine = computed(() => route.query.mine === "true");
const records = ref<App[]>([]),
  total = ref(0),
  current = ref(1),
  search = ref(""),
  type = ref(""),
  busy = ref(false),
  error = ref("");
let generation = 0;
async function load(page = 1) {
  const g = ++generation;
  current.value = page;
  busy.value = true;
  error.value = "";
  try {
    if (mine.value && !state.user) {
      router.push({ path: "/login", query: { redirect: "/?mine=true" } });
      return;
    }
    const p = await api<Page<App>>(
      "/apps" +
        query({
          current: page,
          pageSize: 12,
          search: search.value,
          appType: type.value,
          mine: mine.value,
        }),
    );
    if (g === generation) {
      records.value = p.records;
      total.value = p.total;
    }
  } catch (e) {
    if (g === generation) error.value = (e as Error).message;
  } finally {
    if (g === generation) busy.value = false;
  }
}
watch(
  () => route.query.mine,
  () => load(),
  { immediate: true },
);
async function share(a: App) {
  try {
    await navigator.clipboard.writeText(`${location.origin}/apps/${a.id}`);
    notify("应用链接已复制");
  } catch (e) {
    failure(e);
  }
}
const tones = ["lavender", "peach", "mint", "blue"];
</script>
<template>
  <section class="hero">
    <div class="hero-copy">
      <span class="eyebrow">
        <span class="tiny-dot"></span>
        {{ mine ? "YOUR IDEAS, YOUR SPACE" : "EXPLORE · ANSWER · DISCOVER" }}
      </span>
      <!-- prettier-ignore -->
      <h1>{{ mine ? "好想法，从这里生长" : "让好奇心，找到答案" }}<span>。</span></h1>
      <p>
        {{
          mine
            ? "管理你创建的应用，把灵感变成每一个有趣的问题。"
            : "有趣的测评，实用的知识问答。发现你的新一面，也分享你的独特想法。"
        }}
      </p>
      <RouterLink
        to="/apps/new"
        class="button dark"
      >
        创建我的第一个应用
        <ArrowUpRight :size="17" />
      </RouterLink>
      <div class="hero-caption">
        <span class="mini-circles">
          <i>问</i>
          <i>答</i>
          <i>你</i>
        </span>
        每一个好问题，都值得被看见
      </div>
    </div>
    <div
      class="hero-illustration"
      aria-hidden="true"
    >
      <div class="orbit orbit-one"></div>
      <div class="orbit orbit-two"></div>
      <div class="floating-label label-one">
        <Sparkles :size="15" />
        发现不一样的自己
      </div>
      <div class="illustration-card">
        <span class="illustration-mark">
          <Shapes
            :size="42"
            :stroke-width="1.5"
          />
        </span>
        <span class="illustration-title">你的可能，不止一种</span>
        <span class="illustration-line"></span>
        <span class="illustration-line short"></span>
        <span class="illustration-answer">
          <span>✓</span>
          从一个好问题开始
          <ArrowRight :size="16" />
        </span>
      </div>
      <div class="floating-label label-two">
        <span class="green-check">✓</span>
        好奇，永远是个好开始
      </div>
      <span class="art-star">✳</span>
    </div>
  </section>
  <section class="catalog">
    <div class="section-heading">
      <div>
        <span class="eyebrow">{{ mine ? "MY WORKSPACE" : "THE DISCOVERY COLLECTION" }}</span>
        <h2>
          {{ mine ? "我的应用" : "发现应用" }}
          <span class="count">{{ total }}</span>
        </h2>
      </div>
      <RouterLink
        v-if="mine"
        to="/apps/new"
        class="button primary"
      >
        <Plus :size="17" />
        创建应用
      </RouterLink>
      <span
        v-else
        class="muted collection-caption"
      >
        从这里，开始一次新的探索 ↘
      </span>
    </div>
    <div class="toolbar">
      <div class="tabs">
        <button
          :class="{ selected: type === '' }"
          @click="
            type = '';
            load();
          "
        >
          全部应用
        </button>
        <button
          :class="{ selected: type === '1' }"
          @click="
            type = '1';
            load();
          "
        >
          <Shapes :size="15" />
          趣味测评
        </button>
        <button
          :class="{ selected: type === '0' }"
          @click="
            type = '0';
            load();
          "
        >
          <ClipboardList :size="15" />
          知识问答
        </button>
      </div>
      <form
        class="search"
        @submit.prevent="load()"
      >
        <Search :size="17" />
        <input
          v-model="search"
          maxlength="128"
          aria-label="搜索应用"
          placeholder="搜索你感兴趣的应用…"
        />
        <button type="submit">搜索</button>
      </form>
    </div>
    <p
      v-if="error"
      role="alert"
      class="inline-error"
    >
      {{ error }}
      <button @click="load()">重新加载</button>
    </p>
    <div
      v-if="busy"
      class="empty"
    >
      正在发现更多可能…
    </div>
    <div
      v-else-if="!error && !records.length"
      class="empty panel"
    >
      <Shapes :size="40" />
      <h3>{{ mine ? "你的第一个应用，正在等你" : "还没有找到应用" }}</h3>
      <p>
        {{
          mine
            ? "创建应用、添加题目和评分规则，审核通过后就能分享。"
            : "应用审核通过后会出现在这里，也可以试试其他关键词。"
        }}
      </p>
      <RouterLink
        to="/apps/new"
        class="button primary"
      >
        <Plus :size="16" />
        创建应用
      </RouterLink>
    </div>
    <div
      v-else
      class="app-grid"
    >
      <article
        v-for="(app, i) in records"
        :key="app.id"
        class="app-card"
      >
        <RouterLink
          :to="`/apps/${app.id}`"
          class="card-cover"
          :class="tones[i % 4]"
        >
          <img
            v-if="app.appIcon"
            :src="app.appIcon"
            alt=""
            @error="($event.target as HTMLImageElement).style.display = 'none'"
          />
          <Shapes
            v-else-if="app.appType === 1"
            :size="55"
            :stroke-width="1.2"
          />
          <ClipboardList
            v-else
            :size="55"
            :stroke-width="1.2"
          />
          <span class="cover-tag">{{ app.appType === 1 ? "探索自我" : "挑战知识" }}</span>
          <ArrowUpRight
            class="cover-arrow"
            :size="21"
          />
        </RouterLink>
        <div class="card-body">
          <div class="card-meta">
            <span class="pill">{{ app.appType === 1 ? "趣味测评" : "知识问答" }}</span>
            <span
              v-if="mine"
              class="status"
              :class="`status-${app.reviewStatus}`"
            >
              {{ reviewNames[app.reviewStatus] }}
            </span>
            <span
              v-else
              class="muted"
            >
              {{
                app.scoringStrategy === 1
                  ? app.appType === 1
                    ? "AI 测评"
                    : "AI 得分 · 暂未支持"
                  : "自定义评分"
              }}
            </span>
          </div>
          <h3>
            <RouterLink :to="`/apps/${app.id}`">{{ app.appName }}</RouterLink>
          </h3>
          <p>{{ app.appDesc || "一个有趣的应用，等待你的发现。" }}</p>
          <div class="card-bottom">
            <RouterLink
              :to="`/apps/${app.id}`"
              class="card-cta"
            >
              查看应用
              <ArrowRight :size="16" />
            </RouterLink>
            <div class="inline-actions">
              <RouterLink
                v-if="mine"
                :to="`/apps/${app.id}/edit`"
                class="icon-button"
                aria-label="编辑应用"
              >
                <Pencil :size="15" />
              </RouterLink>
              <button
                v-if="app.reviewStatus === 1"
                class="icon-button"
                @click="share(app)"
                aria-label="分享应用"
              >
                <Share2 :size="15" />
              </button>
            </div>
          </div>
        </div>
      </article>
    </div>
    <Pagination
      v-if="total > 12"
      :current="current"
      :total="total"
      :size="12"
      @change="load"
    />
  </section>
  <div class="bottom-note">
    <Sparkles :size="18" />
    <span>你也有一个好问题？把它变成属于你的应用。</span>
    <RouterLink to="/apps/new">
      开始创作
      <ArrowUpRight :size="15" />
    </RouterLink>
  </div>
</template>
