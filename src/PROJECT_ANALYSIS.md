# blockchain-forum 项目接手分析

> 核对时间：2026-12-17（Asia/Shanghai）
> 适用对象：准备接手继续开发、调试、验收或二次改版的 Agent / 开发者
> 依据：本文档基于当前工作区源码、MySQL `forum_demo` 实际表结构/行数、正在运行的四项服务以及最新前端构建产物重新核对。

## 0. 先读这一页（60 秒接手摘要）

- **项目是什么**：课程/校园团队场景的“轻量级链上论坛”。帖子、评论、板块、置顶、赞踩、投票全部存 Solidity 合约，由前端用 ethers.js 直读直写；MySQL 只负责账户、白名单、登录会话/随机数、私信、回复通知、举报和意见反馈。
- **四个组成部分**：
  1. `chain/`：Solidity `^0.8.24` + Hardhat 2.22，本地内存链 `http://127.0.0.1:8545`，chainId `31337`。
  2. `forum-server/`：Spring Boot `4.1.3` + JDK `25` + JdbcClient + web3j `4.12.3`，端口 `8080`。
  3. `forum-web/`：Vue `3.5` + Vite `8` + Vue Router 4（hash 模式）+ Element Plus `2.14` + ethers v6 + Axios，端口 `5173`，`/api` 代理到 `8080`。
  4. MySQL `5.7.36`，库 `forum_demo`，账号 `root/root`，端口 `3306`；完整 dump 在 `docs/sql/forum_demo_full.sql`。
- **主目录**：`C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum`
- **同步副本**：`D:\JavaProject\blockchain-forum`（改完主目录后必须同步，规则见第 10.5 节）。
- **前端入口**：`http://127.0.0.1:5173/#/`；管理后台 `http://127.0.0.1:5173/#/admin/login`（`admin / admin123`）。
- **当前运行快照**：截至本文档核对时，3306 / 8545 / 8080 / 5173 四个端口均在监听；链上为重新 bootstrap 后的 `10 篇帖子 / 14 条评论`；DB 中 `reply_notification` 14 行（均为种子通知，`kind=POST_COMMENT`）。
- **三条最重要的纪律**：
  1. 不要改数据库与链上数据来“验证样式/布局”；前端调整用只读方式验证。涉及数据库结构变更必须先备份并更新 `docs/sql/forum_demo_full.sql`。
  2. Hardhat 是**内存链**，重启节点后链上数据全部清空，必须执行 `deploy.js` + `rebootstrap.cjs`，并清理 `reply_notification` 中 `comment_id > 14` 的旧通知。
  3. 前端是“直读链 + 后端接口”双数据源：帖子/评论/投票等读链，账户/消息/通知/举报/反馈读后端。排障时先判断问题属于哪一侧。

### 文档关系与过时提醒

| 文档 | 定位 | 注意 |
|---|---|---|
| `PROJECT_ANALYSIS.md`（本文档） | **当前权威接手分析** | 与旧文档冲突时，以本文档 + 源码 + 运行态为准 |
| `GEMINI.md` | 精简项目上下文索引 | 已按当前状态修正，并指向本文档 |
| `HANDOFF.md` | 早期开发过程、详细踩坑与测试历史 | 约 67KB，保留很多历史细节，但多条运行态/前端/通知描述已过时，仅作历史参考 |
| `README.md` | 面向使用者的功能说明 | 功能描述大体有效，具体布局/后台交互以源码为准 |
| `docs/sql/forum_demo_full.sql` | 当前数据库结构与数据导出 | 含 `reply_notification.kind` 与 `uk_rn_user_comment` |

**已经确认过时、不要照做的旧描述：**

- 旧文档写“12 篇帖子、15 条评论、公告 #11、投票 #12、投票 1 票、post1 赞 1”等，是上一次内存链运行态；链节点重启并重新 bootstrap 后，当前为 **10 帖 / 14 评论**，公告/投票/置顶/赞踩/管理员额外评论需要时应在后台重新发布或操作。
- 旧文档写“回复通知只通知帖子作者，不通知被回复评论作者”——**已修复**：现在 `ChainEventListener` 会写 `POST_COMMENT` 和 `COMMENT_REPLY` 两类通知，DB 唯一键为 `uk_rn_user_comment(user_id, comment_id)`。
- 旧文档写“管理后台所有模块堆在一个长页面、无分页”“`admin-main` 未限宽导致宽屏中间大片空白”“用户表列宽不齐”——**已修复**：后台现在是暗色侧栏 + 三个工作台分区，列表有筛选/搜索/分页，三张表用 `table-layout: fixed` + `<colgroup>` 对齐，`.admin-main` 子元素最大宽度 `1360px` 居中。
- 旧文档写“Element Plus `el-dialog` 关闭后 DOM 仍在”是当时的通用提醒；现在后台看帖弹窗与举报弹窗已改为原生 `<dialog>` + `showModal()`，但后台表单（新增白名单/编辑用户）仍使用 Element Plus 组件，自动化测试时仍需以当前模板为准。
- 旧文档写“`resolveAuthor` 中管理员 `id=null`”——现在优先通过 `/api/users/by-wallet` 查到内部账户 `SYS-ADMIN`（`id=25`），只有接口失败时才回退为合成“系统管理员”身份（`id=null`）。
- 旧文档写“帖子卡片/首页有举报和查看详情按钮、右上角蓝块置顶角标、紫色投票标签、渐变胶囊按钮”——视觉层已按 V3“纸本期刊 · 存证铭牌”重写，见第 8.6 节。

---

## 1. 项目目标、用户角色与功能地图

### 1.1 目标

做一个可作为软件设计课程演示、也能支撑校园小团队日常讨论的论坛：核心内容上链存证、不可篡改，账户与运营能力由传统后端补充；前端强调克制、清晰、可核验。

### 1.2 角色

| 角色 | 入口 | 能力 |
|---|---|---|
| 游客 | 论坛前台 | 浏览首页、板块筛选、帖子详情、投票结果、用户主页、链上核验；不能发帖/评论/赞踩/投票/私信/反馈 |
| 注册用户（白名单成员） | `/register` → `/login` | 钱包私钥签名登录；发帖、评论、回复评论、赞/踩帖子与评论、投票、私信、查看回复通知、举报帖子/评论、提交并查看自己的反馈、进入个人主页 |
| 甲方评审人员 / 管理员角色用户 | 论坛前台 | 在帖子/评论/个人主页显示“管理员”标识（`hasAdminBadge`），合约层部分操作可能被识别为管理员地址；日常仍走钱包登录 |
| 管理后台管理员 | `/admin/login`（账号密码） | 查看客户/白名单、编辑用户、统一改邀请码、新增/删除白名单、发布公告、发布社区投票、置顶/取消置顶、管理员评论/回复、处理举报、回复反馈 |
| 系统管理员内部账户 `SYS-ADMIN` | 无独立登录入口 | 承接管理员通过后端代发的公告/投票/评论/回复；不出现在后台客户列表，不允许删除 |

### 1.3 功能地图

- **内容侧（链上）**：首页板块 Tab + 计数、置顶帖重点展示、普通帖分组列表、分页、骨架屏、空态；帖子详情含正文、投票、链上存证铭牌、核验、赞踩、举报、评论区、回复引用、评论赞踩/回复/举报。
- **账户侧（DB + 本地密钥）**：姓名 + 邀请码注册 → 后端生成并绑定钱包、写入合约白名单、转 1 ETH → 页面一次性展示私钥 → 用私钥对 nonce 消息签名登录；私钥只存浏览器 `sessionStorage`。
- **互动侧（DB）**：私信、未读角标与消息页、`POST_COMMENT` / `COMMENT_REPLY` 两类回复通知、举报、意见反馈与管理员回复。
- **管理侧（DB + 后端代签链上交易）**：三区工作台（内容与发布 / 举报与反馈 / 用户与白名单）、统一邀请码、公告/投票发布、置顶、管理员评论、举报处理、反馈回复、用户编辑、白名单增删、KPI 竖线栏。

---

## 2. 快速事实卡

| 项 | 值 |
|---|---|
| 主工程根 | `C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum` |
| 同步备份根 | `D:\JavaProject\blockchain-forum` |
| 合约源 | `chain/contracts/Forum.sol` |
| 合约 ABI 副本 | `forum-web/src/chain/Forum.abi.json`（必须保留 `{ "abi": [...] }` 包装，前端用 `artifact.abi` 读取） |
| 合约固定地址 | `0x5FbDB2315678afecb367f032d93F642f64180aa3` |
| 链 RPC / chainId | `http://127.0.0.1:8545` / `31337` |
| 后端端口 / 上下文 | `8080`，无 `/api` 之外的前缀；所有 REST 路径见第 7.2 节 |
| 前端端口 | `127.0.0.1:5173`（Vite，`vite.config.js` 里 `host: '127.0.0.1'`），`/api` 代理到 `http://127.0.0.1:8080` |
| 数据库 | MySQL `5.7.36`，库 `forum_demo`，`root/root`，`utf8mb4 / utf8mb4_unicode_ci` |
| MySQL 可执行文件 | `D:\mysql\mysql-5.7.36-winx64\bin\mysql.exe`（Windows 服务名 `MySQL57`） |
| JDK | `D:\Devlop`（`D:\Devlop\bin\java.exe`，JDK 25） |
| Maven | `D:\Devlop\apache-maven-3.9.16`（离线 `-o` 构建） |
| Node/npm | `D:\Devlop\nodejs\node.exe`、`npm.cmd`、`npx.cmd` |
| 后端 jar | `forum-server\target\forum-server-0.0.1-SNAPSHOT.jar` |
| 管理后台账号 | `admin / admin123`（`admin_account`，PBKDF2-SHA256 120000 次） |
| 系统管理员内部账户 | `customer_account`：`customer_no='SYS-ADMIN'`、`id=25`、钱包 `0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266`（Hardhat #0） |
| 邀请码（当前） | 统一为 `admin` |
| 用户密钥文件 | `docs/wallets_20_users.txt`（`rebootstrap.cjs` 实际读取）；桌面副本 `C:\Users\Administrator\Desktop\软件设计基础\20个用户钱包私钥.txt` |
| 后台可注册白名单 | 20 位原始客户均已注册；`李佳炜`（`id=24`，`CUST-2026-0021`，客户表有、白名单 `registered=0`）尚未注册 |
| 当前 DB 快照（仅参考） | `customer_account=22`、`customer_whitelist=21`、`admin_account=1`、`content_report=3`、`feedback=2`、`direct_message=6`、`reply_notification=14`、`user_session=14`、`admin_session=69`、`login_nonce=25`；会话/随机数会随使用变化 |
| 当前链快照（仅参考） | 重启后 `rebootstrap` 生成 10 篇帖子、14 条评论；`postCount=10`、`commentCount=14`；无持久化历史 |
| 默认环境变量 | 后端：`DB_PASSWORD`、`FORUM_RPC_URL`、`FORUM_CONTRACT_ADDRESS`、`FORUM_ADMIN_PRIVATE_KEY`；前端：`VITE_CHAIN_RPC_URL`、`VITE_FORUM_CONTRACT_ADDRESS` |

> 密钥、默认私钥、管理员密码仅用于本地 Hardhat 演示，不可用于真实资产；不要把 `docs/wallets_20_users.txt` 或桌面密钥文本提交到公开仓库。

---

## 3. 目录结构与文件职责

