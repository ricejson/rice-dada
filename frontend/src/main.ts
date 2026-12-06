import { createApp } from "vue";
import { createRouter, createWebHistory } from "vue-router";
import App from "./App.vue";
import Home from "./views/Home.vue";
import Auth from "./views/Auth.vue";
import Detail from "./views/Detail.vue";
import Editor from "./views/Editor.vue";
import Records from "./views/Records.vue";
import Admin from "./views/Admin.vue";
import { state, restoreSession } from "./api";
import "./style.css";
const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/", component: Home },
    { path: "/login", component: Auth },
    { path: "/apps/new", component: Editor, meta: { auth: true } },
    { path: "/apps/:id/edit", component: Editor, meta: { auth: true } },
    { path: "/apps/:id", component: Detail },
    { path: "/records", component: Records, meta: { auth: true } },
    { path: "/admin", component: Admin, meta: { auth: true, admin: true } },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});
router.beforeEach((to) => {
  if (to.meta.auth && !state.user) return { path: "/login", query: { redirect: to.fullPath } };
  if (to.meta.admin && state.user?.userRole !== "admin") return "/";
});
await restoreSession();
createApp(App).use(router).mount("#app");
