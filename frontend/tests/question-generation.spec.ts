import { test, expect, type Page } from "@playwright/test";

async function createApp(page: Page, appType = 0) {
  const login = await page.request.post("/api/users/login", {
    data: { userAccount: "demo_user", userPassword: "User123456" },
  });
  expect(login.ok()).toBe(true);
  const response = await page.request.post("/api/apps", {
    data: {
      appName: appType === 0 ? "Java 基础知识 AI 联调" : "社交能量 AI 测评联调",
      appDesc:
        appType === 0
          ? "Java 基础概念入门问答，面向初学者。"
          : "通过日常社交情境，了解内向和外向的能量偏好。",
      appIcon: "",
      appType,
      scoringStrategy: 0,
    },
  });
  expect(response.ok()).toBe(true);
  return String((await response.json()).data.id);
}

async function openGenerator(page: Page, appId: string) {
  await page.goto(`/apps/${appId}/edit?tab=questions`);
  await page.getByRole("button", { name: "AI 生成题目", exact: true }).click();
  await page.getByLabel("题目数量", { exact: true }).fill("1");
  await page.getByLabel("每题选项数量", { exact: true }).fill("2");
}

const generatedItem = {
  title: "Java 中继承类使用哪个关键字？",
  options: [
    { key: "A", value: "extends" },
    { key: "B", value: "implements" },
  ],
};

test("生成预览、追加替换、取消、失败重试与保存", async ({ page }) => {
  const appId = await createApp(page);
  try {
    await page.request.post("/api/questions", {
      data: {
        appId,
        questionContent: [
          {
            title: "原有题目",
            options: [
              { key: "A", value: "原选项一", score: 1 },
              { key: "B", value: "原选项二", score: 0 },
            ],
          },
        ],
      },
    });
    let attempts = 0;
    const requests: unknown[] = [];
    await page.route("**/api/questions/ai/generate/sse", async (route) => {
      attempts++;
      requests.push(route.request().postDataJSON());
      if (attempts === 1) {
        await route.fulfill({
          status: 501,
          json: { code: 50100, data: null, message: "AI 生成题目错误" },
        });
      } else if (attempts === 2) {
        await route.fulfill({
          contentType: "text/event-stream",
          body: `data:${JSON.stringify({ ...generatedItem, options: [generatedItem.options[0], generatedItem.options[0]] })}\n\n`,
        });
      } else if (attempts === 3) {
        await new Promise((resolve) => setTimeout(resolve, 250));
        await route.fulfill({
          contentType: "text/event-stream",
          body: `data:${JSON.stringify(generatedItem)}\n\n`,
        });
      } else {
        const firstEvent = `data:${JSON.stringify(generatedItem)}\n\n`;
        const secondEvent = `data:${JSON.stringify({ ...generatedItem, title: "第二道题" })}\n\n`;
        await route.fulfill({
          contentType: "text/event-stream",
          body: firstEvent + secondEvent,
        });
      }
    });
    await openGenerator(page, appId);
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await expect(page.getByRole("alert")).toContainText("AI 生成题目错误");
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await expect(page.getByRole("alert")).toContainText("重复的选项");
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await expect(page.getByRole("button", { name: "正在生成…", exact: true })).toBeDisabled();
    await expect(page.getByRole("region", { name: "生成题目预览" })).toContainText(
      generatedItem.title,
    );
    expect(requests[2]).toEqual({ appId, questionCount: 1, optionCount: 2 });
    const savedBeforeApply = await page.request.get(`/api/questions/by-app/${appId}`);
    expect((await savedBeforeApply.json()).data.questionContent).toHaveLength(1);
    await page.getByRole("button", { name: "取消", exact: true }).click();
    await expect(page.getByLabel("题目标题")).toHaveValue("原有题目");
    await openGenerator(page, appId);
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await page.getByRole("button", { name: "确认应用到草稿", exact: true }).click();
    await expect(page.getByLabel("题目标题")).toHaveCount(2);
    await expect(page.getByLabel("题目标题").nth(0)).toHaveValue("原有题目");
    await expect(page.getByLabel("题目2选项A分数")).toHaveValue("");
    await page.getByLabel("题目2选项A分数").fill("2");
    await page.getByLabel("题目2选项B分数").fill("0");
    await page.getByRole("button", { name: "保存题目", exact: true }).click();
    await expect(page.getByRole("status")).toContainText("题目已保存");
    await page.reload();
    await expect(page.getByLabel("题目标题")).toHaveCount(2);
    await expect(page.getByLabel("题目2选项A分数")).toHaveValue("2");
    await openGenerator(page, appId);
    await page.getByLabel("题目数量", { exact: true }).fill("2");
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await expect(page.getByText("生成完成，共收到 2 道题。", { exact: true })).toBeVisible();
    await page.getByLabel("应用方式").selectOption("replace");
    await expect(page.getByRole("dialog")).toContainText("未保存修改");
    await page.getByRole("button", { name: "确认应用到草稿", exact: true }).click();
    await expect(page.getByLabel("题目标题")).toHaveCount(2);
    await expect(page.getByLabel("题目标题").first()).toHaveValue(generatedItem.title);
    await expect(page.getByLabel("题目标题").nth(1)).toHaveValue("第二道题");
    await page.reload();
    await expect(page.getByLabel("题目标题")).toHaveCount(2);
  } finally {
    await page.request.delete(`/api/apps/${appId}`);
  }
});