```text
blockchain-forum/
├─ GEMINI.md                         # 精简上下文（已更新，指向本文档）
├─ HANDOFF.md                        # 历史交接与踩坑（部分过时）
├─ README.md                         # 功能和用法说明
├─ PROJECT_ANALYSIS.md               # 本文档（当前权威接手分析）
├─ .gitignore
├─ docs/
│  ├─ wallets_20_users.txt           # 20 个演示用户姓名/钱包/私钥，rebootstrap 输入
│  └─ sql/forum_demo_full.sql        # 当前库结构与数据完整导出
├─ chain/                            # Hardhat 合约工程
│  ├─ contracts/Forum.sol            # 唯一业务合约
│  ├─ scripts/deploy.js              # 部署，写 deployment.json
│  ├─ scripts/rebootstrap.cjs        # 内存链重启后恢复白名单/gas/10帖14评
│  ├─ test/Forum.test.js             # 7 个合约测试
│  ├─ hardhat.config.js              # Solidity 0.8.24, optimizer 200, chainId 31337
│  ├─ package.json / package-lock.json
│  ├─ deployment.json                # 最近一次部署地址/区块
│  ├─ artifacts/ cache/              # 构建产物（不同步到备份）
│  └─ node_modules/
├─ forum-server/                     # Spring Boot 后端
│  ├─ pom.xml
│  └─ src/main/
│     ├─ resources/application.yml
│     └─ java/com/example/forum/
│        ├─ ForumServerApplication.java
│        ├─ common/                  # ApiResponse, PageResult, BizException, GlobalExceptionHandler, PasswordHashUtil, TextLimits
│        ├─ config/WebConfig.java    # CORS
│        ├─ model/                   # CustomerAccount, DirectMessage
│        ├─ dto/                     # 各接口请求/响应 DTO
│        ├─ repository/              # AdminRepository, AuthRepository, FeedbackRepository, MessageRepository, NotificationRepository, ReportRepository, UserRepository, WhitelistRepository（均基于 JdbcClient 手写 SQL）
│        ├─ service/                 # AdminService, AuthService, ChainEventListener, ChainService, FeedbackService, MessageService, NotificationService, ReportService, UserService
│        └─ web/                     # AdminController, AuthController, FeedbackController, MessageController, NotificationController, ReportController, UserController
└─ forum-web/                        # Vue 3 前端
   ├─ package.json / package-lock.json
   ├─ vite.config.js                 # 127.0.0.1:5173, /api -> 8080
   ├─ index.html
   ├─ public/icons.svg, favicon.svg
   ├─ dist/                          # 最近构建产物，随备份同步
   └─ src/
      ├─ main.js                     # 挂载 App、router、ElementPlus；样式顺序 style → extra → auth → admin
      ├─ App.vue                     # 顶栏/导航/账户菜单/未读轮询/路由出口
      ├─ currentUser.js              # 用户 token/currentUser/私钥 sessionStorage 状态
      ├─ messageState.js             # 未读计数响应式状态 + refreshUnread
      ├─ style.css                   # V3 设计令牌、基础与公共组件样式（最大样式源）
      ├─ extra.css                   # 补充样式（后加载覆盖 style）
      ├─ auth.css                    # 登录/注册等认证页叠加样式
      ├─ admin.css                   # 管理后台叠加样式
      ├─ api/http.js                 # axios /api 实例、token 注入、响应解包
      ├─ api/forum.js                # 前台接口封装
      ├─ api/admin.js                # 后台接口封装（adminHttp 自动带 forum_admin_token）
      ├─ chain/Forum.abi.json        # 合约 artifact 包装（{ "abi": [...] }）
      ├─ chain/forum.js              # ethers provider、合约读写、作者解析、板块常量
      ├─ components/AppIcon.vue      # 1.5px 线性 SVG 图标集合
      ├─ components/ReportDialog.vue # 原生 <dialog> 举报弹窗
      ├─ router/index.js             # 11 条业务路由 + 兜底重定向 + 守卫
      ├─ utils/format.js             # 时间/地址格式化、UTF-8 字节数、管理员标识判断
      └─ views/                      # 11 个页面：PostList, PostDetail, NewPost, UserPage, MessagesPage, ChatPage, LoginPage, RegisterPage, FeedbackPage, AdminLoginPage, AdminDashboard
```

---

## 4. 总体架构与数据职责边界

```text
浏览器 Vue 3 (5173)
 ├─ 直接 ethers.js JSON-RPC ─────────────▶ Hardhat 内存链 (8545) [Forum.sol]
 │    读：帖子/评论/投票/赞踩/置顶/作者地址；写：用户用浏览器 sessionStorage 私钥签名
 │
 └─ /api → Vite proxy → Spring Boot (8080)
        ├─ 账户/登录会话/白名单/随机数/私信/通知/举报/反馈 ──▶ MySQL forum_demo (3306)
        ├─ 管理员代签链上交易（后端 admin 私钥） ──────────────▶ Hardhat (8545)
        └─ 每 2 秒轮询 CommentAdded 事件 → 解析 replyToId → 写 reply_notification
```

### 4.1 链上存什么（唯一事实源）

- `Post`：`id, author, createdAt, category, title, content, pinned`
- `Comment`：`id, postId, author, createdAt, content, replyToId`
- 计数：`postCount`、`commentCount`、`commentCountByPost`、`categoryPostCount`、`authorPostCount`、`authorCommentCount`
- 索引：`posts`、`comments`、`commentIdsByPost`、`postIdsByCategory`
- 权限与冷却：`allowed`、`lastPostAt`、`lastCommentAt`
- 互动：`postLikes`、`postDislikes`、`postReaction`、`commentLikes`、`commentDislikes`、`commentReaction`
- 投票：`polls`、`pollOptionVotes`、`pollVoterChoice`、`isPollPost`
- 事件：`PostCreated`、`CommentAdded`、`AllowedChanged`、`PostPinned`、`PostReactionUpdated`、`CommentReactionUpdated`、`PollCreated`、`PollVoted`

### 4.2 MySQL 存什么（链下协同）

- 账户与白名单、管理员账号与会话、钱包登录随机数；
- 私信与未读；
- 评论回复通知（来自链上事件）；
- 举报与处理状态；
- 意见反馈与管理员回复。

**MySQL 中没有 `post`、`comment` 表**；前端**不存在** `POST /api/posts`（访问会 404，属正常）。帖子/评论/投票正文一律读合约。

### 4.3 两条数据源如何拼装

- 前端 `fetchPostFromChain` / `fetchPostsFromChain` 先读合约，再用 `resolveAuthor(address)` 调 `GET /api/users/by-wallet?address=...` 把钱包地址映射为 `{id,name,role,walletAddress}`；解析结果在模块内 `authorCache` 缓存。
- 解析失败时：地址等于 Hardhat #0（管理员地址）回退为 `{id:null,name:'系统管理员',role:'管理员'}`；其他地址回退为短钱包名 `0x1234…abcd`、`id:null`（前端对无 `id` 作者不生成个人主页链接）。
- 因此：**改用户名/角色后需要刷新页面清掉 `authorCache`**（缓存不持久化，刷新即清空）；链上作者只存地址，不存姓名。

---

## 5. 智能合约 `Forum.sol`

- 路径：`chain/contracts/Forum.sol`
- 编译器：Solidity `0.8.24`，optimizer `enabled: true, runs: 200`
- 网络：`hardhat` / `localhost`，chainId `31337`
- 部署：`npx hardhat run scripts/deploy.js --network localhost`，写入 `chain/deployment.json`
- 测试：`npx hardhat test`，当前 7 个测试全部通过（见第 11 节）

### 5.1 数据结构

```solidity
struct Post {
    uint256 id;
    address author;
    uint256 createdAt;
    uint256 category;
    string title;
    string content;
    bool pinned;
}

struct Comment {
    uint256 id;
    uint256 postId;
    address author;
    uint256 createdAt;
    string content;
    uint256 replyToId; // 0 表示直接评论帖子，>0 表示回复某条评论
}
```

投票相关：`struct Poll { string[] options; uint256 endTime; uint256 totalVotes; }`，`polls[postId]` 存选项/截止时间/总票数；每个选项票数在 `pollOptionVotes[postId][optionIndex]`；`pollVoterChoice[postId][voter]` 存 `optionIndex + 1`（0 表示未投票）；`isPollPost[postId]` 标记投票帖。

### 5.2 写函数

| 函数 | 权限/限制 | 说明 |
|---|---|---|
| `setAllowed(address, bool)` | `onlyAdmin` | 加入/移出白名单；发帖评论赞踩投票要求 `allowed[msg.sender]` |
| `createPost(uint256 category, string title, string content)` | 白名单；发帖冷却 30s（管理员豁免） | 标题 ≤150 字节、正文 ≤4500 字节；写 `PostCreated` |
| `addComment(uint256 postId, string content)` | 白名单；评论冷却 10s（管理员豁免） | 内容 ≤1500 字节；写 `CommentAdded`，`replyToId=0` |
| `addCommentWithReply(uint256 postId, string content, uint256 replyToId)` | 同上 | `replyToId` 必须指向同帖已存在评论，否则 revert `invalid reply target`；写 `CommentAdded` |
| `likePost / dislikePost(uint256 postId)` | 白名单 | 同态度再次点击取消；赞踩互斥；写 `PostReactionUpdated` |
| `likeComment / dislikeComment(uint256 commentId)` | 白名单 | 同上；写 `CommentReactionUpdated` |
| `createPollPost(string title, string content, string[] options, uint256 endTime)` | `onlyAdmin` | 选项 2–6 个（`options count`）、每项非空且 ≤100 字节（`option length`）；`endTime > block.timestamp`（`end time invalid`）；帖子归分类 `5`（公告通知）；写 `PollCreated` |
| `vote(uint256 postId, uint256 optionIndex)` | 白名单 | 每人一票不可改；仅当 `block.timestamp <= endTime` 可投，否则 `poll ended`；选项越界 `invalid option`；重复投 `already voted`；写 `PollVoted` 并累加 `totalVotes` |
| `setPinned(uint256 postId, bool pinned)` | `onlyAdmin` | 写 `PostPinned` |

**没有**更新/删除帖子或评论的接口（合约测试专门断言不存在 `update/edit/delete/remove` 类函数）。

### 5.3 读函数

| 函数 | 用途 |
|---|---|
| `getPost(uint256 id)` | 返回完整 `Post` |
| `getPostAuthor(uint256 id)` / `getPostTitle(uint256 id)` / `getCommentCount(uint256 postId)` | 轻量字段读取 |
| `getPosts(uint256 offset, uint256 limit)` | 最新优先分页；返回 `Post[]` |
| `getPostsByCategory(uint256 category, uint256 offset, uint256 limit)` | 按板块分页 |
| `getPostsByAuthor(address author)` | 某作者全部帖子（个人主页用，前端再截取前 5 条） |
| `getComments(uint256 postId)` | 返回该帖全部评论（含 `replyToId`） |
| `getCommentReplyInfo(uint256 commentId)` | 返回 `(address author, uint256 replyToId)`；事件监听器用来查找被回复评论的作者，前端不需要直接调用 |
| `getPoll(uint256 postId)` | 返回 `(string[] options, uint256 endTime, uint256 totalVotes)` |
| `getPollResults(uint256 postId)` | 返回各选项票数数组 `uint256[]` |
| `getPollVoterChoice(uint256 postId, address voter)` | 返回该地址的 `optionIndex + 1`（0 表示未投） |
| 公共映射 getter | `postCount`、`commentCount`、`categoryPostCount(category)`、`commentCountByPost(postId)`、`postLikes(postId)`、`postDislikes(postId)`、`postReaction(postId,address)`、`commentLikes(id)`、`commentDislikes(id)`、`commentReaction(id,address)`、`isPollPost(id)`、`allowed(address)` 等 |

