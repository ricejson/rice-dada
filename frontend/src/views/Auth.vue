<script setup lang="ts">
import { ref, reactive } from "vue";
import { useRoute, useRouter } from "vue-router";
import { Sprout, ArrowRight, ShieldCheck } from "lucide-vue-next";
import { api, state, notify } from "../api";
import type { User } from "../types";
const router = useRouter(),
  route = useRoute(),
  register = ref(false),
  busy = ref(false),
  error = ref("");
const form = reactive({ userAccount: "", userPassword: "", checkPassword: "" });
async function submit() {
  busy.value = true;
  error.value = "";
  try {
    if (register.value) {
      await api("/users/register", "POST", form);
      register.value = false;
      form.userPassword = "";
      form.checkPassword = "";
      notify("注册成功，请登录");
    } else {
      state.user = await api<User>("/users/login", "POST", form);
      const redirect = String(route.query.redirect || "/");
      await router.push(redirect.startsWith("/") && !redirect.startsWith("//") ? redirect : "/");
      notify("欢迎回来");
    }
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <div class="auth-layout">
    <section class="auth-story">
      <span class="eyebrow">A LITTLE CURIOSITY, A LOT TO DISCOVER</span>
      <h1>
        每一次回答，
        <br />
        都更了解自己一点
        <span>。</span>
      </h1>
      <p>
        创建属于你的测试，分享有趣的问题。
        <br />
        让好奇心，成为探索的开始。
      </p>
      <div class="auth-art">
        <Sprout
          :size="100"
          :stroke-width="1.2"
        />
        <span>保持好奇，自在探索</span>
      </div>
    </section>
    <section class="panel auth-panel">
      <span class="eyebrow">WELCOME TO RICE DADA</span>
      <h2>{{ register ? "创建新账号" : "欢迎回来" }}</h2>
      <p class="muted">
        {{ register ? "开启你的答题与创作之旅" : "登录，继续你的发现之旅" }}
      </p>
      <form
        @submit.prevent="submit"
        class="form-stack"
      >
        <label>
          账号
          <input
            v-model="form.userAccount"
            required
            minlength="4"
            maxlength="32"
            pattern="[a-zA-Z0-9_]{4,32}"
            autocomplete="username"
            placeholder="4–32 位字母、数字或下划线"
          />
        </label>
        <label>
          密码
          <input
            v-model="form.userPassword"
            type="password"
            required
            minlength="8"
            maxlength="72"
            :autocomplete="register ? 'new-password' : 'current-password'"
            placeholder="至少 8 位字符"
          />
        </label>
        <label v-if="register">
          确认密码
          <input
            v-model="form.checkPassword"
            type="password"
            required
            minlength="8"
            maxlength="72"
            autocomplete="new-password"
            placeholder="再次输入密码"
          />
        </label>
        <p
          v-if="error"
          role="alert"
          class="inline-error"
        >
          {{ error }}
        </p>
        <button
          class="primary full"
          :disabled="busy"
        >
          {{ busy ? "请稍候…" : register ? "注册账号" : "登录" }}
          <ArrowRight :size="17" />
        </button>
      </form>
      <p class="auth-switch">
        {{ register ? "已有账号？" : "还没有账号？" }}
        <button
          class="text-button"
          @click="
            register = !register;
            error = '';
          "
        >
          {{ register ? "立即登录" : "免费注册" }}
        </button>
      </p>
      <p class="subtle">
        <ShieldCheck :size="14" />
        你的回答记录仅自己与管理员可见
      </p>
    </section>
  </div>
</template>
