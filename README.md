# 米饭答答 · rice-dada

一个可创建知识问答与趣味测评应用的全栈项目。已完成五个模块的基础 CRUD、权限控制与真实前后端联调；支持 AI 生成题目并预览、编辑和保存；AI 评分仍未实现，调用会明确返回 `50100`。

## 技术与目录

后端参考本地 `mianshi-backend` 的 Controller / Service / Impl / Mapper / DTO / Entity 分层、MyBatis-Plus、逻辑删除、统一响应与异常处理。使用 Spring Boot 3.5.6、Java 17+、MyBatis-Plus 3.5.7、Springdoc OpenAPI / Swagger UI。登录使用服务端 Session，密码使用 BCrypt，不依赖 Redis。

前端使用 Vue 3、TypeScript、Vite、Vue Router，包含响应式页面、结构化题目编辑器与管理后台。

```text
backend/
  src/main/java/com/rice/dada/
    common/        # BaseResponse
    config/        # ORM、Swagger、同源校验、本地初始化
    controller/    # 用户、应用、题目、评分规则、回答
    exception/     # 业务异常和全局处理
    mapper/        # MyBatis-Plus Mapper
    model/         # 请求 DTO、数据库实体
    service/       # 服务接口；impl/ 包含权限、审核和评分实现
  src/main/resources/
    application.yml
    application-local.yml  # 默认：H2 文件数据库
    application-mysql.yml  # MySQL
    schema.sql             # H2 本地初始化
  src/test/                # 真实数据库与 MockMvc 集成测试
  mvnw / mvnw.cmd          # 自动下载 Maven，无需预装
frontend/
  src/views/               # 发现、登录注册、详情答题、编辑、记录、后台
  src/api.ts               # API、登录状态与错误处理
  tests/                   # Playwright 浏览器联调
  nginx.conf               # SPA 路由与 /api 同源代理
sql/01-init.sql             # MySQL 建库及五张表，支持重复执行
.env.example
.gitignore
docker-compose.yml         # MySQL + 后端 + 前端
```

## 本地启动（不需要 Docker）

需要 JDK 17+、Node.js 22.12+；也支持 Node.js 20.19+。第一次运行会下载 Maven 和 npm 依赖。

终端一：

```bash
cd backend
./mvnw spring-boot:run
# Windows: mvnw.cmd spring-boot:run
```

终端二：

```bash
cd frontend
npm ci
npm run dev
```

- 前端：<http://127.0.0.1:5173>
- Swagger：<http://127.0.0.1:8101/api/swagger-ui.html>
- OpenAPI：<http://127.0.0.1:8101/api/v3/api-docs>
- 健康检查：<http://127.0.0.1:8101/api/health>

前端 `/api` 请求通过 Vite 代理到后端，Cookie 随请求发送。请始终使用同一个主机名（例如全用 `127.0.0.1`），不要混用 `localhost`。Swagger 中先调用登录接口，再测试其他接口。

默认 `local` 模式使用 `backend/data/` 下的 H2 文件数据库，重启保留数据，启动自动建表。仅本地模式初始化以下账号和三个示例应用：

| 角色                      | 账号        | 密码          |
| ------------------------- | ----------- | ------------- |
| 管理员                    | `admin`     | `Admin123456` |
| 普通用户 / 示例应用创建者 | `demo_user` | `User123456`  |

管理员默认值可通过 `ADMIN_ACCOUNT`、`ADMIN_PASSWORD` 覆盖。示例数据仅首次初始化；删除的示例应用不会在重启后重新出现。

### 从数据库工具连接本地 H2

默认本地数据库使用 H2 自动混合模式，支持后端和数据库工具同时连接同一个文件，不需要手动启动 `localhost:9092`。DataGrip / IDEA 中选择 H2 数据源，直接编辑完整 JDBC URL，避免使用 `jdbc:h2:tcp://...`：