### 5.4 关键限制与错误文案

- 未加入白名单：`not registered`
- 发帖过快：`post too frequent`（30 秒）
- 评论过快：`comment too frequent`（10 秒）
- 非管理员调用管理函数：`only admin`
- 回复目标无效：`invalid reply target`
- 投票错误：`invalid option` / `already voted` / `poll ended`
- 时间判定使用区块时间 `block.timestamp`；管理员地址（`allowed` 且为部署者 admin）在合约冷却判断中豁免。

### 5.5 ABI 同步规则

修改 `Forum.sol` 后必须：

1. `cd chain && npx hardhat compile && npx hardhat test`
2. 将 `chain/artifacts/contracts/Forum.sol/Forum.json` 复制到 `forum-web/src/chain/Forum.abi.json`。**必须保留整个 artifact 对象的 `{ "abi": [...] }` 结构**（或至少保持 `{ "abi": [...] }` 包装），因为 `chain/forum.js` 写的是 `import artifact from './Forum.abi.json'` 并使用 `artifact.abi`；覆盖成裸数组会导致前端启动报错/白屏。
3. 重启 Hardhat 节点并重新 `deploy.js` + `rebootstrap.cjs`；重启后端（web3j 加载新字节码/ABI 调用）。

---

## 6. 数据库 `forum_demo`

字符集 `utf8mb4 / utf8mb4_unicode_ci`（字符串比较大小写不敏感）。全部表与视图如下（行数为 2026-12-17 快照）：

| 对象 | 类型 | 关键列/约束 | 作用 | 快照行数 |
|---|---|---|---|---|
| `admin_account` | 表 | `id, username(uk), password_hash, created_at` | 后台管理员账号（`admin`，PBKDF2） | 1 |
| `admin_session` | 表 | `token(pk,char64), admin_id, created_at, expires_at` | 后台登录会话（24h） | 69 |
| `customer_account` | 表 | `id, customer_no(uk), customer_name, login_name(uk), password_hash, role, email, phone, wallet_address(uk,char42), status, last_login_at, created_at, updated_at` | 客户账户/钱包绑定/角色；含 `SYS-ADMIN`（id25） | 22 |
| `customer_whitelist` | 表 | `id, customer_id(uk), customer_name(uk), invite_code, registered, registered_at, created_at` | 注册白名单；邀请码匹配 + `registered=0` 才可注册 | 21 |
| `login_nonce` | 表 | `id, wallet_address, nonce, message, expires_at, used, created_at` | 钱包签名登录的一次性随机消息（5 分钟有效） | 25 |
| `user_session` | 表 | `token(pk,char64), user_id, created_at, expires_at` | 前台登录会话（7 天） | 14 |
| `direct_message` | 表 | `id, sender_id, receiver_id, content(text, ≤500 字节), created_at, read_at` | 私信；`read_at IS NULL` 为未读 | 6 |
| `reply_notification` | 表 | `id, user_id, actor_id, post_id, comment_id, kind, post_title, comment_content, created_at, read_at`；唯一键 `uk_rn_user_comment(user_id, comment_id)`；索引 `idx_rn_user(user_id, read_at, created_at)` | 评论回复通知；`kind` 取值 `POST_COMMENT` / `COMMENT_REPLY` | 14 |
| `content_report` | 表 | `id, target_type(POST/COMMENT), post_id, comment_id, reporter_id, reason, detail, status(PENDING/RESOLVED/IGNORED), created_at, handled_at`；索引 `idx_report_status(status,created_at)`、`idx_report_reporter` | 帖子/评论举报与处理状态 | 3 |
| `feedback` | 表 | `id, user_id, content(varchar1000), contact, status(PENDING/REPLIED), admin_reply, replied_at, created_at, updated_at`；索引 `idx_feedback_user`、`idx_feedback_status` | 意见反馈与管理员回复 | 2 |
| `v_message_detail` | 视图 | `direct_message` 联结发送者/接收者 `customer_account`，输出 `sender_name, sender_wallet, receiver_name, receiver_wallet` 等 | 私信会话详情查询 | — |

### 6.1 关键语义

- `reply_notification.user_id` 是**接收人**：帖子作者收 `POST_COMMENT`，被回复评论作者收 `COMMENT_REPLY`；`actor_id` 是评论者。唯一键从旧的 `comment_id` 单列改为 `(user_id, comment_id)`，使同一条评论可以分别通知帖作者和父评论作者，同时同一接收人不会被重复通知。
- `SYS-ADMIN` 行：`customer_no='SYS-ADMIN'`、`role='管理员'`、`wallet_address=Hardhat #0`。它不在 `customer_whitelist`，`AdminRepository.listUsers` 显式过滤掉，管理后台“用户总数 21”不含它；删除白名单等操作也不得删除它。
- `login_name`：后台每次编辑用户会重写为 `wallet_<customer_no>` 之类；前台钱包登录不依赖 `login_name`，所以无影响，但不要在别处假设它等于姓名拼音。
- 删除白名单：级联删除该客户的账户、私信、通知、会话、随机数，并 best-effort 调用合约 `setAllowed(wallet,false)`；链上已发帖评论保留，但作者可能只能解析为短地址。
- 举报/反馈不修改或删除链上内容，只更新处理状态。

### 6.2 数据导出与恢复

- 当前 dump：`docs/sql/forum_demo_full.sql`（42KB，含 10 表 + 1 视图及数据）。结构变更或种子数据变更后要重新导出。
- 常用导出（PowerShell）：

```powershell
& 'D:\mysql\mysql-5.7.36-winx64\bin\mysqldump.exe' -uroot -proot --routines --triggers --events --single-transaction forum_demo | Set-Content -Encoding UTF8 'docs\sql\forum_demo_full.sql'
```

（若 mysqldump 路径/选项与当前版本有差异，以本机 `D:\mysql\mysql-5.7.36-winx64\bin` 下实际工具为准；导出后检查文件包含 `CREATE TABLE` 与视图定义。）

---

## 7. 后端 `forum-server`

### 7.1 技术栈与配置

- Spring Boot `4.1.3`，Java `25`，Maven `3.9.16`；依赖：`spring-boot-starter-web`、`validation`、`jdbc`（`JdbcClient` 手写 SQL，无 JPA/MyBatis）、`mysql-connector-j:8.4.0`、`org.web3j:core:4.12.3`。
- `application.yml`：
  - `server.port: 8080`
  - `spring.datasource.url: jdbc:mysql://localhost:3306/forum_demo?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true`
  - `username: root`，`password: ${DB_PASSWORD:root}`
  - `spring.jackson.time-zone: Asia/Shanghai`
  - `forum.chain.rpc-url: ${FORUM_RPC_URL:http://127.0.0.1:8545}`
  - `forum.chain.contract-address: ${FORUM_CONTRACT_ADDRESS:0x5FbDB2315678afecb367f032d93F642f64180aa3}`
  - `forum.chain.admin-private-key: ${FORUM_ADMIN_PRIVATE_KEY:<Hardhat #0 默认私钥，见文件>}`
  - `forum.chain.chain-id: 31337`
  - `forum.chain.faucet-eth: 1`
- 统一响应：`ApiResponse<T>{code, message, data}`，`code=0` 成功；全局异常在 `GlobalExceptionHandler` 转成 `{code!=0,message}`。
- CORS：`WebConfig` 允许 `http://localhost:*`、`http://127.0.0.1:*`，方法必须包含 `GET, POST, PUT, PATCH, DELETE, OPTIONS`（缺 PUT/DELETE 会导致浏览器后台编辑/置顶/删白名单 403 `Invalid CORS request`）。

### 7.2 REST API 全清单

> 所有路径前缀 `/api`；`Authorization` 为 `Bearer <token>`。除特别说明，请求/响应体都是 `ApiResponse` 的 `data` 解包后由前端拦截器处理。

#### 管理后台 `/api/admin`（除 `/login` 外均需管理员 `Authorization`，token 存 `localStorage['forum_admin_token']`，24 小时）

| 方法 | 路径 | 用途 / 请求要点 |
|---|---|---|
| POST | `/api/admin/login` | 管理员账号密码登录，返回 token/管理员信息；`admin/admin123` |
| GET | `/api/admin/me` | 校验并返回当前管理员 |
| POST | `/api/admin/logout` | 注销管理员会话 |
| GET | `/api/admin/users` | 客户与白名单列表（不含 `SYS-ADMIN`）；前端再做搜索/筛选/分页 |
| PUT | `/api/admin/users/{id}` | 编辑客户姓名/角色/状态/客户编号/钱包地址等；改钱包会同步合约 `setAllowed`（失败仅告警） |
| POST | `/api/admin/announcements` | 后端 admin 私钥签名发公告帖到分类 5，可选择置顶；标题/正文由 `AnnouncementRequest` 校验 |
| PUT | `/api/admin/posts/{postId}/pin` | 置顶/取消置顶（`{pinned: true/false}`）；admin 私钥签名调用 `setPinned` |
| POST | `/api/admin/polls` | 发布社区投票（标题、说明、2–6 选项、结束时间）；admin 私钥签名 `createPollPost` |
| GET | `/api/admin/reports` | 全部举报列表（含举报人/目标/状态）；前端筛选分页 |
| PUT | `/api/admin/reports/{id}` | 更新举报状态 `PENDING/RESOLVED/IGNORED`；写 `handled_at` |
| GET | `/api/admin/feedback` | 全部意见反馈列表 |
| PUT | `/api/admin/feedback/{id}/reply` | 回复反馈 `{reply}` → 状态 `REPLIED`、`admin_reply`、`replied_at` |
| POST | `/api/admin/posts/{postId}/comments` | 管理员在指定帖发表评论/回复（`{content, replyToId?}`），admin 私钥签名 `addCommentWithReply`（无回复对象时 `replyToId=0`） |
| POST | `/api/admin/whitelist` | 新增白名单客户（未注册）；客户编号可留空自动生成；姓名“系统管理员”被拒绝 |
| DELETE | `/api/admin/whitelist/{customerId}` | 删除白名单/客户并级联清理、best-effort 禁用链上钱包 |
| POST | `/api/admin/invite-code` | 统一修改所有**未注册**白名单的邀请码（`InviteCodeUpdateRequest`） |

#### 账户认证 `/api/auth`

| 方法 | 路径 | 鉴权 | 用途 |
|---|---|---|---|
| POST | `/api/auth/register` | 无 | 姓名 + 邀请码注册：校验白名单未注册 → 生成钱包、写 `customer_account.wallet_address`、合约 `setAllowed` + 转 1 ETH、白名单 `registered=1`；返回钱包与私钥（仅此一次） |
| POST | `/api/auth/nonce` | 无 | 传入 `walletAddress`，生成 5 分钟有效的登录随机消息并写 `login_nonce` |
| POST | `/api/auth/login` | 无 | 传入钱包地址 + 签名，web3j 验签通过后写 `user_session`，返回 token 与用户资料（7 天有效） |
| GET | `/api/auth/me` | 用户 Bearer | 返回当前用户资料（前端 `loadCurrentUser` 使用） |
| POST | `/api/auth/logout` | 用户 Bearer | 删除当前会话 |

