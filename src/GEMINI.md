# GEMINI 项目上下文：区块链论坛（blockchain-forum）

> 供打开项目的 AI 编码助手自动读取。
> **当前权威接手分析见同目录 `PROJECT_ANALYSIS.md`（2026-12-17 核对，含完整接口/表/流程/坑点）；任何修改前先读它。**
> `HANDOFF.md` 是历史交接（部分运行态/前端/通知描述已过时）；`README.md` 是面向使用者的功能说明。三者冲突时以 `PROJECT_ANALYSIS.md` 与源码为准。

## 项目位置与技术栈

- 主副本（运行/构建）：`C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum`
- 同步备份：`D:\JavaProject\blockchain-forum`（改完主副本后同步：`chain` 不复制 node_modules/artifacts/cache；`forum-server` 复制 pom.xml+src；`forum-web` 复制 package*.json/index.html/vite.config.js+src+public+dist；根文档、docs、SQL dump 一并同步）
- 链：Solidity ^0.8.24 + Hardhat 2.22 + ethers v6；RPC `http://127.0.0.1:8545`，chainId 31337，合约固定 `0x5FbDB2315678afecb367f032d93F642f64180aa3`
- 后端：Spring Boot 4.1.3 + JDK 25（`D:\Devlop`）+ Maven 3.9.16（离线 `-o`）+ JdbcClient + web3j 4.12.3 + MySQL 5.7（`forum_demo`，root/root），8080
- 前端：Vue 3.5 + Vite 8 + Vue Router（hash）+ Element Plus 2.14 + ethers v6 + Axios，5173，`/api` 代理 8080
- 启动：`cd chain && npx hardhat node` → 新终端 `npx hardhat run scripts/deploy.js --network localhost && node scripts/rebootstrap.cjs` → 启动 `ForumServerApplication` / jar → `cd forum-web && npm run dev` → `http://127.0.0.1:5173/#/`

## 账号与数据（本地演示，勿删）

- 管理员后台 `/#/admin/login`：`admin / admin123`
- 系统管理员内部用户：`customer_account` 中 `customer_no='SYS-ADMIN'`（id 25，角色管理员，钱包 Hardhat #0 `0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266`）；不在白名单、不在后台客户表（`AdminRepository.listUsers` 过滤），用于承接管理员公告/评论/回复/投票作者，**不可删除**
- 20 个原始客户全部已注册；私钥：`C:\Users\Administrator\Desktop\软件设计基础\20个用户钱包私钥.txt` 与 `docs/wallets_20_users.txt`（rebootstrap 读取后者）；当前统一邀请码 `admin`
- 白名单 `李佳炜`（id 24，CUST-2026-0021，未注册，邀请码 admin）**保留**，是当前唯一可注册对象
- 当前 DB 导出：`docs/sql/forum_demo_full.sql`（含 `reply_notification.kind` 与 `uk_rn_user_comment(user_id, comment_id)`）
- 当前链为内存链重启并 rebootstrap 后的状态：**10 篇种子帖、14 条种子评论**；公告/投票/置顶/赞踩等运行时数据如未重建则不在了（属正常）；DB 中 `reply_notification` 14 行种子通知（`kind=POST_COMMENT`）

## 核心设计/规则（详见 PROJECT_ANALYSIS.md）