```text
jdbc:h2:file:/你的项目绝对路径/backend/data/rice-dada;MODE=MySQL;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=USER;AUTO_SERVER=TRUE;IFEXISTS=TRUE
```

用户名为 `sa`，密码留空，驱动版本使用 `2.3.232`。后端与数据库工具的连接地址都需要带 `AUTO_SERVER=TRUE`，其他连接参数也保持一致。若之前已用不带该参数的地址连接，请先停止后端并断开数据库工具的旧连接，再使用新地址连接；之后可以同时使用。`IFEXISTS=TRUE` 可以防止路径填错时意外创建一个空数据库。自动化测试使用独立的 H2 内存数据库，不影响该文件。

## 功能与权限

| 模块     | 已实现                                                                                                                   |
| -------- | ------------------------------------------------------------------------------------------------------------------------ |
| 用户     | 注册、登录、注销、当前用户；管理员新增、分页搜索、编辑角色/资料、封禁、删除用户                                          |
| 应用     | 创建、详情、分页搜索/类型筛选、我的应用、编辑、删除、复制分享链接；管理员审核通过/拒绝及审核意见                         |
| 题目     | 每个应用一套题目；结构化编辑标题、选项、分数/属性；AI 生成及预览、追加或替换草稿；创建、查看、编辑、删除；管理员全局管理 |
| 评分规则 | 按应用配置得分阈值或测评属性集合；创建、查看、编辑、删除；管理员全局管理                                                 |
| 回答     | 提交答案并计算自定义结果、我的记录、结果详情；管理员查看全部记录及删除                                                   |

审核通过的应用才能公开展示与作答。创建者和管理员可编辑应用、题目、规则；相关修改会重新进入待审核状态。分享链接直接打开应用详情，作答需要登录。

后端独立校验管理员角色、资源归属和答题记录访问权限；注册请求不能指定管理员身份。用户被封禁或删除后，旧会话在下一次请求时失效。禁止删除当前管理员账号，禁止移除最后一名管理员。

题目公开接口隐藏选项的分数与属性；完整题目与评分规则仅创建者和管理员可管理。答题结果由服务端计算，客户端不能指定分数或结果。删除应用会逻辑删除关联题目、规则，但保留历史答题结果快照；修改评分规则不会改变已有答题结果。

### 自定义评分约定

- 得分类：累加每道题所选选项的 `score`；在所有不高于总分的阈值中选最高者。建议配置一条 `0` 分兜底结果。没有匹配规则时返回明确错误，不保存无结果的答题记录。
- 测评类：统计所选选项的 `prop` 次数，对每条结果的 `resultProp` 集合求匹配次数之和，最高者命中；同分时按规则 ID 升序选第一条。例如可配置 MBTI 的 16 种属性组合。
- 一套题最多 100 题，每题 2–26 个选项；选项 key 不可重复；得分必须在 0–10000 范围内，测评选项必须配置属性。
- 每个应用最多 100 条评分规则；同一应用不能重复配置得分阈值或属性组合。属性集合序列化 JSON 最多 128 字符，题目 JSON 的 UTF-8 大小最多 65535 字节，对齐数据库字段容量。
- 已配置题目/规则的应用不能直接更改类型，需先删除配置，避免得分题与测评规则混用。
- AI 策略可保存，界面明确标记暂未实现；AI 应用的作答接口返回 HTTP 501，不会伪造结果。

### API 约定

统一成功响应：`{"code":0,"data":...,"message":"ok"}`。错误使用相应 HTTP 状态及业务码：`40000` 参数、`40100` 未登录、`40300` 无权限、`40400` 不存在、`40900` 冲突、`50100` 未实现。ID 以字符串返回，避免 JavaScript 大整数精度问题。

列表参数：`current`（从 1 开始）、`pageSize`（最多 100），返回 `records / total / current / size`。列表按 ID 倒序。所有路径以 `/api` 为前缀。