#### 用户资料 `/api/users`（公开）

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | `/api/users/by-wallet?address=0x...` | 按钱包地址查用户（`resolveAuthor` 优先调用；也是 `SYS-ADMIN id=25` 的来源） |
| GET | `/api/users/{id}` | 按数据库 id 查用户主页资料（含该用户链上帖子由前端另行读取） |

#### 私信 `/api/messages`

| 方法 | 路径 | 参数 | 用途 |
|---|---|---|---|
| GET | `/api/messages/conversations` | `?userId=` | 会话列表（最后一条消息、未读数、对方信息） |
| GET | `/api/messages/unread` | `?userId=` | 未读汇总 `{messages, replies, total}`；顶栏角标与消息页使用 |
| GET | `/api/messages/{peerId}` | `?userId=` | 与某人的对话记录，同时把对方发来的未读标为已读 |
| POST | `/api/messages/{peerId}` | body 含 `senderId`、`content` | 发送私信（≤500 字节） |

> 注意：消息接口当前用 query/body 的 `userId`，**未校验 Bearer token**；属历史设计/待补安全项。

#### 回复通知 `/api/notifications`

| 方法 | 路径 | 参数 | 用途 |
|---|---|---|---|
| GET | `/api/notifications` | `?userId=` | 当前用户的回复通知列表，含 `kind`（`POST_COMMENT`/`COMMENT_REPLY`）与已读状态 |
| POST | `/api/notifications/{id}/read` | body `{userId}` | 单条标记已读 |
| POST | `/api/notifications/read-all` | body `{userId}` | 全部标记已读 |

> 同样未强制 Bearer token；不能转成依赖 token 的调用方式而不改后端。

#### 举报 `/api/reports`

| 方法 | 路径 | 鉴权 | 请求体 | 用途 |
|---|---|---|---|---|
| POST | `/api/reports` | 用户 Bearer（`AuthService.requireUserId`） | `targetType`（`POST`/`COMMENT`）、`postId`、`commentId`（可空）、`reason`、`detail` | 写入 `content_report`，状态 `PENDING`；不校验链上对象是否存在 |

#### 意见反馈 `/api/feedback`

| 方法 | 路径 | 鉴权 | 用途 |
|---|---|---|---|
| POST | `/api/feedback` | 用户 Bearer | 提交 `{content, contact?}` 写 `feedback` |
| GET | `/api/feedback/mine` | 用户 Bearer | 当前用户的反馈列表（含管理员回复与状态） |

### 7.3 `ChainService`（后端与链交互）

- 读操作：读取配置中的合约地址，用 web3j 构造读调用（事件监听、`getCommentReplyInfo` 等）。
- 管理员写操作：用配置中的 `forum.chain.admin-private-key` 签名构造交易并发送，统一走 `sendAdminTransaction`。
- **`gasLimit` 必须保持约 2.5M**：发布投票实际消耗约 511k gas，曾因设 500k 失败；不要改回小值。
- 地址规范化：`normalizeHexAddress` 处理 web3j `Credentials.getAddress()` 前缀不统一/重复 `0x` 的问题，否则写 `char(42)` 会报 `Data too long`。
- 新增白名单/注册中的链上 `setAllowed` + 转 1 ETH；管理员公告/投票/评论/置顶/回复；删除白名单的 best-effort `setAllowed(false)`。

### 7.4 `ChainEventListener`（回复通知核心）

- 调度：`@Scheduled(fixedDelay = 2000, initialDelay = 1500)`（每 2 秒轮询一次 `listCommentEvents()`）。
- **没有持久化块游标**：`ChainService.listCommentEvents()` 每次用 `eth_getLogs` 从区块 `0` 扫到 `LATEST`，过滤合约发出且 topic[0] 为 `CommentAdded` 的日志（`commentId/postId/author` 在 indexed topics，`content/createdAt` 在 data 中解码）；重复事件完全依赖 `notificationRepository.insertIgnore(...)` 与唯一键 `(user_id, comment_id)` 去重。优点实现简单、重启不漏；缺点事件多后每 2 秒全量扫链有性能成本，且链重置后旧 `comment_id` 与新链冲突时必须先清理旧通知（见第 10.3 节）。
- 处理一条 `CommentAdded` 事件（`commentId, postId, author, content...`）的顺序：
  1. 评论者地址必须在 `customer_account` 中能找到（`findByWalletAddress`）；找不到则跳过（正常前台评论者与 `SYS-ADMIN` 都能找到）。
  2. 调 `getPostAuthor(postId)` 得帖作者地址 → 查接收人用户 → 若接收人不是评论者本人，写 `POST_COMMENT`（`post_title`、`comment_content`、`actor_id=评论者`、`user_id=帖作者`）。
  3. 调 `getCommentReplyInfo(commentId)` 得 `(author, replyToId)`；若 `replyToId > 0`，再调 `getCommentReplyInfo(replyToId)` 得父评论作者地址 → 查接收人 → 跳过评论者本人、跳过已经在第 2 步通知过的帖作者（同一人只保留 `POST_COMMENT`）→ 否则写 `COMMENT_REPLY`。
  4. 去重依赖 `reply_notification.uk_rn_user_comment(user_id, comment_id)`：两处写入都用 `insertIgnore`（`INSERT IGNORE` 语义），轮询重复扫到同一事件或重复处理都不会重复通知。
- 代码细节：`notifiedPostAuthorId` 记录第 2 步已通知的帖作者 id，用于跳过第 3 步同一接收人；`commentInfo.replyToId() <= 0` 直接结束；`postTitle` 只在真正写入通知时读取一次并复用。
- 影响：管理员回复某条评论时，帖子作者收到 `POST_COMMENT`（若管理员不是帖作者），被回复评论作者收到 `COMMENT_REPLY`（若其既不是管理员也不是帖作者）；若被回复评论的作者就是帖作者，只保留 `POST_COMMENT` 不重复发 `COMMENT_REPLY`。
- 重启内存链后旧通知需清理：`DELETE FROM reply_notification WHERE comment_id > 14;`（种子评论 id 1–14 的通知可保留，新的用户评论会从 15 重新分配 id，旧 `POST_COMMENT/COMMENT_REPLY` 行会因唯一键让新事件被 `INSERT IGNORE` 吞掉）。

---

## 8. 前端 `forum-web`

### 8.1 启动与依赖

- `package.json`：`axios ^1.22.0`、`element-plus ^2.14.9`、`ethers ^6.17.0`、`vue ^3.5.47`、`vue-router ^4.6.5`；dev：`@vitejs/plugin-vue ^6.1.1`、`vite ^8.4.3`。
- scripts：`dev` / `build` / `preview`。
- `vite.config.js`：`host: '127.0.0.1'`、`port: 5173`、`proxy: { '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true } }`。
- `main.js` 全量引入 Element Plus 与样式；样式顺序：`style.css` → `extra.css` → `auth.css` → `admin.css`（后面覆盖前面，维护时不要随意删旧块，曾误删 `.me-area`）。
- 最近构建产物（`forum-web/dist`）：`index.html 0.46 kB`、`assets/index-*.css 434.96 kB`、`assets/index-*.js 1,527.32 kB`，只有 chunk 体积警告，无错误。

### 8.2 路由与守卫（hash 模式）

| 路径 | 页面组件 | meta | 说明 |
|---|---|---|---|
| `/` | `PostList` | depth 0, title 讨论广场 | 首页 |
| `/post/:id` | `PostDetail` | depth 2 | 帖子详情/评论/存证/投票 |
| `/new` | `NewPost` | depth 1, requiresAuth | 发帖 |
| `/user/:id` | `UserPage` | depth 1 | 个人主页（DB 用户资料 + 链上该作者帖子） |
| `/messages` | `MessagesPage` | depth 1, requiresAuth | 私信会话 + 回复通知 + 未读 |
| `/feedback` | `FeedbackPage` | depth 1, requiresAuth | 我的反馈与回复 |
| `/messages/:peerId` | `ChatPage` | depth 2, requiresAuth | 私信对话 |
| `/login` | `LoginPage` | depth 1 | 钱包私钥签名登录 |
| `/register` | `RegisterPage` | depth 1 | 白名单注册并一次性展示私钥 |
| `/admin/login` | `AdminLoginPage` | depth 1 | 管理员登录 |
| `/admin` | `AdminDashboard` | depth 1, requiresAdmin | 管理工作台 |
| `/:pathMatch(.*)*` | redirect `/` | — | 兜底 |

- `beforeEach`：`requiresAdmin` 看 `localStorage['forum_admin_token']`，缺则去 `/admin/login`；`requiresAuth` 看 `localStorage['forum_auth_token']`，缺则去 `/login?redirect=...`。
- `afterEach`：设置 `document.title = 页面标题 · 链上社区`。
- `scrollBehavior` 始终返回 `{ top: 0 }`。
- `App.vue` 的 `.route-view` 带 `:key="route.fullPath"`，切路由重建组件；管理员路由隐藏前台顶栏并加 `app-shell is-admin`。

### 8.3 全局状态与登录凭证

- `currentUser.js`：
  - `TOKEN_KEY='forum_auth_token'`（localStorage，7 天）；`SIGN_KEY='forum_sign_key'`（sessionStorage，钱包私钥）；`PENDING_KEY='forum_pending_key'`（注册成功后带私钥去登录页的一次性传递）。
  - 导出 `authToken, currentUser, currentUserId, isLoggedIn, currentUserName, setAuthSession, clearAuthSession, loadCurrentUser, logout, getSigningKey, setPendingLoginKey, takePendingLoginKey`。
  - 私钥永不上传、不入库；刷新同标签页仍在（sessionStorage），关闭标签或换标签需重新输入私钥。
- `messageState.js`：`unreadState = { messages, replies, total }`，`refreshUnread()` 调 `fetchUnread(currentUserId)`；`App.vue` 每 10 秒轮询刷新顶栏未读角标，登录状态变化/退出时重置。
- `api/http.js`：axios `baseURL:'/api'`、20s 超时；请求拦截器自动读 `forum_auth_token` 加 `Authorization: Bearer ...`；响应拦截器 `code===0` 时仅返回 `data`，否则 reject `Error(body.message)`；网络错误/超时转中文提示。
- `api/admin.js`：独立 `adminHttp`（读 `forum_admin_token`），导出与第 7.2 节管理接口一一对应：`adminLogin/adminMe/adminLogoutApi/adminFetchUsers/adminUpdateUser/adminUpdateAllInviteCodes/adminPublishAnnouncement/adminSetPostPin/adminAddWhitelist/adminDeleteWhitelist/adminAddComment/adminCreatePoll/adminFetchReports/adminUpdateReportStatus/adminFetchFeedback/adminReplyFeedback`。
- `api/forum.js` 导出：`registerWallet/fetchNonce/loginWithSignature/fetchMe/logoutRequest/fetchUser/fetchUserByWallet/fetchConversations/fetchChat/sendMessage/fetchUnread/fetchNotifications/readNotification/readAllNotifications/submitReport/submitFeedback/fetchMyFeedback`。

### 8.4 链上工具 `src/chain/forum.js`