test("题数上限与测评属性输入", async ({ page }) => {
  const appId = await createApp(page, 1);
  try {
    await page.route("**/api/questions/ai/generate/sse", async (route) => {
      await route.fulfill({
        contentType: "text/event-stream",
        body: `data:${JSON.stringify(generatedItem)}\n\n`,
      });
    });
    await openGenerator(page, appId);
    await page.getByLabel("题目数量", { exact: true }).fill("21");
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    expect(
      await page
        .getByLabel("题目数量", { exact: true })
        .evaluate((input: HTMLInputElement) => input.validity.rangeOverflow),
    ).toBe(true);
    await page.getByLabel("题目数量", { exact: true }).fill("1");
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await page.getByRole("button", { name: "确认应用到草稿", exact: true }).click();
    await expect(page.getByLabel("题目1选项A属性")).toHaveValue("");
    await page.getByLabel("题目1选项A属性").fill("I");
    await page.getByLabel("题目1选项B属性").fill("E");
    await page.getByRole("button", { name: "保存题目", exact: true }).click();
    await expect(page.getByRole("status")).toContainText("题目已保存");
    await page.reload();
    await expect(page.getByLabel("题目1选项A属性")).toHaveValue("I");
    const savedResponse = await page.request.get(`/api/questions/by-app/${appId}`);
    const savedQuestion = (await savedResponse.json()).data;
    const fullQuestionSet = Array.from({ length: 100 }, (_, index) => ({
      title: `已有测评题 ${index + 1}`,
      options: [
        { key: "A", value: "独处", prop: "I" },
        { key: "B", value: "社交", prop: "E" },
      ],
    }));
    const updateResponse = await page.request.put(`/api/questions/${savedQuestion.id}`, {
      data: { appId, questionContent: fullQuestionSet },
    });
    expect(updateResponse.ok()).toBe(true);
    await page.setViewportSize({ width: 390, height: 844 });
    await openGenerator(page, appId);
    await page.getByRole("button", { name: "开始生成", exact: true }).click();
    await expect(page.getByRole("alert")).toContainText("追加后超过 100 道题");
    await expect(page.getByRole("button", { name: "确认应用到草稿" })).toBeDisabled();
    await page.getByLabel("应用方式").selectOption("replace");
    await expect(page.getByRole("button", { name: "确认应用到草稿" })).toBeEnabled();
    await expect(page.getByRole("dialog")).toBeVisible();
    expect(
      await page.getByRole("dialog").evaluate((dialog) => dialog.scrollWidth <= dialog.clientWidth),
    ).toBe(true);
  } finally {
    await page.request.delete(`/api/apps/${appId}`);
  }
});

for (const appType of [0, 1]) {
  test(`真实 AI 生成与保存（${appType === 0 ? "得分类" : "测评类"}）`, async ({ page }) => {
    test.skip(process.env.RUN_LIVE_AI !== "true", "显式启用后调用实际 AI 服务");
    test.setTimeout(240000);
    const appId = await createApp(page, appType);
    try {
      await openGenerator(page, appId);
      const generationResponse = page.waitForResponse(
        (response) => response.url().endsWith("/api/questions/ai/generate/sse"),
        { timeout: 180000 },
      );
      await page.getByRole("button", { name: "开始生成", exact: true }).click();
      const response = await generationResponse;
      expect(response.ok()).toBe(true);
      expect(response.headers()["content-type"]).toContain("text/event-stream");
      await expect(page.getByText("生成完成，共收到 1 道题。", { exact: true })).toBeVisible({
        timeout: 180000,
      });
      const body = new TextDecoder("utf-8").decode(await response.body());
      const data = body
        .split(/\r?\n/)
        .filter((line) => line.startsWith("data:"))
        .map((line) => line.slice(5))
        .join("\n");
      const generatedQuestion = JSON.parse(data);
      await expect(page.getByRole("region", { name: "生成题目预览" })).toBeVisible();
      const beforeSave = await page.request.get(`/api/questions/by-app/${appId}`);
      expect((await beforeSave.json()).data).toBeNull();
      await page.screenshot({
        path: `test-results/live-ai-${appType}-preview.png`,
        fullPage: true,
      });
      await page.getByRole("button", { name: "确认应用到草稿", exact: true }).click();
      await expect(page.getByLabel("题目标题")).toHaveCount(1);
      if (appType === 0) {
        await page.getByLabel("题目1选项A分数").fill("1");
        await page.getByLabel("题目1选项B分数").fill("0");
      } else {
        await page.getByLabel("题目1选项A属性").fill("I");
        await page.getByLabel("题目1选项B属性").fill("E");
      }
      await page.getByRole("button", { name: "保存题目", exact: true }).click();
      await expect(page.getByRole("status")).toContainText("题目已保存");
      await page.reload();
      await expect(page.getByLabel("题目标题")).toHaveValue(generatedQuestion.title);
      await expect(
        page.getByLabel(appType === 0 ? "题目1选项A分数" : "题目1选项A属性"),
      ).toHaveValue(appType === 0 ? "1" : "I");
    } finally {
      await page.request.delete(`/api/apps/${appId}`);
    }
  });
}