| 路径                                               | 方法与用途                                                           |
| -------------------------------------------------- | -------------------------------------------------------------------- |
| `/users/register`, `/users/login`, `/users/logout` | POST 注册 / 登录 / 退出                                              |
| `/users/me`                                        | GET 当前用户                                                         |
| `/users`                                           | GET 管理员用户列表，POST 管理员新增                                  |
| `/users/{id}`                                      | PUT 管理员编辑，DELETE 管理员删除                                    |
| `/apps`                                            | GET 应用列表，POST 创建；支持 `search`、`appType`、`mine`、`manage`  |
| `/apps/{id}`                                       | GET 详情，PUT 编辑，DELETE 删除                                      |
| `/apps/{id}/review`                                | POST 管理员审核，`reviewStatus=1/2`                                  |
| `/questions/by-app/{appId}`                        | GET 应用题目                                                         |
| `/questions`                                       | POST 创建题目，GET 管理员题目列表                                    |
| `/questions/{id}`                                  | PUT 编辑，DELETE 删除                                                |
| `/questions/ai/generate`                           | POST，根据应用信息生成题目，不直接保存                               |
| `/questions/ai/generate/sse`                       | POST，Server-Sent Events 逐题生成                                   |
| `/scoring-results/by-app/{appId}`                  | GET 创建者/管理员评分规则                                            |
| `/scoring-results`                                 | POST 创建，GET 管理员规则列表                                        |
| `/scoring-results/{id}`                            | PUT 编辑，DELETE 删除                                                |
| `/answers`                                         | POST 作答，GET 我的记录；管理员可传 `manage=true`，可按 `appId` 筛选 |
| `/answers/{id}`                                    | GET 自己的或管理员可见的记录，DELETE 管理员删除                      |

请求中的 `questionContent`、`resultProp`、`choices` 使用 JSON 数组；存入数据库时序列化为 JSON 字符串。题目详情返回结构化 `questionContent`，答题及规则实体的 JSON 字段按字符串返回。字段约束、完整请求结构可直接查 Swagger。

## AI 生成题目

先保存应用名称、描述及类型，在编辑应用的「题目管理」中点击「AI 生成题目」。每次可生成 1–20 道题、每题 2–26 个选项；前端调用 `POST /api/questions/ai/generate/sse`，发送 `appId`、`questionCount`、`optionCount`，读取 SSE `data:` 事件并逐题预览。

生成后先预览，确认再追加或替换当前草稿。取消、请求失败或返回格式异常时保留原题目。追加后的应用题数不能超过 100。生成和应用草稿不会直接写数据库，点击「保存题目」才会调用原有创建/更新接口。

当前生成接口提供题目与选项文案，不提供评分配置：得分类需要补充每个选项的分数，测评类需要补充属性。生成中的按钮会禁用，避免重复请求；服务报错时显示后端消息，可手动重试。

服务端需要配置智谱 AI 凭据；前端不接触密钥。默认浏览器测试模拟 AI 响应验证失败、重试、预览、追加、替换及保存流程；实际模型联调需显式启用：

```bash
cd frontend
RUN_LIVE_AI=true npm run test:e2e -- tests/question-generation.spec.ts --grep '真实 AI'
```

该命令会真实调用 AI 服务；覆盖得分类与测评类的生成、补充评分信息、保存和刷新读取。启动前后端并准备本地示例账号后运行。

## 使用 MySQL

创建表结构（脚本中的数据库名为 `rice_dada`）：

```bash
mysql -h 127.0.0.1 -P 3306 -u root -p < sql/01-init.sql
```

然后启动后端：

```bash
cd backend
SPRING_PROFILES_ACTIVE=mysql \
DB_USERNAME=rice \
DB_PASSWORD='你的数据库密码' \
ADMIN_ACCOUNT=admin \
ADMIN_PASSWORD='你的管理员密码（至少8位）' \
./mvnw spring-boot:run
```