- 常量：`RPC_URL`（`VITE_CHAIN_RPC_URL` 或默认）、`CHAIN_ID=31337`、`CONTRACT_ADDRESS`（`VITE_FORUM_CONTRACT_ADDRESS` 或固定地址）、`SIGN_KEY_STORAGE='forum_sign_key'`、`ADMIN_ADDRESS`（小写 Hardhat #0）、`BOARDS`。
- `BOARDS` 显示顺序固定为：`1 区块链技术`、`2 项目开发`、`3 学习交流`、`4 校园生活`、`6 闲聊灌水`、`5 公告通知`。**不要调整顺序**（公告/投票归 5，前端需排最后；首页 Tab 计数使用 `categoryPostCount`）。
- `boardName(id)`、`shortWallet(address)`。
- `provider = new JsonRpcProvider(RPC_URL, CHAIN_ID, { staticNetwork: true })`、`readContract = new Contract(CONTRACT_ADDRESS, artifact.abi, provider)`。
- `resolveAuthor(address)`：先 `fetchUserByWallet`，失败且为 `ADMIN_ADDRESS` 回退系统管理员，否则短地址；结果进 `authorCache`。
- 读：`fetchBoardCounts()`（并行读 `postCount` + 各板块 `categoryPostCount`，返回 `{total, byBoard}`）、`fetchPostsFromChain({page,size,category})`（拉取后前端按置顶优先重排并分页）、`fetchAdminPosts()`、`fetchPostsByAuthor(address, limit=5)`、`fetchPostFromChain(id, viewerAddress)`（组装投票、赞踩、评论、作者、视图者选择等）、`verifyPostOnChain(postId)`（重新读标题/正文/作者并比对）。
- 写（用 sessionStorage 私钥创建 Wallet 签名）：`createPostOnChain(category,title,content)`、`addCommentOnChain(postId,content,replyToId=0)`、`reactPostOnChain(postId,reaction)`、`reactCommentOnChain(commentId,reaction)`、`voteOnChain(postId,optionIndex)`。
- `chainErrorMessage(error, fallback)`：把合约 revert 原因转成中文可读提示。

### 8.5 页面职责与要点

| 页面 | 核心行为与注意点 |
|---|---|
| `PostList.vue` | 报头 `.masthead`（标题“讨论广场”+ 一句导语 + 主按钮“发布帖子”；**不再显示日期/总篇数等小字**）；`.boardbar` 极简文字底线 Tab + 等宽计数（含“公告通知”）；加载中显示 `.sheet.sk-sheet` 骨架（4 行）；错误 `.state-block.error`；无内容 `.empty-block`；置顶帖 `.post-pinned-list` 重点卡（左侧蓝线 + 置顶标记），普通帖 `.sheet.post-group-list` 发丝线分组行；卡片只有作者/时间/板块/投票标 + 标题 + 导语摘要 + 赞数/评论数，**无卡片举报、无查看详情按钮**；底部分页 `.pager` 带 `共 N 篇`（`pager-total`）；页脚显示合约地址与 chainId |
| `PostDetail.vue` | 读链上帖子；投票 `.poll-box` 内嵌底衬式进度条（`.poll-option` + `.poll-bar-fill` + `.poll-option-count`）；链上存证铭牌（交易哈希/区块/合约，`.plate` 相关，按钮“核验/重新核验”调 `verifyPostOnChain`，显示“核验通过/核验未通过”）；赞/踩/举报栏；评论区 `#comment-input`、`replyTarget` 引用横幅（`.comment-reply-banner`）、每条评论含赞/踩/回复/举报；未登录提示登录；举报使用 `ReportDialog` |
| `NewPost.vue` | 板块下拉（BOARDS 顺序）、`#post-title`、`#post-content`；前端用 `utf8Bytes` 校验字节数并提示；钱包私钥签名上链；冷却失败显示中文提示 |
| `UserPage.vue` | 调 `fetchUser(id)` 展示资料与钱包；未绑定钱包显示“尚未绑定钱包地址 / 注册并绑定钱包后即可发帖”；调 `fetchPostsByAuthor` 展示该用户链上帖子；已删除用户 404 提示 |
| `MessagesPage.vue` | 私信会话列表 + 回复通知列表（按通知 `kind` 显示“评论了你的帖子”/“回复了你的评论”等文案，可单条/全部已读）；未登录被守卫拦截 |
| `ChatPage.vue` | 与 `peerId` 的私信对话，发送/读取；进入时标记对方消息已读并刷新未读状态 |
| `FeedbackPage.vue` | 提交反馈（内容 + 选填联系方式），查看“我的反馈”列表与管理员回复、状态（PENDING/REPLIED） |
| `LoginPage.vue` | 输入私钥（或从注册成功后的 `pending` 私钥自动带入）；请求 nonce → 本地 ethers 签名 → `/auth/login`；成功后 `setAuthSession(token,user,privateKey)` 并跳转 `redirect` 或 `/` |
| `RegisterPage.vue` | 姓名 + 邀请码；成功后展示钱包地址与私钥（仅一次）、提示保存；可带私钥去登录页（`setPendingLoginKey`） |
| `AdminLoginPage.vue` | 管理员账号密码登录，存 `forum_admin_token`（及管理员名 `forum_admin_name`），进入 `/admin` |
| `AdminDashboard.vue` | 见下节 |

### 8.6 管理后台 `AdminDashboard.vue`

- 布局：暗色左侧栏 `.admin-side` + 主区 `.admin-main`；侧栏包含品牌、三个 `role="tab"` 分区按钮（`.side-item`，活动状态 `.active`）：
  1. `activeTab === 'content'`：**内容与发布**（计数 = `posts.length`）
  2. `activeTab === 'moderation'`：**举报与反馈**（计数 = `pendingModerationCount`，有待办时 accent）
  3. `activeTab === 'users'`：**用户与白名单**（计数 = `stats.total`）
- 主区：`.admin-top` 标题与返回/退出按钮；`.admin-stats` 四个 KPI 指标（用户总数/已注册/未注册/链上帖·待处理）；内容区使用 `v-show` 切换三个分区，避免长页面。
- 内容与发布（`content`）：7:5 非对称两栏 `.admin-workspace-grid`；左侧为链上帖子列表（`fetchAdminPosts`）与置顶操作；右侧/上方为快捷发布区 `composeMode`（`notice` 公告 / `poll` 投票），公告表单含 `#notice-title`；投票选项 2–6、结束时间；发布成功刷新链上列表。
- 举报与反馈（`moderation`）：举报列表支持 `reportStatus`（ALL / PENDING / RESOLVED / IGNORED）、`reportKeyword` 搜索、每页 `REPORT_PAGE_SIZE = 8`；反馈列表支持 `feedbackStatus`（ALL / PENDING / REPLIED）、`feedbackKeyword` 搜索、每页 `FEEDBACK_PAGE_SIZE = 5`；各有处理/回复操作。
- 用户与白名单（`users`）：`keyword/userRole/userRegistered/userActive` 筛选、每页 `USER_PAGE_SIZE = 10`；表格 `.table-layout: fixed` + `<colgroup>`，列宽 30/58/122/96/56/335/58/64/134/86（合计用于 1360 内容宽），42 位钱包地址完整显示；新增/编辑使用 Element Plus 弹窗与表单；统一邀请码 `bulkCode`；删除需确认。
- 看帖弹窗：原生 `<dialog ref="postDialogRef">` + `showModal()`，包含帖子正文、链上信息、投票结果、评论列表、评论回复框 `#admin-comment-input`、回复目标 `replyTarget`；Esc/遮罩/关闭按钮均可关闭并同步状态。
- `.admin-main` 子元素统一 `max-width: 1360px` 居中，宽屏（如 2300px）不再出现中部极宽空白；相关表格列宽与分页位置已对齐。
- 所有后台接口通过 `api/admin.js` 的 `adminHttp` 带管理员 token；登录过期会跳回登录页。

### 8.7 组件、工具与测试选择器

- `AppIcon.vue`：24×24 viewBox、`stroke-width="1.5"`、`stroke-linecap/linejoin="round"`，包含图标名：`arrow-left, arrow-right, plus, message, send, chevron-down, file, brand-link, thumb-up, thumb-down, user, feedback, logout, login, close, lock, shield, check, chevron-right, pin, flag, users`。新增图标请沿用 1.5px 线宽风格。
- `ReportDialog.vue`：原生 `<dialog class="app-dialog report-dialog" closedby="any">`，`v-model` 控制开关，`showModal()`/`close()`；举报原因单选 `['垃圾广告','人身攻击','违法违规','虚假信息','其他']`，补充说明可填；提交 `submitReport({ targetType, postId, commentId, reason, detail })`；成功提示“举报已提交，管理员会尽快处理”。
- `utils/format.js`：`formatDateTime`（`YYYY-MM-DD HH:mm`）、`formatShortTime`（当天 `HH:mm`、昨天 `昨天 HH:mm`、其他 `MM-DD`）、`formatDate`、`shortAddress`（前 8 + 后 4）、`utf8Bytes`、`hasAdminBadge(role)`（`甲方评审人员` 或 `管理员`）。
- 自动化测试依赖的选择器/ID（改动时保留或同步更新测试脚本）：`#notice-title`、`#admin-comment-input`、`#comment-input`、`#post-title`、`#post-content`；`.side-item` 分区按钮；`.app-dialog`/`.app-dialog-card`；`.account-menu`；顶栏 `.nav-badge`；`.post-card`/`.post-title`/`.pager` 等。Element Plus 输入框需用原生 setter + `input` 事件驱动。

### 8.8 V3 视觉与交互规范（改前端必读）

- **设计主题**：V3「纸本期刊 · 存证铭牌」—— Apple HIG 秩序感、去装饰化；铝灰桌面 `#f5f5f7`，白纸卡片 `#ffffff`，墨色 `#1d1d1f`（主按钮/标题），唯一彩色 `#0071e3`（只给链上状态、链接、选中、未读提示；hover `#0066cc`、active `#0058b0`、tint 7%/13%）。
- **关键 CSS 变量**（`style.css :root`）：`--ink/-2/-3/-4`、`--bg`、`--surface`、`--surface-subtle`、`--surface-muted`、`--line` 等；圆角 `--radius-panel/card:16px`、`--radius-control:10px`、`--radius-tag:6px`、`--radius-pill:980px`；阴影 `--shadow-card/hover/float`；动效单曲线 `--ease: cubic-bezier(0.22, 1, 0.36, 1)` 与 `--dur-fast/menu/leave/enter: 160/180/140/260ms`；字体 `--font-sans`（-apple-system/PingFang SC 等）、`--font-mono`（JetBrains Mono/SF Mono 等）。
- **禁止回退的旧 AI 拼贴风**：渐变胶囊按钮、顶部白高光伪元素、蓝色扩散彩影、紫色标签（`#f3e8ff/#7e22ce`）、卡片右上悬垂蓝块、全站 999px 胶囊堆叠、弹簧过冲曲线、关闭按钮旋转 90deg。V3 已统一：极淡边界 + 柔散微影；板块为文字底线 Tab；普通帖收进发丝线分组白纸容器；置顶帖单独重点卡 + 左侧 3px 蓝线；顶栏毛玻璃 `rgba(245,245,247,.8)` + `backdrop-filter: blur(20px)`；投票为底衬式进度条；存证为三栏等宽铭牌。
- **排版细节**：数字用等宽/tabular-nums；图标统一 1.5px 线宽；间距尽量落在 4px 网格；中文严格断行 `line-break: strict`；无障碍：skip-link、原生 `<dialog>`、`showModal()`、`:focus-visible` 焦点环、`closedby="any"`、以及所有位移/翻转动效放入 `prefers-reduced-motion` 媒体查询降级。
- **样式文件职责**：`style.css` 是主源；`extra.css/auth.css/admin.css` 是后加载覆盖层。改样式时优先改 `style.css` 令牌与公共类，谨慎修改叠加层，避免误删其他页面依赖的类（如 `.me-area`、`.account-menu`）。
- **验证习惯**：改完前端后运行 `npm run build`；用无头 Edge + CDP（见第 11 节）实际打开首页/详情/后台截图，检查 1440 宽与 2300 宽两种视口下的对齐、翻页列宽、空窗/骨架、焦点环与 Esc 关闭弹窗。

