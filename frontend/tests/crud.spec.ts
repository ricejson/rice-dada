import { test, expect, type Page } from "@playwright/test";

async function login(page: Page, account: string, password: string) {
  await page.goto("/login");
  await page.getByLabel("账号", { exact: true }).fill(account);
  await page.getByLabel("密码", { exact: true }).fill(password);
  await page.getByRole("button", { name: "登录", exact: true }).click();
  await expect(page).toHaveURL("/");
}

test("注册、应用配置、审核、作答、结果快照、管理员 CRUD", async ({ page, browser, baseURL }) => {
  const suffix = Date.now().toString(),
    account = "e2e_" + suffix,
    name = "联调应用 " + suffix;
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await page.goto("/login");
  await page.getByRole("button", { name: "免费注册" }).click();
  await page.getByLabel("账号", { exact: true }).fill(account);
  await page.getByLabel("密码", { exact: true }).fill("Password123");
  await page.getByLabel("确认密码").fill("Password123");
  await page.getByRole("button", { name: "注册账号", exact: true }).click();
  await expect(page.getByRole("heading", { name: "欢迎回来" })).toBeVisible();
  await page.getByLabel("密码", { exact: true }).fill("Password123");
  await page.getByRole("button", { name: "登录", exact: true }).click();
  await expect(page).toHaveURL("/");
  await page.locator(".nav-actions").getByRole("link", { name: "创建应用" }).click();
  await page.getByLabel("应用名称").fill(name);
  await page.getByLabel("应用描述").fill("真实前后端联调测试");
  await page.getByRole("button", { name: "保存应用", exact: true }).click();
  await expect(page).toHaveURL(/\/apps\/\d+\/edit/);
  const id = page.url().match(/\/apps\/(\d+)/)![1];
  await page.getByRole("button", { name: /题目管理/ }).click();
  await page.getByRole("button", { name: "添加一道题目" }).click();
  await page.getByLabel("题目标题").fill("1 + 1 等于几？");
  await page.getByLabel("题目1选项A内容", { exact: true }).fill("2");
  await page.getByLabel("题目1选项A分数", { exact: true }).fill("2");
  await page.getByLabel("题目1选项B内容", { exact: true }).fill("3");
  await page.getByRole("button", { name: "保存题目", exact: true }).click();
  await expect(page.getByRole("status")).toContainText("题目已保存");
  await page.getByRole("button", { name: /评分规则/ }).click();
  for (const [title, score] of [
    ["继续探索", 0],
    ["全部答对", 2],
  ] as const) {
    await page.getByRole("button", { name: "添加规则" }).click();
    await page.getByLabel("结果名称", { exact: true }).fill(title);
    await page.getByLabel("结果描述", { exact: true }).fill("已经保存的结果快照");
    await page.getByLabel("最低分数（含）").fill(String(score));
    await page.getByRole("button", { name: "保存规则", exact: true }).click();
    await expect(page.getByRole("dialog")).not.toBeVisible();
  }
  await page.screenshot({ path: "test-results/editor.png", fullPage: true });
  const adminContext = await browser.newContext({
    baseURL,
  });
  const admin = await adminContext.newPage();
  await login(admin, "admin", "Admin123456");
  await admin.getByRole("link", { name: "管理后台", exact: true }).click();
  await admin.getByRole("textbox", { name: "管理列表搜索" }).fill(name);
  await admin.getByRole("button", { name: "搜索", exact: true }).click();
  const row = admin.getByRole("row").filter({ hasText: name });
  await row.getByRole("button", { name: "审核", exact: true }).click();
  await admin.getByLabel("审核意见").fill("联调通过");
  await admin.getByRole("button", { name: "提交审核结果" }).click();
  await expect(row).toContainText("已通过");
  await page.goto("/apps/" + id);
  await page.getByRole("button", { name: "开始答题", exact: true }).click();
  await page.getByRole("radio").first().check();
  await page.getByRole("button", { name: "提交答案，查看结果" }).click();
  await expect(page.getByRole("heading", { name: "全部答对", exact: true })).toBeVisible();
  await expect(page.locator(".score")).toContainText("2");
  await page.getByRole("link", { name: "查看答题记录", exact: true }).click();
  await page.getByRole("button", { name: "查看详情" }).first().click();
  await expect(page.getByRole("dialog")).toContainText("已经保存的结果快照");
  await page.getByRole("button", { name: "关闭弹窗" }).click();
  // Editing rules resets review but must preserve previously saved results.
  await page.goto(`/apps/${id}/edit?tab=rules`);
  const ruleRow = page.locator(".rule-row").filter({ hasText: "全部答对" });
  await ruleRow.getByRole("button", { name: "编辑", exact: true }).click();
  await page.getByLabel("结果名称", { exact: true }).fill("修改后的结果");
  await page.getByRole("button", { name: "保存规则", exact: true }).click();
  await expect(page.getByRole("dialog")).not.toBeVisible();
  await expect(page.locator(".sidebar-tip")).toContainText("待审核");
  await page.goto("/records");
  await expect(page.getByRole("table")).toContainText("全部答对");
  await admin.getByRole("button", { name: "答题记录", exact: true }).click();
  await admin
    .getByRole("row")
    .filter({ hasText: "全部答对" })
    .first()
    .getByRole("button", { name: "查看详情" })
    .click();
  await expect(admin.getByRole("dialog")).toContainText("已经保存的结果快照");
  await admin.getByRole("button", { name: "关闭弹窗" }).click();
  await admin.getByRole("button", { name: "应用审核", exact: true }).click();
  await admin.getByRole("textbox", { name: "管理列表搜索" }).fill(name);
  await admin.getByRole("button", { name: "搜索", exact: true }).click();
  // Delete via the admin UI, verify historical answer survives.
  await row.getByRole("button", { name: "删除", exact: true }).click();
  await admin.getByRole("button", { name: "确认删除", exact: true }).click();
  await expect(admin.getByText("暂无数据", { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByRole("table")).toContainText("全部答对");
  // Admin user create/edit/delete through forms.
  await admin.getByRole("button", { name: "用户管理", exact: true }).click();
  await admin.getByRole("button", { name: "新增用户" }).click();
  const managed = "managed_" + suffix;
  await admin.getByLabel("账号", { exact: true }).fill(managed);
  await admin.getByLabel("初始密码").fill("Password123");
  await admin.getByLabel("用户昵称").fill("联调用户");
  await admin.getByRole("button", { name: "保存用户" }).click();
  await expect(admin.getByRole("dialog")).not.toBeVisible();
  await admin.getByRole("textbox", { name: "管理列表搜索" }).fill(managed);
  await admin.getByRole("button", { name: "搜索", exact: true }).click();
  const userRow = admin.getByRole("row").filter({ hasText: managed });
  await userRow.getByRole("button", { name: "编辑", exact: true }).click();
  await admin.getByLabel("用户昵称").fill("更新后的用户");
  await admin.getByRole("button", { name: "保存用户" }).click();
  await expect(userRow).toContainText("更新后的用户");
  await userRow.getByRole("button", { name: "删除", exact: true }).click();
  await admin.getByRole("button", { name: "确认删除", exact: true }).click();
  await expect(admin.getByText("暂无数据", { exact: true })).toBeVisible();
  expect(errors).toEqual([]);
  await adminContext.close();
});

test("移动端首页、分享入口与 SPA 详情路由", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/");
  await expect(page.getByRole("heading", { name: "让好奇心，找到答案。" })).toBeVisible();
  await expect(page.locator(".app-card")).toHaveCount(3);
  await expect(
    page.locator(".app-card").first().getByRole("button", { name: "分享应用" }),
  ).toBeVisible();
  await page.screenshot({
    path: "test-results/mobile-home.png",
    fullPage: true,
  });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.locator(".app-card").first().getByRole("link", { name: "查看应用" }).click();
  await page.reload();
  await expect(page.getByRole("button", { name: "登录后开始答题" })).toBeVisible();
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto("/");
  await page.screenshot({
    path: "test-results/desktop-home.png",
    fullPage: true,
  });
});

test("创建者可以编辑和删除自己的应用", async ({ page }) => {
  await login(page, "demo_user", "User123456");
  await page.goto("/apps/new");
  const name = "创建者删除测试 " + Date.now();
  await page.getByLabel("应用名称").fill(name);
  await page.getByRole("button", { name: "保存应用", exact: true }).click();
  await expect(page).toHaveURL(/\/apps\/\d+\/edit/);
  await expect(page.getByLabel("应用名称")).toHaveValue(name);
  await page.getByLabel("应用名称").fill(name + " 已编辑");
  await page.getByRole("button", { name: "保存应用", exact: true }).click();
  await expect(page.getByRole("status")).toContainText("应用已保存");
  await page.reload();
  await expect(page.getByLabel("应用名称")).toHaveValue(name + " 已编辑");
  await page.getByRole("button", { name: "删除应用", exact: true }).click();
  await page.getByRole("button", { name: "确认删除应用", exact: true }).click();
  await expect(page).toHaveURL("/?mine=true");
  await expect(page.locator(".app-card").filter({ hasText: name })).toHaveCount(0);
});
