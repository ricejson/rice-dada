<script setup lang="ts">
import { computed } from "vue";
import { useRouter, useRoute } from "vue-router";
import {
  Sprout,
  Grid2X2,
  BookOpen,
  ShieldCheck,
  Plus,
  LogOut,
  ArrowUpRight,
} from "lucide-vue-next";
import { state, api, notify, failure } from "./api";
const router = useRouter(),
  route = useRoute();
const initial = computed(() =>
  (state.user?.userName || state.user?.userAccount || "米").slice(0, 1),
);
async function logout() {
  try {
    await api("/users/logout", "POST");
    state.user = null;
    notify("已退出登录");
    router.push("/");
  } catch (e) {
    failure(e);
  }
}
</script>
<template>
  <header class="site-header">
    <div class="nav-wrap">
      <RouterLink
        to="/"
        class="brand"
      >
        <span class="brand-icon"><Sprout :size="24" /></span>
        米饭答答
        <span class="brand-dot">.</span>
      </RouterLink>
      <nav aria-label="主导航">
        <RouterLink
          to="/"
          :class="{ active: route.path === '/' && !route.query.mine }"
        >
          <Grid2X2 :size="16" />
          发现应用
        </RouterLink>
        <RouterLink
          v-if="state.user"
          to="/?mine=true"
          :class="{ active: !!route.query.mine }"
        >
          我的应用
        </RouterLink>
        <RouterLink
          v-if="state.user"
          to="/records"
        >
          <BookOpen :size="16" />
          答题记录
        </RouterLink>
        <RouterLink
          v-if="state.user?.userRole === 'admin'"
          to="/admin"
        >
          <ShieldCheck :size="16" />
          管理后台
        </RouterLink>
      </nav>
      <div class="nav-actions">
        <RouterLink
          to="/apps/new"
          class="button small primary"
        >
          <Plus :size="16" />
          创建应用
        </RouterLink>
        <template v-if="state.user">
          <span
            class="avatar"
            :title="state.user.userName"
          >
            {{ initial }}
          </span>
          <button
            class="icon-button"
            @click="logout"
            aria-label="退出登录"
          >
            <LogOut :size="18" />
          </button>
        </template>
        <RouterLink
          v-else
          to="/login"
          class="login-link"
        >
          登录 / 注册
          <ArrowUpRight :size="15" />
        </RouterLink>
      </div>
    </div>
  </header>
  <main class="page"><RouterView :key="route.path" /></main>
  <footer class="site-footer">
    <span class="brand">
      <Sprout :size="18" />
      米饭答答
    </span>
    <span>用好问题，发现更多可能。</span>
    <a
      href="/api/swagger-ui.html"
      target="_blank"
      rel="noopener"
    >
      API 文档 ↗
    </a>
  </footer>
  <div
    v-if="state.notice"
    class="toast"
    :class="{ error: state.error }"
    role="status"
  >
    {{ state.notice }}
    <button
      @click="state.notice = ''"
      aria-label="关闭提示"
    >
      ×
    </button>
  </div>
</template>