---

## 9. 核心业务流程（端到端）

### 9.1 注册（白名单邀请）

1. 用户进入 `/register`，填姓名 + 邀请码（当前 `admin`）。
2. `POST /api/auth/register` → `AuthService`：按 `customer_name` 查 `customer_whitelist`，要求存在、`invite_code` 匹配、`registered=0`，且 `customer_account` 尚无钱包。
3. 后端生成新钱包，写 `customer_account.wallet_address`；调用合约 `setAllowed(wallet,true)` 并从管理员账户转 `1 ETH`（`faucet-eth`）给新钱包；白名单置 `registered=1`、写 `registered_at`。
4. 返回钱包地址与私钥（仅此一次响应，不入库）；前端展示并提示保存，同时可 `setPendingLoginKey(privateKey)` 带私钥跳 `/login`。
5. 若链节点不在线，注册应失败并回滚/不提交 DB（`registerWallet` 依赖链上授权成功）。

### 9.2 钱包签名登录

1. `/login` 输入私钥（或 pending 自动带入）；`POST /api/auth/nonce` 传钱包地址 → 返回 5 分钟有效的 message（含随机码）。
2. 前端用 `ethers.Wallet(privateKey)` 在本地对 message 签名（私钥不上传）。
3. `POST /api/auth/login` 传地址 + 签名 → 后端 web3j 验签，核验该地址对应 `customer_account` 且状态启用 → 写 `user_session`（7 天）→ 返回 token 与用户信息。
4. 前端 `setAuthSession(token, user, privateKey)`：token 写 localStorage，私钥写 sessionStorage（`forum_sign_key`）；`App.vue` 加载 `loadCurrentUser()`，顶栏显示头像/姓名/未读；后续链上写操作从 sessionStorage 取私钥签交易。

### 9.3 发帖与评论/回复

- 发帖：前端校验标题/正文 UTF-8 字节（≤150 / ≤4500）→ 从 sessionStorage 取私钥构造 Wallet → `createPost(category,title,content)` 上链 → 等待 receipt 后跳详情/刷新；若 30s 内重复发帖，合约 revert `post too frequent`，`chainErrorMessage` 给中文提示。
- 直接评论：`addComment(postId,content)`（≤1500 字节），10s 冷却。
- 回复评论：详情页点某条评论“回复” → `replyTarget` 设为目标 → 输入框上方显示“回复 @某人：摘要”，按钮变为“签名并回复” → `addCommentWithReply(postId,content,replyToId)`。
- 展示：`getComments(postId)` 返回所有评论，前端根据 `replyToId` 找到父评论渲染引用块（“回复 @某人：原文摘要”）；每条评论支持赞/踩/回复/举报。
- 通知：后端 `ChainEventListener` 2 秒内监听 `CommentAdded`，按第 7.4 节写 `POST_COMMENT` 给帖作者、`COMMENT_REPLY` 给父评论作者（去重，跳过本人，帖作者优先只收 `POST_COMMENT`）。

### 9.4 点赞与点踩

- 前端 `reactPostOnChain(postId, 'like'|'dislike')` → 合约 `likePost`/`dislikePost`；同一态度再点取消，赞踩互斥；评论同理 `reactCommentOnChain`。
- 卡片只显示赞数（及评论数）；详情页操作栏和评论显示赞/踩两数；未登录点击引导登录；未在白名单会 revert `not registered`。
- 数据只在链上，不写业务 DB；`postReaction`/`commentReaction` 用于当前用户高亮。

### 9.5 社区投票

- 仅管理后台发布：`POST /api/admin/polls` → 后端 `ChainService` 用 admin 私钥调用 `createPollPost(title, content, options[2..6], endTime)`，帖子归分类 `5`（公告通知），`isPollPost=true`；结束时间必须晚于当前链上时间。
- 普通用户在详情页点击选项 → `vote(postId, optionIndex)`；每人一票不可改；按合约区块时间截止，过期后 revert `poll ended`。
- 前端展示各选项票数/百分比与总票数（`getPollResults`/`getPoll`），当前用户选择用 `getPollVoterChoice` 标记；`pollPercent` 由票数/总票数计算（总票数 0 时按 0% 处理）。

### 9.6 举报与反馈

- 举报：详情页帖子/评论的“举报”按钮打开 `ReportDialog`（原生 dialog）→ 选原因 + 补充说明 → `POST /api/reports`（带用户 token，后端由 token 取 `reporter_id`）→ 写 `content_report`；管理后台「举报与反馈」按状态筛选/搜索/分页，标 `RESOLVED` 或 `IGNORED`；链上内容不删除。
- 反馈：顶栏头像悬停菜单 → 意见反馈 → `/feedback` 提交（`POST /api/feedback`，用户 token）→ `FeedbackPage` 查 `/api/feedback/mine`；管理员在后台列表回复（`PUT /api/admin/feedback/{id}/reply`）→ 用户侧显示 `admin_reply` 与状态 `REPLIED`。

### 9.7 私信与通知

- 用户在 `UserPage` 或消息页进入会话；`MessagesPage` 拉 `/messages/conversations?userId=` 与 `/notifications?userId=`、`/messages/unread?userId=`；顶栏未读总和（消息 + 回复通知）每 10 秒刷新一次。
- `ChatPage` 拉 `/messages/{peerId}?userId=`，发送 `POST /messages/{peerId}`（body 含 senderId 与 content）；后端写入 `direct_message` 并在读取对话时标记接收消息已读。
- 回复通知单条/全部已读后刷新未读；`kind` 区分 `POST_COMMENT` 与 `COMMENT_REPLY` 文案。

### 9.8 管理后台操作与链上代签

- 登录后进入 `/admin`，`AdminDashboard` 并发加载 `fetchAdminPosts()`（读链）、`adminFetchUsers()`、`adminFetchReports()`、`adminFetchFeedback()`（读 DB）。
- 公告：填标题/正文/是否置顶 → `POST /api/admin/announcements` → 后端用 admin 私钥签 `createPost(5, title, content)`，如置顶再 `setPinned`；成功后刷新链上帖子与首页。
- 投票：填标题/说明/2–6 选项/结束时间 → `POST /api/admin/polls` → 后端签 `createPollPost`；`ChainService.sendAdminTransaction` gasLimit 2.5M。
- 置顶：行内按钮 → `PUT /api/admin/posts/{id}/pin` → 后端签 `setPinned`。
- 评论/回复：看帖弹窗内 `#admin-comment-input` + 可选 `replyTarget` → `POST /api/admin/posts/{postId}/comments` → 后端签 `addCommentWithReply`（管理员地址在合约冷却中豁免）；通知由事件监听器生成。
- 白名单/用户：增删改查 DB；修改钱包地址会 best-effort 同步链上 `allowed`；删除会级联清理关联表并禁用链上钱包；统一改邀请码只影响未注册白名单。

---

## 10. 本地运行、重启与恢复手册

### 10.1 当前机器环境（已核实）

- Windows + PowerShell 7；项目主副本在桌面 `软件设计基础\软件项目开发\blockchain-forum`；WorkBuddy/Agent 的命令工具为 PowerShell（不要用 Bash 语法）。
- MySQL 服务 `MySQL57`，数据目录随本机安装；PHP/其他不需要。
- 本机 Maven 的 `~/.m2` 部分 AWS SDK 元数据写入会 AccessDenied，但依赖 jar 已缓存，**必须加 `-o` 离线构建**。
- Node 路径若不在 PATH，使用完整路径 `D:\Devlop\nodejs\npx.cmd` 等。
- 当前日志目录约定：`%TEMP%\forum-run\`（如 `hardhat-start.log`、`server-start.log`、`vite-start.log`），启动脚本若存在以实际为准；端口检查见下。

### 10.2 正常启动顺序

1. **MySQL**：确认服务运行（`Get-Service MySQL57` 或在服务管理器查看）；库不存在/需恢复时用当前 dump 导入：
   ```powershell
   & 'D:\mysql\mysql-5.7.36-winx64\bin\mysql.exe' -uroot -proot -e 'CREATE DATABASE IF NOT EXISTS forum_demo DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;'
   Get-Content -Raw -Encoding UTF8 'docs\sql\forum_demo_full.sql' | & 'D:\mysql\mysql-5.7.36-winx64\bin\mysql.exe' -uroot -proot --default-character-set=utf8mb4 forum_demo
   ```
   （导入前注意 PowerShell 管道编码；如遇中文乱码，用 `cmd /c "mysql ... < docs\sql\forum_demo_full.sql"` 并确保客户端字符集 utf8mb4。）
2. **Hardhat 节点**（新终端保持运行）：
   ```powershell
   Set-Location -LiteralPath 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\chain'
   npx hardhat node
   ```
3. **部署 + 种子恢复**（另一个终端，节点运行中）：
   ```powershell
   Set-Location -LiteralPath 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\chain'
   npx hardhat run scripts/deploy.js --network localhost
   node scripts/rebootstrap.cjs
   ```
4. **后端**：可用 IDEA 运行 `ForumServerApplication`，或命令行启动 jar（先按第 10.4 节打包）：
   ```powershell
   & 'D:\Devlop\bin\java.exe' -jar 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\forum-server\target\forum-server-0.0.1-SNAPSHOT.jar'
   ```
5. **前端**：
   ```powershell
   Set-Location -LiteralPath 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\forum-web'
   npm run dev
   ```
6. 打开 `http://127.0.0.1:5173/#/`；后台 `http://127.0.0.1:5173/#/admin/login`。

### 10.3 Hardhat 重启后的恢复（最常用）

Hardhat 是内存链，关进程/重启电脑后链上全部清空（帖子、评论、白名单/gas、公告、投票、置顶、赞踩都会丢）。MySQL 账户数据不受影响。

```powershell
Set-Location -LiteralPath 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\chain'
npx hardhat run scripts/deploy.js --network localhost
node scripts/rebootstrap.cjs
```

- `rebootstrap.cjs` 读取 `docs/wallets_20_users.txt`：用 Hardhat #0 私钥 + `ethers.NonceManager` 对 20 个用户钱包重新 `setAllowed` 并各补 1 ETH；如果 `postCount == 0`，按脚本内 `POSTS`（10 篇）和 `COMMENTS`（14 条，作者不重复以避开冷却）重建演示数据。
- 不会重建：管理员公告、社区投票、置顶状态、赞踩、管理员/用户额外评论（如 #15+）。需要时在后台重新发公告/投票/操作置顶/评论。
- 重建后链上种子评论 id 仍为 1–14；清理旧链遗留通知：
  ```sql
  USE forum_demo;
  DELETE FROM reply_notification WHERE comment_id > 14;
  ```
- 若 `postCount > 0`，`rebootstrap.cjs` 只做白名单/补 gas，不会重复造帖。重启后端以避免缓存/游标指向旧链块（建议顺序：链恢复 → 重启后端 → 刷新前端）。
- `docs/wallets_20_users.txt` 是 rebootstrap 的输入；如果改了桌面密钥文本，必须同步该副本。