- 帖子/评论/板块/置顶/点赞点踩/投票在链上；MySQL 只存账户、白名单、管理员、会话/随机数、私信、回复通知、举报、反馈；**没有 post/comment 表，`POST /api/posts` 不存在**
- 板块：1 区块链技术、2 项目开发、3 学习交流、4 校园生活、5 公告通知、6 闲聊灌水；**前端 `BOARDS` 显示顺序固定 1,2,3,4,6,5（公告通知最后）**；投票帖归分类 5，`isPollPost=true`
- 合约 `Forum.sol`：`createPost(category,title,content)`、`addComment`、`addCommentWithReply(postId,content,replyToId)`、`setPinned`、`likePost/dislikePost/likeComment/dislikeComment`（同态度点击取消，赞踩互斥）、`createPollPost(title,content,options[2-6],endTime)` onlyAdmin、`vote(postId,optionIndex)` 每人一票、`getCommentReplyInfo(commentId)` 返回 `(author, replyToId)`、`getPosts/getPostsByCategory/getPost/getComments/getPoll/getPollResults/getPollVoterChoice/...`；无修改/删除帖评论接口
- 冷却：非管理员发帖 30s、评论 10s（`post too frequent` / `comment too frequent`，管理员豁免）
- 注册：姓名+邀请码匹配 `customer_whitelist` 且 `registered=0` → 生成钱包、写 `customer_account.wallet_address`、合约 `setAllowed` + 转 1 ETH、白名单置已注册；私钥只返回一次不入库；登录用私钥对 5 分钟一次性随机消息签名，后端 web3j 验签，用户 token 7 天、管理员 token 24 小时
- 回复通知：`ChainEventListener` 每 2 秒轮询 `CommentAdded`；先给帖作者写 `POST_COMMENT`（跳过评论者本人），再调 `getCommentReplyInfo` 取 `replyToId`，若 >0 再取父评论作者写 `COMMENT_REPLY`（跳过评论者本人和已通知的帖作者）；DB 唯一键 `(user_id, comment_id)` 去重。**现在会同时通知帖作者和被回复评论作者**
- 管理后台：暗色侧栏 + 三个分区（内容与发布 / 举报与反馈 / 用户与白名单）；举报/反馈/用户列表有筛选、关键词搜索、分页（8/5/10 每页）；帖子/投票/置顶/管理员评论由后端 admin 私钥代签上链；看帖弹窗与举报弹窗为原生 `<dialog>` + `showModal()`（新增/编辑用户表单仍为 Element Plus）
- 前端视觉：V3「纸本期刊 · 存证铭牌」—— `#f5f5f7` 底 + 白卡片 + 墨色 `#1d1d1f` 主按钮，`#0071e3` 只用于链上状态/链接/选中/未读；无渐变/彩影/紫色标签；1.5px AppIcon、等宽数字、单曲线 `cubic-bezier(0.22, 1, 0.36, 1)` 与 reduced-motion；样式加载顺序 `style.css → extra.css → auth.css → admin.css`（叠层覆盖，勿盲删旧块）
- 首页：报头无小字、板块文字底线 Tab + 等宽计数、置顶重点卡、普通帖发丝线分组、骨架屏与空态、底部分页带“共 N 篇”；卡片无举报/查看详情按钮
- 普通用户详情页：投票底衬进度条、链上存证铭牌 + 核验、赞/踩/举报栏、评论赞/踩/回复/举报、回复引用块；未登录提示登录
- 反馈入口：顶栏头像悬停菜单 → 个人主页 / 意见反馈 / 退出；`/#/feedback` 需登录，提交并查看“我的反馈+管理员回复”
- 举报组件：`src/components/ReportDialog.vue`，存 `content_report`；反馈表 `feedback`
- 测试依赖选择器：`#notice-title`、`#admin-comment-input`、`#comment-input`、`#post-title`、`#post-content`、`.side-item`、`.app-dialog`、`.account-menu`、`.nav-badge` 等，改模板时保留

## 必须知道的坑

- Hardhat 是内存链：节点重启后链上全部清空；恢复 `deploy.js` + `rebootstrap.cjs`，然后清 `DELETE FROM reply_notification WHERE comment_id > 14;`，再到后台重发公告/投票（置顶/赞踩/评论也会丢）。DB 账户不用重置。重启链后建议重启后端。
- `ChainService.sendAdminTransaction` gasLimit 必须保持 2.5M（投票创建实际 ~511k，曾因 500k 失败）
- `WebConfig` CORS allowedMethods 必须含 GET/POST/PUT/PATCH/DELETE/OPTIONS（曾因只允许 GET/POST/OPTIONS 导致浏览器后台 PUT 403）
- `ChainService.normalizeHexAddress` 防 web3j `Credentials.getAddress()` 重复 0x 写 char(42) 失败；rebootstrap 用 `ethers.NonceManager`
- `src/chain/forum.js` 的 `resolveAuthor` 必须先 `/users/by-wallet` 查真实用户（`SYS-ADMIN` 因此拿到 id=25），失败才回退合成管理员/短地址；改用户资料后刷新页面清 `authorCache`
- `App.vue` 顶栏已登录头像悬停菜单 `.account-menu`；不要误删 `.me-area`/`.account-menu` 样式
- `Forum.abi.json` 必须保持 `{ "abi": [...] }` 包装（前端使用 `artifact.abi`），不能覆盖成裸数组
- 管理接口全部需管理员 Bearer token；举报/反馈需用户 Bearer token；**`/api/messages/**` 与 `/api/notifications/**` 仍用 query/body 的 `userId`，未校验 token（已知安全债，改动需同步前后端）**
- 密码：用户端无密码（钱包签名），仅 `admin_account` 用 PBKDF2-SHA256 120000 次；`PasswordHashUtil`
- Maven 本机用离线 `-o`；打包后端 jar 前先停运行中的后端进程；构建命令见 `PROJECT_ANALYSIS.md` 10.4
- 修改合约后：`npx hardhat compile/test` → 用 artifact 覆盖 `forum-web/src/chain/Forum.abi.json`（保留包装）→ 重启链 deploy + rebootstrap → 重启后端
- 两边目录同步：Desktop 主副本与 `D:\JavaProject\blockchain-forum`；完整变更后更新 `docs/sql/forum_demo_full.sql`、本文档/`PROJECT_ANALYSIS.md` 对应内容
- 当前 mvn 离线构建 / jar / 链测试均通过；前端构建仅 chunk 大小警告（JS ~1.5MB、CSS ~435kB，Element Plus 全量引入）

## 本地测试/验证习惯

- 本机 Bash 不可用，使用 PowerShell；`curl` 不可用，接口测试用 Node 22 `fetch`；浏览器自动化用 Edge headless + Node 内置 WebSocket CDP（独立 profile，端口 9222，用完关闭）
- 管理员接口 `Authorization: Bearer <论坛管理员 token，localStorage forum_admin_token>`；用户 token 在 `forum_auth_token`（两套 key 可并存）
- 测试账号密码/私钥只用于本地 Hardhat 演示，不可用于真实资产