使用自行创建且拥有 `rice_dada` 权限的数据库账号。地址可通过 `DB_URL` 覆盖，默认 `jdbc:mysql://localhost:3306/rice_dada?...`。MySQL 模式不初始化示例数据；仅在没有管理员时用环境变量创建初始管理员，不会在每次启动重置已有密码。密码为 8–72 字符且 UTF-8 长度不得超过 72 字节。

## Docker Compose 配置

已提供配置，开发与验证过程中未启动 Docker。

```bash
cp .env.example .env
# 修改 .env 中的管理员及数据库密码后，可自行启动：
docker compose up --build -d
```

启动后前端端口为 `8080`，后端 `8101`，MySQL `3306`；均可在 `.env` 调整。数据库使用持久化卷 `mysql_data`；SQL 仅在空数据卷首次启动时自动执行。Nginx 提供 SPA 路由和同源 `/api` 代理。

Session 保存在单个后端进程中，重启后需要重新登录；当前基础版本不包含多实例会话共享。外部 HTTPS 部署时设置 `COOKIE_SECURE=true`。写请求校验同源 Origin，不配置跨站凭证访问。

## 验证

```bash
# 后端：H2 内存数据库，独立于本地业务数据
cd backend
./mvnw test

# 前端：类型检查与生产构建
cd ../frontend
npm ci
npm run build

# 先启动前后端，再运行真实浏览器联调（需要 Google Chrome）
npm run test:e2e

# 只校验 Compose，不启动任何容器
cd ..
docker compose --env-file .env.example config --quiet
```

已验证：H2 和隔离的原生 MySQL 8.0.42 下的后端集成测试、MySQL SQL 重复执行、前端生产构建、Playwright 浏览器业务流程、390px 手机端布局及 SPA 刷新、Compose 配置校验。Compose 使用的 MySQL 8.4 镜像及容器构建/运行未实测。

浏览器测试覆盖注册、登录、应用创建/编辑/删除、题目和规则配置、管理员审核、答题结果与快照保留、管理员用户增删改；截图及失败追踪输出在忽略的 `frontend/test-results/`。浏览器测试使用本地初始化账号，测试数据使用独立的时间戳账号与名称。

## 代码格式与 Git 忽略规则

项目统一使用空格缩进：Java、XML、SQL 为 4 个空格，前端和 YAML 为 2 个空格；编辑器规则见 `.editorconfig`。

后端使用 Eclipse Formatter Maven 插件（规则见 `backend/eclipse-formatter.xml`），前端使用固定版本 Prettier。Vue 模板按标签和属性展开，避免标签首尾混在一起。格式化及检查命令：

```bash
# 后端：应用格式 / 仅检查格式
cd backend
./mvnw formatter:format
./mvnw formatter:validate

# 前端：应用格式 / 仅检查格式
cd ../frontend
npm run format
npm run format:check
```

后端构建的 `validate` 阶段自动检查 Java 格式，不通过时先执行 `formatter:format`。

`.gitignore` 已覆盖 IDE 配置、编译产物、依赖目录、本地数据库、日志、缓存、测试截图/报告、环境变量及私有配置。源码、测试、SQL 初始化脚本、Maven Wrapper 脚本与配置、npm 锁文件、`.env.example` 和格式化规则需要提交。`application-private.*` 可用于存放本地覆盖配置，使用时额外激活 `private` profile。

### 后端编码约定

- DTO 按业务模块拆分为独立的普通 Java 类，使用 Lombok `@Data`、标准 getter/setter 和字段校验，不使用 `record`。
- 服务采用 `Service` 接口与 `service/impl/*ServiceImpl` 实现，通过 `@Resource` 注入；成员变量使用完整类型含义，例如 `answerService`、`userService`、`userAnswerMapper`。
- Controller 先获取当前用户、调用业务方法并赋给明确类型的局部变量，再用 `ResultUtils.success(result)` 返回；不在响应包装中嵌套业务调用。
- 当前基础 CRUD 按需求不使用显式行锁、`lock` 方法或业务事务注解，保留权限校验、逻辑删除和数据库唯一约束。