### 10.4 构建与打包命令

**前端**（在 `forum-web` 下）：

```powershell
npm run build
```

- 产物写入 `forum-web/dist`；当前预期仅有大 chunk 警告（CSS ~435kB、JS ~1.5MB），非错误。

**后端**（在 `forum-server` 下；**先停止正在运行的后端进程**，否则 jar 被占用打包失败）：

```powershell
& 'D:\Devlop\bin\java.exe' -Dfile.encoding=UTF-8 -classpath 'D:\Devlop\apache-maven-3.9.16\boot\plexus-classworlds-2.11.0.jar' '-Dclassworlds.conf=D:\Devlop\apache-maven-3.9.16\bin\m2.conf' '-Dmaven.home=D:\Devlop\apache-maven-3.9.16' '-Dmaven.multiModuleProjectDirectory=C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\forum-server' org.codehaus.plexus.classworlds.launcher.Launcher -B -o -q -DskipTests package
```

- 若本机 `mvn.cmd` 可直接用，也可在 `forum-server` 目录执行 `mvn -o -q -DskipTests package`；失败时优先用上面的完整 Launcher 命令。
- 合约：`cd chain && npx hardhat compile && npx hardhat test`。

**端口与进程检查**：

```powershell
Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue |
  Where-Object { $_.LocalPort -in 3306,8545,8080,5173 } |
  Sort-Object LocalPort | Select-Object LocalPort,OwningProcess
```

需要停止进程时先确认 PID 对应服务（`Get-Process -Id <pid>`），不要误杀无关进程；改完后端源码后必须重启后端，改完前端源码 Vite 热更新（构建产物用于 D 盘同步/预览）。

### 10.5 与 `D:\JavaProject\blockchain-forum` 同步规则

主副本改完后，至少同步以下内容到 D 盘备份（保留 D 盘已有的 `node_modules` 等大目录，不要整目录粗暴覆盖）：

- `chain/`：`contracts/`、`scripts/`、`test/`、`hardhat.config.js`、`package.json`、`package-lock.json`、`deployment.json`（不复制 `node_modules`、`artifacts`、`cache`）。
- `forum-server/`：`pom.xml`、`src/`（可另复制最新 `target/forum-server-0.0.1-SNAPSHOT.jar`，若 D 盘也用于启动）。
- `forum-web/`：`package.json`、`package-lock.json`、`index.html`、`vite.config.js`、`src/`、`public/`、`dist/`（不复制 `node_modules`）。
- 根文档与数据：`README.md`、`HANDOFF.md`、`GEMINI.md`、`PROJECT_ANALYSIS.md`、`docs/`（`wallets_20_users.txt`、`sql/forum_demo_full.sql`）。
- 同步后校验：对比关键文件 MD5/哈希（至少 `PROJECT_ANALYSIS.md`、`GEMINI.md`、`docs/sql/forum_demo_full.sql`、前端 `dist/index.html` 与主 JS/CSS）确保两边一致。

### 10.6 彻底重置为初始未注册状态（危险操作，先备份）

仅在需要重新走 20 人注册演示时使用；不要删除 `SYS-ADMIN`（id 25）和 `admin_account`：

```sql
USE forum_demo;
UPDATE customer_account SET wallet_address=NULL, password_hash='', last_login_at=NULL WHERE id <= 20;
UPDATE customer_whitelist SET registered=0, registered_at=NULL, invite_code='admin';
TRUNCATE TABLE login_nonce;
TRUNCATE TABLE user_session;
TRUNCATE TABLE reply_notification;
TRUNCATE TABLE content_report;
TRUNCATE TABLE feedback;
TRUNCATE TABLE admin_session;
```

随后重启链、`deploy.js`，逐个用 `/api/auth/register` 注册并生成新钱包/更新密钥文本；当前正常接手一般**不需要**执行此步骤。

---

## 11. 测试与验证

### 11.1 自动化/构建基线

- 合约测试：`cd chain && npx hardhat test` → **7 passing**，覆盖：
  1. 仅白名单可发帖；
  2. 帖子/评论上链、最新优先、分类计数、作者计数；
  3. 评论回复 `addCommentWithReply` 与 `getCommentReplyInfo`、非法 replyTo 拒绝；
  4. 仅管理员置顶/取消置顶；
  5. 赞/踩切换互斥、评论赞、发帖 30s/评论 10s 冷却；
  6. 管理员投票、重复投票/非法选项/过期拒绝；
  7. 合约无 update/edit/delete/remove 函数。
- 前端构建：`cd forum-web && npm run build` 成功，仅 chunk 大小警告。
- 后端构建：离线 `-o` Maven package 成功（见 10.4）。

### 11.2 手工/接口验证清单

1. 四端口均在监听；`GET http://127.0.0.1:8080/api/users/by-wallet?address=...` 返回正常；首页加载 10 篇种子帖、板块计数正确（总 10，公告 0）。
2. 管理后台登录 `admin/admin123` → 用户与白名单区显示总数 21（20 已注册 + 李佳炜未注册；不含 SYS-ADMIN）、分页 1/3、筛选/搜索生效、翻页后各列位置一致。
3. 举报与反馈：3 条举报（1 PENDING、2 RESOLVED）、2 条反馈（REPLIED）；筛选 ALL/PENDING/RESOLVED/IGNORED 与关键词搜索、分页正常；回复反馈后用户侧可见。
4. 内容与发布：公告发布 / 投票发布（gasLimit 足够）/ 置顶切换成功后首页与详情同步；看帖弹窗原生 `<dialog>` 可 Esc/遮罩/按钮关闭，评论回复框可用。
5. 普通用户：从 `docs/wallets_20_users.txt` 取任一用户私钥 → 登录 → 发帖（≤150/4500 字节校验）→ 评论/回复（检查 10s 冷却中文提示）→ 点赞/点踩/投票 → 举报 → 反馈 → 个人主页/消息页；被回复评论作者在 2 秒左右收到 `COMMENT_REPLY` 通知；帖作者收到 `POST_COMMENT`，同一人不重复。
6. 未登录/未注册用户无法执行写操作，前端引导登录，合约层拒绝 `not registered`。
7. 首页骨架屏在慢速网络下可见，空板块有 `.empty-block`，翻页后页面滚动到顶部且各页数据区起点对齐；无控制台未捕获错误。

### 11.3 浏览器自动化（无头 Edge + CDP）

- 本机历史测试方式：启动 Edge headless（`--headless=new`、独立 profile 如 `%TEMP%\edge-cdp-profile-v4`、`--remote-debugging-port=9222`）→ Node 22 使用内置 WebSocket 走 CDP `Runtime.evaluate` / `Page.captureScreenshot` / `Input.dispatchMouseEvent`。
- 之前会话的工具位于 `C:\Users\Administrator\AppData\Local\Doubao\User Data\Profile 1\.doubao\agent_mode\workspace\.sessions\38460559739082242\agents\m_0cwri6W3FsA\tools\`（`shot.mjs`、`eval.mjs`、`login.mjs` 等，未必对其他 Agent 可见；如不可用，按 CDP 协议自行实现或用 Playwright/Edge remote debugging）。测试后关闭 9222 端口进程。
- CDP 注意：Element Plus 输入框用原生 `HTMLInputElement.prototype.value` setter + `input` 事件；Vue 过渡会延迟元素挂载，操作前 `waitFor`；用户 token（`forum_auth_token`）与管理员 token（`forum_admin_token`）不同 key 可并存；真实 `:hover` 用 `Input.dispatchMouseEvent mouseMoved`；测试临时文件不要留在项目内。
- 历史截图存放在 `C:\Users\Administrator\Desktop\软件设计基础\前端优化预览\after\`：`home-v4.png`、`admin-content-v4.png`、`admin-moderation-v4.png`、`admin-users-v4.png`、`messages-v4.png`、`admin-users-compact.png`、`admin-users-wide.png`；旧 `admin-users-aligned-p1/p2.png` 为中间态，已被 v4 替代。

---

## 12. 最近改动史（供追溯）

1. **V3 视觉改版「纸本期刊 · 存证铭牌」**：重写前端样式层与模板——曜石黑主按钮 `#1d1d1f`、蓝色只做链上/链接/选中/未读；去渐变/彩影/紫标签；毛玻璃顶栏、文字底线板块 Tab、置顶重点卡、底衬投票条、硬件铭牌存证；后台改暗色侧栏 + 三工作区 + KPI 竖线栏；看帖/举报弹窗改原生 `<dialog>` + `showModal()`；加入 `prefers-reduced-motion`、`:focus-visible`、skip-link；无头浏览器截图验收。
2. **首页列表降噪 + 加载与空窗**：移除卡片“举报/查看详情”按钮与报头小字；精简导语；板块 Tab 显示等宽计数（新增 `fetchBoardCounts`）；骨架屏 `.sk-sheet`、空态 `.empty-block`、分页左侧“共 N 篇”。
3. **回复通知缺口修复**：合约新增 `getCommentReplyInfo(commentId)` 返回 `(author, replyToId)`；后端 `ChainEventListener` 双写 `POST_COMMENT`（帖作者）与 `COMMENT_REPLY`（父评论作者），跳过本人与重复；DB `reply_notification` 加 `kind` 列、唯一键改 `uk_rn_user_comment(user_id, comment_id)`；消息页按 `kind` 显示不同文案；重导 `docs/sql/forum_demo_full.sql`。
4. **后台列表增强**：举报/反馈状态筛选 + 关键词搜索 + 分页（8/5 条每页）；用户区关键词 + 角色/注册/账号状态筛选 + 每页 10 人；`pendingModerationCount` 联到侧栏与 KPI。
5. **后台对齐修复**：三张表 `table-layout: fixed` + `<colgroup>`（users 列宽 30/58/122/96/56/335/58/64/134/86，地址列 335px 完整显示 42 位地址）；`.admin-main` 子元素 `max-width:1360px` 居中；1440 与 2300 宽视口验证翻页列位置一致、无中部大片空白。
6. **文档同步**：本文档首次系统梳理；`GEMINI.md` 更正过时运行态与功能描述并指向本文档；`HANDOFF.md`/`README.md` 顶部加入指向说明。链与 DB 恢复为 10 帖 / 14 评论 / 14 条种子通知，D 盘同步保持一致。

---

## 13. 已知限制、技术债与坑（接手必读）

### 13.1 运行环境类

1. **Hardhat 内存链不持久**：节点重启/关机即清空；恢复必须 `deploy + rebootstrap`，并清 `reply_notification.comment_id > 14` 的旧通知；公告/投票/置顶/赞踩/额外评论要重建。当前正常状态下链上只有 10 帖 14 评，后台公告/投票为空是预期。
2. **gasLimit**：`ChainService.sendAdminTransaction` 必须保持 2.5M 左右（投票创建实际 ~511k gas），不要调小。
3. **CORS**：`WebConfig` 方法列表缺 PUT/DELETE 会导致浏览器后台编辑/置顶/删白名单 403，Node fetch 不带 Origin 测不出来。若新增 `PATCH` 端点要确认 methods 已含 PATCH。
4. **web3j 地址前缀**：所有写 DB 的地址必须经 `normalizeHexAddress`，防止重复 `0x` 写 `char(42)` 失败。
5. **rebootstrap 的 NonceManager**：不要改回原始钱包连续发交易，否则容易出现 `Nonce too low`。
6. **Maven**：必须 `-o`；打包后端 jar 前停掉正在运行的后端进程；改合约后记得同步 ABI 包装并重启链/后端。
7. **`docs/wallets_20_users.txt` 是 rebootstrap 实际输入**；桌面密钥文本仅为查看副本，改一处要同步另一处（注意不要把 20 人私钥与 `李佳炜`/`SYS-ADMIN` 混进去；后两者不在其中）。
8. **PowerShell 环境**：不要使用 Bash 语法（`&&` 在 PS 7 可用但非必要；路径含中文用 `-LiteralPath`；写文件注意 UTF-8 编码）。

### 13.2 业务/数据类

9. **`SYS-ADMIN` 内部账户**：`customer_account.id=25`、角色“管理员”、钱包 Hardhat #0；不在白名单、后台用户列表过滤，不能删除；管理员公告/投票/评论/回复均由后端 admin 私钥代签，事件监听能通过 `findByWalletAddress` 找到它。
10. **`resolveAuthor` 顺序**：先 `/users/by-wallet` 再回退系统管理员/短地址；不要提前返回合成身份，否则真实 `SYS-ADMIN` 拿不到 `id=25` 与主页链接。修改用户资料后需要刷新页面清 `authorCache`。
11. **权限不一致（重要安全债）**：后台全部接口需管理员 token；举报/反馈需用户 token；但 `/api/messages/**` 与 `/api/notifications/**` 仍用 query/body 的 `userId`，未校验 token，理论上可越权读取他人私信/通知或标记已读。修复时需同步改前后端封装与测试（目前前端按 userId 传参）。
12. **投票不可改票/不可删除**：每人一票，`endTime` 以链上区块时间为准；前端 `ended` 可能按浏览器本地时间判断，有极小偏差，最终以 revert `poll ended` 为准；投票帖固定分类 5，前端显示在最后；无后台编辑/删除投票接口。
13. **冷却限制**：发帖 30s、评论 10s，按合约地址计；管理员地址豁免；前端只显示固定中文提示（不计算剩余秒数）；链重置后 `lastCommentAt` 清零。
14. **无帖/评论编辑删除接口**：链上不可变；举报仅记录与改状态，不删除内容。删除白名单后链上旧帖评论仍在，但作者可能只能显示短地址。
15. **删除白名单副作用**：级联删除该客户账户、私信、通知、会话、随机数，并 best-effort 禁用链上钱包；此操作不可撤销，后台需确认；编辑已注册用户钱包不会自动补 gas，改钱包链上同步失败仅 `log.warn` 不回滚 DB。
16. **注册/登录限制**：只有 `李佳炜` 当前可注册（未注册白名单）；`bindWallet` 要求原 `wallet_address IS NULL`；私钥只在注册响应出现一次，不入库；用户 token 7 天、管理员 token 24 小时；私钥在 tab 关闭后需重新输入。
17. **消息/通知的 userId**：前端调用 `fetchUnread(currentUserId)` 等必须传数据库 `customer_account.id`，不是钱包地址、不是 token；`resolveAuthor` 无 `id` 时不应发起私信/通知请求。
18. **用户端无密码**：`password_hash` 为空；只有 `admin_account` 使用 PBKDF2-SHA256 120000 次（`PasswordHashUtil`）；后台编辑用户不要误以为在改登录密码。
19. **`AdminRepository.updateCustomerAccount`** 会把 `login_name` 重写为 `wallet_<customerNo>`；不影响钱包登录，但排查旧登录名时要注意。
20. **`v_message_detail` 视图**依赖 `direct_message` 与 `customer_account` 联结；删除客户级联清理时顺序要保证视图查询不报错、外键未启用（如无 FK，清理由 repository 事务负责）。
21. **`reply_notification` 旧数据/自增**：当前 dump 中 `AUTO_INCREMENT=42811` 且有一条历史 id 3195（测试清理过），属正常；不要依赖 id 连续或 `id <= 14`，判断种子通知按 14 行内容理解即可；每次链重启后按 `comment_id > 14` 清理新链冲突通知。
22. **`POST /api/posts` 不存在**：帖子/评论写入全部直接走合约；不要为“补接口”而新增与链重复的数据源。
23. **`BOARDS` 顺序**：1,2,3,4,6,5；后台公告/投票归 5，首页 Tab 把它放最后；不要按 id 排序。
24. **用户页未注册/已删除**：未注册者显示“尚未绑定钱包地址”；已删除用户 `fetchUser` 返回 404 时页面显示错误态，不应崩溃。

### 13.3 前端工程类

25. **Element Plus 全量引入导致 bundle 偏大**（JS 1.5MB、CSS 435kB）；后续可考虑按需引入/分包，但不是当前功能问题。不要把 chunk 警告当构建失败。
26. **样式叠加层**：`style.css → extra.css → auth.css → admin.css` 顺序覆盖；不要盲删旧块（曾误删 `.me-area` 导致头像菜单消失）。改视觉先在浏览器验证 1440/2300 宽两端。
27. **自动化选择器**：改模板时保留第 8.7 节列出的 ID/类名；如必须改名，同步修改测试脚本。
28. **原生 `<dialog>` vs Element Plus**：看帖/举报弹窗为原生 `<dialog>`（浏览器支持 `closedby`，不支持时只用 `showModal`/按钮/Esc）；`AdminDashboard` 的新增/编辑用户仍用 Element Plus 弹窗，自动化测试时 `el-dialog` 关闭后 DOM 可能仍在，要用可见性判断。
29. **`ReportDialog` 只负责举报**，提交依赖登录 token；未登录时详情页应引导登录而不是打开提交。
30. **`chain/Forum.abi.json` 包装**：必须是对象含 `abi`，不能覆盖成裸数组，否则 `artifact.abi` 为 undefined，前端启动/读链报错。
31. **测试凭据**：默认私钥/管理员密码只用于本地 Hardhat 演示；不要提交到公开仓库或用于真实资产。

---

## 14. 给接手 Agent 的操作纪律与下一步建议

### 14.1 操作纪律

1. **先读后改**：接手任何需求先读本文档对应章节 + 相关源文件；不要仅凭 `HANDOFF.md` 的旧描述行动。
2. **改前备份**：改动 `forum-web/src` 或后端源码前先复制一份带时间戳的备份（例如 `backup/forum-web-src-YYYYMMDD-HHMM`），不要用 `rm -rf` 清目录；后台数据变更前 dump `forum_demo`。
3. **最小验证集**：
   - 前端样式/模板改动 → `npm run build` + 无头浏览器截图（首页、详情、后台三区、1440 与宽屏）+ 控制台无错；
   - 后端接口改动 → 离线 Maven package + 重启后端 + Node fetch/接口回归（管理员登录、用户登录、举报/反馈、通知、消息）；
   - 合约改动 → `hardhat compile && hardhat test` → 复制 ABI（保持包装）→ 重启链 `deploy + rebootstrap` → 清 `comment_id > 14` 通知 → 重启后端 → 关键链路回归；
   - 数据库结构改动 → 迁移前备份 → 更新 `docs/sql/forum_demo_full.sql` → 同步 D 盘。
4. **不要动用户数据/链上数据来配合样式验收**；除非用户明确要求重置或测试。后端修改导致重新打包前先停进程；不要误杀 3306 MySQL 服务。
5. **改完必须同步 D 盘**（规则见 10.5）并校验 MD5；同时更新 `GEMINI.md`（若事实变化）和必要文档，避免下一个接手者再踩过时信息坑。
6. **交付前检查**：服务在线（或说明未启动）、构建成功、无未处理报错、未提交临时脚本/截图到项目目录。

### 14.2 可优化方向（按优先级，供接手后与用户确认再动）

1. **安全一致性（高）**：`/api/messages/**`、`/api/notifications/**` 改为从 `Authorization` token 取当前用户（`AuthService.requireUserId`），不再信任 query/body `userId`；同步改 `api/forum.js`、`App.vue`/`MessagesPage`/`ChatPage` 调用与未读轮询；补越权测试。
2. **持久化/索引（中高）**：目前帖子/评论每次全量读链并在前端排序（`fetchPostsFromChain` 拉全部再分页），帖子多时会变慢；可考虑链下索引缓存/事件同步表（但需保持“链为唯一事实源”与可核验性，不存正文或仅作缓存）或合约级分页优化；须评估课程演示的“纯链上”卖点。
3. **前端工程卫生（中）**：`AdminDashboard.vue`（约 1600+ 行）与 `style.css`（2000+ 行）继续膨胀，可按分区拆分子组件/样式文件；Element Plus 按需引入或手动 chunk 降低 1.5MB 首包；统一 `onMounted` 加载错误提示与加载态。
4. **功能增强（中）**：`reply_notification` 支持“已读全部/单条”已有；可加评论被赞/被踩通知、私信实时轮询/WebSocket、帖子搜索（当前只有后台列表搜索，首页没有全文搜索，需要链上遍历或索引）；投票结束后的展示态明确化。
5. **可访问性/体验（低中）**：`PostList` 卡片已去掉整卡 tabindex（follow V3），可继续检查键盘顺序、`aria-live`、焦点环对比度；`ReportDialog` 的 `closedby` 兼容降级；后台长表格窄屏横向滚动样式复核。
6. **文档/测试（持续）**：把手工验证流程固化为脚本（API 回归、CDP 截图脚本放 `tools/` 不进项目）；补齐后端接口单元测试（当前主要靠手工/Node fetch + 合约测试）。

---

## 15. 快速校验清单与常用命令

```powershell
# 1) 四个端口
Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue |
  Where-Object { $_.LocalPort -in 3306,8545,8080,5173 } |
  Sort-Object LocalPort | Select-Object LocalPort,OwningProcess

# 2) 数据库表行数
& 'D:\mysql\mysql-5.7.36-winx64\bin\mysql.exe' -uroot -proot -N -e "
SELECT 'reply_notification', COUNT(*) FROM forum_demo.reply_notification
UNION ALL SELECT 'customer_account', COUNT(*) FROM forum_demo.customer_account
UNION ALL SELECT 'customer_whitelist', COUNT(*) FROM forum_demo.customer_whitelist;"

# 3) 前端源码校验/构建
Set-Location -LiteralPath 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\forum-web'
npm run build

# 4) 合约测试/编译（在 chain 目录）
Set-Location -LiteralPath 'C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum\chain'
npx hardhat compile
npx hardhat test

# 5) 读链计数（Node 20+，在 chain 目录，使用 ethers）
node -e "const {ethers}=require('ethers');const fs=require('fs');const p=new ethers.JsonRpcProvider('http://127.0.0.1:8545');const d=JSON.parse(fs.readFileSync('deployment.json'));const c=new ethers.Contract(d.address,JSON.parse(fs.readFileSync('artifacts/contracts/Forum.sol/Forum.json')).abi,p);(async()=>{console.log('postCount=',String(await c.postCount()),'commentCount=',String(await c.commentCount()))})()"

# 6) 阅读顺序建议
# PROJECT_ANALYSIS.md（本文）→ GEMINI.md → forum-web/src/views/PostList.vue / PostDetail.vue / AdminDashboard.vue
# → chain/contracts/Forum.sol → forum-server/service/ChainEventListener.java → docs/sql/forum_demo_full.sql
```

**一句话交接**：链上负责“内容和不可篡改”，MySQL 负责“账户与协作”，Spring Boot 负责“鉴权、管理代签与事件通知”，Vue 负责“直接读链 + 双数据源拼装”；改任何一侧前先确认数据归属和重启/同步规则，按第 14 节纪律执行即可平滑接手。