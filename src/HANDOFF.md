# 区块链论坛项目交接文档（HANDOFF）

> 生成时间：2026-12-15 22:26（Asia/Shanghai）
> 用途：让接手本项目的其他 Agent 在不阅读全部历史对话的情况下，完整理解项目现状、需求演化、架构设计、实现细节、启动方式、测试结果和已知坑点。
> 对话语言：中文；用户偏好直接、简洁、可运行、可验证，UI 偏苹果风格。
>
> **⚠️ 历史文档提示（2026-12-17）：本文档保留早期开发细节与踩坑记录，但多条“当前状态/前端布局/回复通知/后台分页”描述已过时。接手请先读最新权威分析 [`PROJECT_ANALYSIS.md`](./PROJECT_ANALYSIS.md)；与本文冲突处，以 `PROJECT_ANALYSIS.md` 与当前源码为准。**
>
> 已过时要点：① 当前链上为重启后 10 帖 14 评论（旧文写 12 帖 15 评论及公告/投票/赞踩）；② 回复通知已同时写 `POST_COMMENT`（帖作者）与 `COMMENT_REPLY`（被回复评论作者），唯一键为 `(user_id, comment_id)`，不再只是“仅通知帖作者”；③ 管理后台改为暗色侧栏 + 三个工作台分区，列表带筛选/搜索/分页，看帖与举报弹窗为原生 `<dialog>`；④ 前端已完成 V3「纸本期刊 · 存证铭牌」改版（黑主按钮、蓝色仅链上/选中、无渐变/紫标签/彩影）；⑤ `admin-main` 限宽 1360px 居中，三张表 `table-layout: fixed` + `<colgroup>` 列宽对齐；⑥ `resolveAuthor` 优先通过 `/users/by-wallet` 解析 `SYS-ADMIN`（id=25），仅失败才回退合成身份。

---

## 1. 项目位置与当前运行状态

### 1.1 目录

| 用途 | 路径 |
|---|---|
| **主开发/运行副本（IDEA 打开、Vite 从这里启动）** | `C:\Users\Administrator\Desktop\软件设计基础\软件项目开发\blockchain-forum` |
| 源码同步备份（不含 node_modules/artifacts/cache） | `D:\JavaProject\blockchain-forum` |
| 20 个用户钱包密钥文本（桌面，用户直接查看） | `C:\Users\Administrator\Desktop\软件设计基础\20个用户钱包私钥.txt` |
| 项目内密钥副本（`rebootstrap.cjs` 读取此文件） | `<项目>/docs/wallets_20_users.txt` |
| 数据库导出 | `<项目>/docs/sql/forum_demo_full.sql` |
| 当前会话记忆/日志 | `C:\Users\Administrator\WorkBuddy\2026-12-15-09-25-26\.workbuddy\memory\2026-12-15.md` |
| 项目说明 | `<项目>/README.md` |

> `C:\Users\Administrator\WorkBuddy\2026-12-15-09-25-26\blockchain-forum.zip` 是早期快照，可能不是最新版本，不要拿它覆盖现有源码。
> 每次修改 Desktop 副本后，都同步到了 `D:\JavaProject\blockchain-forum`；接手后如继续修改，请两边同步（chain 不复制 node_modules/artifacts/cache，server 复制 pom.xml 和 src，web 复制 package*.json/index.html/vite.config.js 和 src，docs/sql 和 README 也同步）。

### 1.2 服务与端口

| 服务 | 端口 | 启动方式 |
|---|---|---|
| Hardhat 本地链（内存链） | 8545 | `cd chain && npx hardhat node` |
| Spring Boot 后端 | 8080 | IDEA 运行 `ForumServerApplication` 或 `java -jar forum-server/target/forum-server-0.0.1-SNAPSHOT.jar` |
| Vite 前端（`/api` 代理到 8080） | 5173 | `cd forum-web && npm run dev`，访问 `http://127.0.0.1:5173/#/` |
| MySQL | 3306 | 库 `forum_demo`，`root / root`（MySQL 5.7.36 位于 `D:\mysql\mysql-5.7.36-winx64\bin`） |

**最近一次核对（2026-12-15 22:26）**：5173 / 8080 / 8545 均返回 200。
- 链与后端是本会话后台任务启动的（可能随会话/电脑关闭而消失）；Vite 是用户在 IDEA 里启动的进程。
- 本机重启后所有内存链数据丢失，按第 4 节步骤重启并 `deploy + rebootstrap`。

### 1.3 当前数据快照

**数据库 `forum_demo`**：
- `customer_account`：22 行 = 原始 20 位白名单客户（全部已注册并绑定钱包） + 用户后来在后台手工新增的 `李佳炜`（id=24，CUST-2026-0021，未注册、钱包为 NULL） + 内部系统管理员 `SYS-ADMIN`（id=25，姓名“系统管理员”，角色“管理员”，钱包 `0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266`，不在白名单、不在后台客户列表显示）。
- `customer_whitelist`：21 行（20 位原始客户 registered=1 + 李佳炜 registered=0），邀请码全部为 `admin`。
- `admin_account`：1 行，`admin / admin123`。
- `content_report`：3 条（id1 帖子#1 张伟举报 PENDING；id2 评论#2 张伟举报 RESOLVED；id3 评论#1 李娜举报 RESOLVED）。
- `feedback`：2 条（张伟“按点赞数排序”建议、李娜“夜间模式和按点赞数排序”建议，均 REPLIED 并有管理员回复）。
- `reply_notification`：14 条（来自 rebootstrap 种子 14 条评论；新增 `kind` 字段 `POST_COMMENT` / `COMMENT_REPLY`，唯一键 `(user_id, comment_id)`，允许同一评论分别通知帖作者与被回复评论作者）。
- `direct_message`：5 行（原始演示私信种子）。
- `user_session` 7 条、`admin_session` 35 条（测试累积，不影响功能；可清理）。

**链上（Hardhat 内存链）**：
- 合约地址：`0x5FbDB2315678afecb367f032d93F642f64180aa3`（新节点 + 首次部署固定地址，chainId 31337）。
- `postCount = 10`：帖子 #1–#10 为 `rebootstrap.cjs` 种子；`pinned` 均为 false。
- `commentCount = 14`：评论 #1–#14 为种子（帖子#1 有 #1 李娜、#2 王强、#14 何思远等）。
- 反应：默认种子无点赞/点踩累计（重置后为 0）。
- 帖子 #1 评论：3 条（#1、#2、#14）。
- 合约新增只读视图 `getCommentReplyInfo(uint256 commentId) returns (address author, uint256 replyToId)`，供后端监听 `CommentAdded` 时反查被回复评论作者；不改变既有事件签名。

### 1.4 管理员账号与密钥

- 管理后台入口：`http://127.0.0.1:5173/#/admin/login`（登录页底部也有“管理员登录入口”）。
- 账号 `admin`，密码 `admin123`（PBKDF2-SHA256 120000 次迭代，`pbkdf2_sha256$120000$盐Base64$哈希Base64` 格式；`PasswordHashUtil` 验证）。
- 管理员链上交易使用 Hardhat #0 测试账户私钥（`application.yml` 的 `forum.chain.admin-private-key`，即 `0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80`，地址 `0xf39Fd6e51aad88F6F4ce6aB8827279cffFb92266`）。**仅本地演示，绝不可用于真实资产**。
- 20 个用户钱包私钥在桌面文本和 `docs/wallets_20_users.txt`，第 N 条对应 `CUST-2026-000N`（张伟 #1 至 秦子昂 #20）。私钥不入库、不存服务端。

---

## 2. 对话时间线与需求演化（重要背景）

按时间顺序列出用户提出并已实现的全部需求，接手 Agent 可据此理解“为什么是这样设计”的：

1. **最初阶段（本会话前已有）**：Spring Boot + Vue 3 + MySQL 的轻量级论坛，帖子/评论/私信/回复通知都在 MySQL；演示身份固定为用户 1；苹果风格 UI、页面过渡动画、消息页（私信 + 回复我的）、用户主页等。
2. **“按我们之前聊的用那些技术栈改，把论坛板块改成区块链存储”**：新增 Hardhat/Solidity 合约 `Forum.sol`，帖子/评论正文上链，前端用 ethers.js 直连；MySQL 删除 `post/comment` 表和相关视图，保留账户、私信、通知等链下数据；后端删除旧 Post/Comment 接口，增加 web3j 调链、监听评论事件生成回复通知。
3. **登录注册页面 + 安全注册**：新增 `/register`（姓名 + 邀请码，必须匹配数据库白名单，未注册才能注册）、`/login`（输入私钥 → 本地对后端随机消息签名 → 后端验签 → 发 token）；注册成功分发钱包地址+私钥（私钥不存库），后端调用合约 `setAllowed` 并转 1 ETH gas；先创建了 `customer_whitelist` 白名单表。
4. **首个邀请码从 `INV-2026-001..020` 改为统一 `admin`**：去掉邀请码唯一索引改普通索引，所有白名单行邀请码设为 `admin`；姓名仍需匹配白名单。
5. **管理员系统**：独立管理员登录入口、`admin_account/admin_session`；后台查看全部用户、统一修改邀请码、编辑用户（姓名/客户编号/角色/状态/钱包地址/邀请码/白名单状态），改钱包时同步合约白名单；新增/删除白名单（创建客户+白名单、级联删除账户/会话/私信/通知并禁用旧钱包链上白名单）。
6. **给 20 个用户全部注册并把密钥存文本 + 用这些用户发论坛帖 + 论坛分板块**：生成 `20个用户钱包私钥.txt`、`docs/wallets_20_users.txt`；合约加板块字段（category 1..6）；`rebootstrap.cjs` 用于链重启后按密钥文件恢复白名单/gas/种子帖。
7. **板块与展示细化**：公告通知按钮移到板块条最后（显示顺序 1,2,3,4,6,5，ID 不变）；管理员后台可发布公告通知并选是否置顶、可对任意帖子置顶/取消置顶；置顶帖在卡片/详情右上角显示“置顶”角标；评审人员账户（角色“甲方评审人员”：郑翰林/何思远/林晓雯）在评论和主页名字后显示“管理员”标识；板块切换和分页加过渡动画；取消顶栏注册按钮（只留登录页注册链接）；登录按钮多次美化（最终蓝色渐变胶囊带图标 + 登录页渐变主按钮带箭头）。
8. **管理员查看帖子返回问题**：先前“查看”跳详情无法回后台 → 加 `?from=admin` 回退逻辑；后来改成**后台弹窗查看**（带弹性动画的 `Transition` 弹窗），不再跳转页面。
9. **管理员回复功能**：确认含义为“回复帖子评论”。先做管理员在后台弹窗发表评论/回复某条评论；合约 `Comment` 加 `replyToId`，新增 `addCommentWithReply`；后台弹窗和公开详情页显示“回复 @某人”引用块。
10. **用户评论区回复**：普通登录用户也可在帖子详情每条评论下点“回复”，用自己的钱包签名调用 `addCommentWithReply` 上链，展示引用块，并通知帖子作者。
11. **头像悬停菜单**：鼠标悬停右上角头像胶囊，下方弹出小卡片含“个人主页 / 意见反馈 / 退出”；顺带修复之前 CSS 误删导致的账户区和原生“退出”按钮丑陋问题。
12. **最近一轮大功能**：帖子/评论点赞点踩并显示总数；发帖/评论频率限制；每个帖子和评论举报 + 管理员举报处理；管理员发布社区投票帖（用户投票、管理员设置截止时间）；意见反馈（头像菜单进入，用户提交、管理员后台回复）。

**用户偏好**：中文；要求“简单一点”“不要写以管理员身份发表评论”；重视界面美观（苹果风、动画、按钮质感）；会自己在 IDEA 启动服务；会直接在管理后台测试功能（例如自己新增了白名单“李佳炜”）。**不要删除用户数据**。

---

## 3. 技术栈与环境要点

- **合约链**：Solidity `^0.8.24`（optimizer 200 runs）、Hardhat `^2.22.19` + `@nomicfoundation/hardhat-toolbox`（ethers v6）、chainId 31337、RPC `http://127.0.0.1:8545`。
- **后端**：Spring Boot `4.1.3`、Java `25`（`D:\Devlop` 是 JDK 根目录）、Maven `3.9.16`（`D:\Devlop\apache-maven-3.9.16`）、Spring JDBC `JdbcClient`、MySQL Connector/J `8.4.0`、`org.web3j:core:4.12.3`。
- **前端**：Vue `3.5.x`、Vite `8.x`、Vue Router `4.x`（`createWebHashHistory`）、Axios、Element Plus `2.14.x`、ethers `^6.17`。
- **数据库**：MySQL 5.7.36，库 `forum_demo`，root/root，字符集 `utf8mb4` / `utf8mb4_unicode_ci`（决定比较大小写不敏感）。
- **Node**：用户 IDEA 用 `D:\Devlop\nodejs`（npx/npm 在 IDEA 终端可能不在 PATH，完整路径 `D:\Devlop\nodejs\npx.cmd`、`D:\Devlop\nodejs\npm.cmd`）；WorkBuddy Bash 的 Node 为 v22 且 `curl` 不可用（测试用 Node `fetch` 或内置 WebSocket）。
- **Maven 注意**：本机 `~/.m2` 写部分 AWS SDK `.lastUpdated/.sha1` 会 AccessDenied，但所需 jar 已在本地缓存，**用离线 `-o` 可成功构建**。命令（在 `forum-server` 目录）：
  ```bat
  "D:/Devlop/bin/java.exe" -Dfile.encoding=UTF-8 -classpath "D:/Devlop/apache-maven-3.9.16/boot/plexus-classworlds-2.11.0.jar" "-Dclassworlds.conf=D:/Devlop/apache-maven-3.9.16/bin/m2.conf" "-Dmaven.home=D:/Devlop/apache-maven-3.9.16" "-Dmaven.multiModuleProjectDirectory=D:/JavaProject/blockchain-forum/forum-server" org.codehaus.plexus.classworlds.launcher.Launcher -B -o -q -DskipTests package
  ```
  重新打包 jar 前必须停掉运行中的后端进程，否则 repackage 会因 jar 被占用失败。
  IDEA 里修改后端后需 Reload Maven + 重启 `ForumServerApplication`。

---

## 4. 启动、重启与恢复

### 4.1 正常启动（IDEA 或命令行）

1. 数据库已存在则无需操作；换机器/损坏时导入 `docs/sql/forum_demo_full.sql`（当前状态包括 22 个账户、白名单、举报、反馈、通知、私信、视图）。
2. 终端 1：`cd blockchain-forum\chain` → `npx hardhat node`（保持运行）。
3. 终端 2：`cd blockchain-forum\chain` → `npx hardhat run scripts/deploy.js --network localhost` → `node scripts/rebootstrap.cjs`。
4. IDEA 运行 `forum-server/src/main/java/com/example/forum/ForumServerApplication.java`。
5. 终端 3：`cd blockchain-forum\forum-web` → `npm run dev`。
6. 打开 `http://127.0.0.1:5173/#/`。

### 4.2 Hardhat 重启后恢复（关键）

Hardhat 是内存链，关节点/重启电脑后链上全空。数据库仍保留 20 个已注册用户及钱包地址：

```bat
cd chain
npx hardhat run scripts/deploy.js --network localhost
node scripts/rebootstrap.cjs
```

- `rebootstrap.cjs` 读取 `docs/wallets_20_users.txt`，用 Hardhat #0 私钥（ethers `NonceManager` 避免连续交易 nonce 冲突）把 20 个钱包重新 `setAllowed` 并补 1 ETH；如果 `postCount==0`，按脚本内 `POSTS`（10 篇）和 `COMMENTS`（14 条，作者不重复以规避冷却）重建演示数据和评论。
- 不会重建：管理员公告(#11)、社区投票(#12)、置顶状态、点赞/点踩、管理员/用户评论（如 #15）。重启后需在管理后台重新发布公告+勾选置顶、重新发布投票。
- 重建后链上评论 ID 仍为 1–14；数据库 `reply_notification` 中 comment_id 1–14 的通知仍可用；若旧链还有 comment_id > 14 的通知，应先清理：
  ```sql
  USE forum_demo;
  DELETE FROM reply_notification WHERE comment_id > 14;
  ```
- 如果 `postCount>0`，`rebootstrap.cjs` 只做白名单/补 gas，不会重复造帖。
- `docs/wallets_20_users.txt` 是 rebootstrap 读取的副本；如果改了桌面密钥文件，要同步该副本。

### 4.3 彻底重置为初始未注册状态（重新发新密钥）

```sql
USE forum_demo;
UPDATE customer_account SET wallet_address=NULL, password_hash='', last_login_at=NULL WHERE id <= 20;
UPDATE customer_whitelist SET registered=0, registered_at=NULL, invite_code='admin';
TRUNCATE TABLE login_nonce; TRUNCATE TABLE user_session; TRUNCATE TABLE reply_notification;
TRUNCATE TABLE content_report; TRUNCATE TABLE feedback;
TRUNCATE TABLE admin_session;
```
然后重启链、deploy，逐个调 `/api/auth/register`（姓名 + 邀请码 admin）生成新钱包，再更新密钥文本；注意不要删除 `SYS-ADMIN` 行（id 25）和 `admin_account`。

---

## 5. 智能合约（`chain/contracts/Forum.sol`）

### 5.1 数据结构

```solidity
struct Post { uint256 id; address author; uint256 createdAt; uint256 category; string title; string content; bool pinned; }
struct Comment { uint256 id; uint256 postId; address author; uint256 createdAt; string content; uint256 replyToId; }
struct Poll { string[] options; uint256 endTime; uint256 totalVotes; }
```
- 板块 category：1 区块链技术、2 项目开发、3 学习交流、4 校园生活、5 公告通知、6 闲聊灌水。**前端显示顺序**为 1,2,3,4,6,5（公告通知固定最后，NewPost 下拉同序）；投票帖归 category=5。
- 常量：`POST_COOLDOWN = 30` 秒、`COMMENT_COOLDOWN = 10` 秒（仅 `msg.sender != admin` 生效；管理员不受限制）。
- 状态：`postCount/commentCount/posts/comments/commentIdsByPost/postIdsByCategory/commentCountByPost/categoryPostCount/authorPostCount/authorCommentCount/allowed/admin/lastPostAt/lastCommentAt/postLikes/postDislikes/postReaction/commentLikes/commentDislikes/commentReaction/polls/pollOptionVotes/pollVoterChoice/isPollPost`。
- `postReaction[postId][user]`、`commentReaction[commentId][user]`：0 无、1 赞、2 踩。`pollVoterChoice[postId][voter]`：0 未投，否则为 optionIndex+1。

### 5.2 事件

- `PostCreated(uint256 indexed id, address indexed author, string title, uint256 createdAt)`
- `CommentAdded(uint256 indexed id, uint256 indexed postId, address indexed author, string content, uint256 createdAt)`（注意不含 replyToId；后端 listener 只依赖 id/postId/author/content/createdAt）
- `AllowedChanged(address indexed account, bool allowed)`
- `PostPinned(uint256 indexed id, bool pinned)`
- `PostReactionUpdated(uint256 indexed postId, address indexed user, uint256 reaction)`
- `CommentReactionUpdated(uint256 indexed commentId, address indexed user, uint256 reaction)`
- `PollCreated(uint256 indexed postId, uint256 endTime)`
- `PollVoted(uint256 indexed postId, address indexed voter, uint256 optionIndex)`

### 5.3 函数与校验（源码为准）

- `constructor()`：`admin = msg.sender`；`allowed[admin] = true`。
- `setAllowed(address account, bool ok)`：onlyAdmin。
- `createPost(uint256 category, string title, string content)`：onlyAllowed；category 1..6（`invalid category`）；title 1..150 字节（`title length`）；content 1..4500 字节（`content length`）；非管理员检查冷却 `post too frequent` 并写 `lastPostAt`；自增 id、写 posts、`postIdsByCategory`、`categoryPostCount`、`authorPostCount`、触发 PostCreated。
- `addComment(uint256 postId, string content)` → `_addComment(postId, content, 0)`。
- `addCommentWithReply(uint256 postId, string content, uint256 replyToId)` → `_addComment`。
- `_addComment`：帖子存在（`post not found`）；content 1..1500 字节（`comment length`）；replyToId 非 0 时必须属于同一帖子（`invalid reply target`）；非管理员冷却 `comment too frequent` 并写 `lastCommentAt`；写 comments（含 replyToId）、`commentIdsByPost`、`commentCountByPost`、`authorCommentCount`、触发 CommentAdded。
- `setPinned(uint256 postId, bool pinned)`：onlyAdmin，帖子存在。
- `likePost/dislikePost` → `_reactPost(postId, reaction)`；`likeComment/dislikeComment` → `_reactComment(commentId, reaction)`：要求对应对象存在且 `allowed[msg.sender]`；同一 reaction 再点取消（计数 -1，记录归 0）；切换赞↔踩时旧计数 -1、新计数 +1；发出更新事件。
- `createPollPost(string title, string content, string[] options, uint256 endTime)`：onlyAdmin；title/content 同发帖长度；options 2..6 个（`options count`）、每个 1..100 字节（`option length`）；`endTime > block.timestamp`（`end time invalid`）；自增 id、写入 category=5 的 Post、`postIdsByCategory[5]`、`categoryPostCount[5]`、`authorPostCount[admin]`、`polls[id]`、`isPollPost[id]=true`；触发 PostCreated + PollCreated。
- `vote(uint256 postId, uint256 optionIndex)`：`poll not found` / `poll ended`（`endTime < block.timestamp` 即结束，等于截止时刻仍可投）/ `invalid option` / `not registered`（`allowed[msg.sender]`）/ `already voted`（该地址每投票仅一票，不可改票）；记录 choice、票数 +1、totalVotes +1，触发 PollVoted。
- View：`getPost(id)`（不存在 revert `post not found`）、`getPostAuthor`、`getPostTitle`、`getCommentCount(postId)`、`getComments(postId)`（返回 Comment[] 含 replyToId）、`getPosts(offset, limit)`（最新优先分页）、`getPostsByCategory(category, offset, limit)`、`getPostsByAuthor(author)`、`getPoll(postId)` 返回 `(string[] options, uint256 endTime, uint256 totalVotes)`、`getPollResults(postId)` 返回 `uint256[]`、`getPollVoterChoice(postId, voter)`。
- 公共 mapping 自动 getter：`postLikes(postId)`、`postDislikes`、`postReaction(postId, addr)`、`commentLikes`、`commentDislikes`、`commentReaction`、`isPollPost`、`authorPostCount`、`authorCommentCount`、`commentCountByPost`、`categoryPostCount`、`lastPostAt/lastCommentAt`。
- **没有**修改或删除帖子/评论的函数；没有取消冷却的管理接口。
- `chain/test/Forum.test.js`：7 passing（白名单发帖、分页/评论、回复关系、置顶权限、赞踩切换 + 30s/10s 冷却、管理员投票/一人一票/截止、无改删接口）。测试里用 `evm_increaseTime` + `evm_mine` 规避冷却。
- 部署脚本 `chain/scripts/deploy.js` 写入 `chain/deployment.json`（address/chainId/network/deployedAt）。
- ABI 复制：`chain/artifacts/contracts/Forum.sol/Forum.json` → `forum-web/src/chain/Forum.abi.json`（每次改合约后必须重新复制并 `npm run build`）。

---

## 6. 数据库（`forum_demo`）

### 6.1 表/视图现状

MySQL **不再保存帖子和评论正文**；旧 `post`、`comment` 表及 `v_post_list`、`v_reply_notification`、`v_user_profile` 已删除。现存对象：

| 对象 | 说明 |
|---|---|
| `customer_account` | `id, customer_no(唯一), customer_name, login_name(唯一), password_hash(空串，不再用密码), role, email, phone, wallet_address(唯一，可 NULL), status(1启用/0禁用), last_login_at, created_at, updated_at` |
| `customer_whitelist` | `id, customer_id(唯一), customer_name(唯一), invite_code(普通索引 idx_wl_invite，可重复), registered(0/1), registered_at, created_at` |
| `admin_account` | `id, username(唯一), password_hash, created_at`；当前 admin/admin123 |
| `admin_session` | `token(PK 64 hex), admin_id, created_at, expires_at`（24h） |
| `login_nonce` | `id, wallet_address, nonce, message, expires_at(5min), used, created_at` |
| `user_session` | `token(PK 64 hex), user_id, created_at, expires_at(7d)` |
| `direct_message` | 原私信表 + 种子数据（5 行） |
| `reply_notification` | `id, user_id, actor_id, post_id, comment_id(唯一 uk_rn_comment), post_title, comment_content, created_at, read_at` |
| `content_report` | `id, target_type(POST/COMMENT), post_id, comment_id(NULL), reporter_id, reason, detail, status(PENDING/RESOLVED/IGNORED), created_at, handled_at` |
| `feedback` | `id, user_id, content, contact, status(PENDING/REPLIED), admin_reply, replied_at, created_at, updated_at` |
| `v_message_detail` | 私信 + 收发双方姓名的视图（消息模块使用） |

系统管理员行：`customer_no='SYS-ADMIN'`, `customer_name='系统管理员'`, `login_name='sys_admin'`, `role='管理员'`, `wallet_address='0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266'`, `status=1`，不在 `customer_whitelist`，`AdminRepository.listUsers()` 通过 `WHERE a.customer_no <> 'SYS-ADMIN'` 排除，不在管理后台客户表显示，但 `/api/users/by-wallet` 与 `/user/25` 可正常解析为正式用户（带管理员标识）。

### 6.2 用户与白名单

- 原始 20 位客户（id=1..20，客户编号 CUST-2026-0001..0020）：张伟、李娜、王强、刘洋、陈静、杨帆、赵敏、黄磊、周婷、吴昊、徐丽、孙浩、马倩、朱鹏、胡雪、郑翰林、何思远、林晓雯、罗天宇、秦子昂。
- 角色：15 人“普通用户”；`罗天宇、秦子昂` 为“乙方开发人员”；`郑翰林、何思远、林晓雯` 为“甲方评审人员”（前端“管理员标识”规则：角色为“甲方评审人员”或“管理员”）。
- 20 人全部已注册（registered=1，有 wallet_address），私钥见密钥文件。
- 邀请码：所有白名单行 `invite_code='admin'`；注册时姓名必须与白名单行匹配且 registered=0。因为 MySQL 是 `utf8mb4_unicode_ci`，大小写不敏感；`AuthService` 会把输入 inviteCode `trim().toUpperCase()`，仍能匹配 `admin`（新加邀请码时大小写不敏感，后台统一改邀请码也建议保持一致）。
- 用户后来手工新增白名单：`李佳炜`（id=24，CUST-2026-0021，registered=0，wallet NULL，邀请码 admin）。**不要删**。
- `AdminRepository.nextCustomerNo()`：取 `customer_no REGEXP '^CUST-2026-[0-9]+$'` 的最大数字后缀 +1，格式 `CUST-2026-%04d`。
- `addWhitelist` 禁止姓名为“系统管理员”；新增客户 `login_name='wl_'+customerNo`，`password_hash=''`；编辑用户后 `updateCustomerAccount` 会将 `login_name='wallet_'+customerNo`。

### 6.3 SQL 导出

`docs/sql/forum_demo_full.sql` 是当前完整导出（`mysqldump --databases forum_demo --add-drop-database --routines --triggers --events`），含上述所有表/数据和视图。注意导出只代表 MySQL 数据，不含链上帖子/投票/点赞。

---

## 7. 后端（`forum-server`）

### 7.1 配置（`src/main/resources/application.yml`）

```yaml
server.port: 8080
spring.datasource.url: jdbc:mysql://localhost:3306/forum_demo?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true
username: root / password: ${DB_PASSWORD:root}
forum.chain:
  rpc-url: ${FORUM_RPC_URL:http://127.0.0.1:8545}
  contract-address: ${FORUM_CONTRACT_ADDRESS:0x5FbDB2315678afecb367f032d93F642f64180aa3}
  admin-private-key: ${FORUM_ADMIN_PRIVATE_KEY:0xac0974...ff80}
  chain-id: 31337
  faucet-eth: 1
```

`WebConfig`：CORS `/api/**` 允许 `http://localhost:*`、`http://127.0.0.1:*`，allowedMethods 必须含 **GET, POST, PUT, PATCH, DELETE, OPTIONS**（之前只含 GET/POST/OPTIONS 导致浏览器 PUT 403，已修）。全局返回 `{code, message, data}`，业务异常经 `GlobalExceptionHandler` 转状态码和 message。

`ForumServerApplication` 带 `@EnableScheduling`。

### 7.2 关键类

- **`service/ChainService.java`**（web3j）：
  - `createWallet()`：`Credentials.create(Keys.createEcKeyPair())`；**必须 normalizeHexAddress**（`Credentials.getAddress()` 可能自带/不带 0x，曾因重复加 `0x` 导致 char(42) 截断）；私钥 `Numeric.toHexStringNoPrefixZeroPadded(...,64)` 加 0x。
  - `verifyPersonalSignature(message, signatureHex, expectedAddress)`：解析 65 字节签名 v→27/28，`Sign.signedPrefixedMessageToKey(message.getBytes(UTF_8), SignatureData)`，恢复地址比较。
  - `sendAdminTransaction(to, data, value)`：用 admin 私钥构建 legacy tx（nonce from PENDING、gasPrice、**gasLimit = 2_500_000**、chainId 31337、`TransactionEncoder.signMessage`），`ethSendRawTransaction` 后轮询 receipt 60×100ms，status != 0x1 抛异常。**gasLimit 曾为 500_000，而 createPollPost gasUsed≈510,957 导致投票发布失败**，已提高至 2.5M。
  - `setAllowed(address,bool)`（admin 调合约）；`authorizeWallet(address)` = setAllowed(true) + 转 `faucet-eth`(1 ETH)；`publishAnnouncement(title,content,pinned)` 调 `createPost(5,...)` 后可接着 `setPinned`；`setPinned(postId,pinned)`；`publishAdminComment(postId,content,replyToId)` 调 `addCommentWithReply`；`publishPoll(title,content,options,endTime)` 用 `DynamicArray<>(Utf8String.class, options)` 编码 `createPollPost`；`AdminComment(commentId, txHash)`、`PublishedPost(postId, txHash, pinned)` record。
  - `listCommentEvents()`：`ethGetLogs`（address=合约，fromBlock 0，toBlock latest），用 `Hash.sha3("CommentAdded(uint256,uint256,address,string,uint256)")` 作 topic0，手工解析 topics[1..3] 与 data 中 string offset/len/content、createdAt；返回 `ChainCommentEvent(commentId, postId, authorAddress, content, createdAt)`。
  - `getPostAuthor/getPostTitle/authorPostCount/authorCommentCount/callUint/callAddress` 等只读；`randomHex(bytes)` SecureRandom。
  - 所有 web3j 链调用失败一般转 BizException “区块链节点不可用，请先启动 Hardhat 节点并部署合约” 或特定业务提示。
- **`service/ChainEventListener.java`**：`@Scheduled(fixedDelay=2000, initialDelay=1500)` 轮询链上 CommentAdded 事件 → 查 `getPostAuthor(postId)` 与 `getPostTitle`；若评论者地址 == 帖子作者地址则跳过（不通知自己）；用 `UserRepository.findByWalletAddress` 找双方（**SYS-ADMIN 的 customer_account 行必须存在，否则管理员评论找不到 actorId，无法写通知**）；`notificationRepository.insertIgnore(userId=帖子作者, actorId=评论者, postId, commentId, postTitle, commentContent, createdAt)`。**注意：回复评论时只通知帖子作者，不额外通知被回复评论的作者**（`uk_rn_comment` 限制每条评论一行通知）。
- **`service/AuthService.java`**：`register`（事务：白名单匹配 → 生成钱包 → `UserRepository.bindWallet` 要求 `wallet_address IS NULL` → `whitelist.markRegistered` → `chainService.authorizeWallet`；链失败异常回滚数据库）；`createNonce`（5 分钟，消息 4 行“链上社区论坛登录/钱包地址/随机码/签发时间”）；`login`（一次性 nonce 校验→验签→markNonceUsed→建 7 天 session→更新 last_login_at）；`me/logout`；**public `requireUserId(String authorizationOrToken)`** 会自己 stripBearer，过期/无效抛 401 BizException；`stripBearer` 静态方法。
- **`service/AdminService.java`**：`login/me/logout`；**public `requireAdmin(String authorization)`** 返回 AdminRow；`listUsers`；`updateUser`（更新账户+白名单，唯一性预检，改钱包时 best-effort 调 `chainService.setAllowed(old,false)` / `setAllowed(new,true)`，失败只 log.warn 不阻塞 DB；改钱包未补 gas）；`updateAllInviteCodes`；`addWhitelist`（校验、自动客户编号、建账户+白名单 registered=0）；`deleteWhitelist`（存在白名单才可删；`AdminRepository.deleteCustomerCascade` 删 reply_notification/user_id 或 actor_id、direct_message、user_session、login_nonce(旧钱包)、whitelist、account；旧钱包 best-effort setAllowed(false)；链上历史帖评论保留但作者可能解析不到）；`addComment`（管理员评论/回复，UTF-8 ≤1500 字节，replyToId 默认 0）；`publishPoll`（标题/说明/选项 2..6 每个 ≤100 字节/endTime 必须 > now+30s，调链）；`publishAnnouncement` 不在此文件而在 ChainService+AdminController 直接调？——实际 `AdminService.publishAnnouncement` 存在（见代码）；`setPostPinned` 见代码。
- **`service/ReportService`、`FeedbackService`**：用户提交用 `authService.requireUserId`；管理员列表/处理用 `adminService.requireAdmin`；Report status 只允许 RESOLVED/IGNORED；Feedback reply 限制 1..1000 字并置 REPLIED；Repository 的 `insert` 用 `SELECT LAST_INSERT_ID()` 返回主键（事务内同一连接）。
- **`service/UserService`**：`profile(id)` 统计数改从链上读 `authorPostCount/authorCommentCount`（链不可用时返回 0）；`profileByWallet`。
- **`service/MessageService`**：沿用旧私信逻辑（userId/peerId，打开会话把对方消息标已读，内容 ≤500 字节，不能给自己发私信）；`UserService.toAuthor` 等仍在。
- **`service/NotificationService`**：列表/标记已读/全部已读，读取 `reply_notification` join `customer_account`（`NotificationRepository` 已改为直查表，不再用旧视图）。
- **已删除的旧类**：`PostController/PostService/CommentService/PostRepository/CommentRepository/model.Post/model.Comment/dto.PostCreateRequest/dto.PostDetail/dto.PostSummary/dto.CommentCreateRequest/dto.CommentView/dto.PageResult` 等（旧的 `/api/posts` 不存在）。
- **`common/PasswordHashUtil.java`**：PBKDF2WithHmacSHA256，120000 次，16 字节盐，Base64，格式 `pbkdf2_sha256$120000$saltB64$hashB64`；`hash/matches`。

### 7.3 全部接口

所有返回 `{code,message,data}`，`code=0` 成功。没有帖子/评论的 PUT/PATCH/DELETE。

**认证**
- `POST /api/auth/register` `{name, inviteCode}` → `{walletAddress, privateKey, name}`（私钥只返回这一次；失败回滚；链节点不可用 400）。
- `POST /api/auth/nonce` `{walletAddress}` → `{nonce, message, expiresInSeconds:300}`（未注册 400）。
- `POST /api/auth/login` `{walletAddress, signature}` → `{token, user(UserProfile)}`。
- `GET /api/auth/me` Header `Authorization: Bearer <token>`。
- `POST /api/auth/logout` 同 header。

**用户/私信/通知**
- `GET /api/users/{id}` → `UserProfile{id,customerNo,name,role,walletAddress,createdAt,postCount,commentCount}`。
- `GET /api/users/by-wallet?address=0x...`（前端解析作者用；SYS-ADMIN 地址也返回真实 id=25）。
- `GET /api/messages/conversations?userId=`、`GET /api/messages/unread?userId=`、`GET /api/messages/{peerId}?userId=`、`POST /api/messages/{peerId}` `{senderId, content}`（≤500 字节；旧接口仍用 query/body 传 userId，未强制 token）。
- `GET /api/notifications?userId=`、`POST /api/notifications/{id}/read` `{userId}`、`POST /api/notifications/read-all` `{userId}`。

**举报/反馈（用户端，必须登录 Bearer user token）**
- `POST /api/reports` `{targetType:"POST"|"COMMENT", postId, commentId?, reason(≤50字), detail?(≤300字)}` → `ReportView`（状态 PENDING）。
- `POST /api/feedback` `{content(≤1000字), contact?(≤100字)}` → `FeedbackView`。
- `GET /api/feedback/mine` → `List<FeedbackView>`（含 adminReply/repliedAt/status）。

**管理后台（必须 Bearer admin token，除 login）**
- `POST /api/admin/login` `{username,password}` → `{token, username}`；`GET /api/admin/me`；`POST /api/admin/logout`。
- `GET /api/admin/users` → `List<AdminUserView>{id,customerNo,name,role,status,walletAddress,lastLoginAt,createdAt,inviteCode,registered}`（不包含 SYS-ADMIN）。
- `PUT /api/admin/users/{id}` `{name, customerNo, role, status(0/1), walletAddress(可空或0x40hex), inviteCode, registered(0/1)}` → `AdminUserView`。
- `POST /api/admin/invite-code` `{inviteCode}` → `{updated, inviteCode}`（更新全部 whitelist 行）。
- `POST /api/admin/whitelist` `{name, customerNo?, role?, inviteCode}` → `AdminUserView`（新客户未注册、钱包 NULL）。
- `DELETE /api/admin/whitelist/{customerId}` → ok（级联删除；已绑定钱包会禁用链上白名单）。
- `POST /api/admin/announcements` `{title, content, pinned}` → `{postId, txHash, pinned}`（管理员合约发帖 category=5，作者 SYS-ADMIN）。
- `PUT /api/admin/posts/{postId}/pin` `{pinned}` → `{postId, pinned, txHash}`。
- `POST /api/admin/posts/{postId}/comments` `{content, replyToId?}` → `{postId, commentId, replyToId, txHash}`（replyToId=0 普通评论；内容 ≤1500 字节；管理员地址不受冷却）。
- `POST /api/admin/polls` `{title, content, options:[2..6], endTime: Unix秒}` → `{postId, txHash, endTime}`（校验结束时间 > 当前+30s）。
- `GET /api/admin/reports` → `List<ReportView>`（PENDING 优先，然后时间倒序，limit 200）。
- `PUT /api/admin/reports/{id}` `{status:"RESOLVED"|"IGNORED"}` → `ReportView`。
- `GET /api/admin/feedback` → `List<FeedbackView>`（PENDING 优先、时间倒序，limit 200）。
- `PUT /api/admin/feedback/{id}/reply` `{reply(≤1000字)}` → `FeedbackView`（status→REPLIED）。

---

## 8. 前端（`forum-web`）

### 8.1 入口与全局

- `src/main.js`：`createApp(App).use(router).use(ElementPlus).mount('#app')`；依次 import `element-plus/dist/index.css`、`./style.css`、`./extra.css`、`./auth.css`、`./admin.css`。
- `vite.config.js`：host `127.0.0.1`，port 5173，proxy `/api` → `http://127.0.0.1:8080`（changeOrigin）。
- **`src/router/index.js`** hash 路由：
  - `/` PostList(depth0)
  - `/post/:id` PostDetail(depth2)
  - `/new` NewPost(depth1, requiresAuth)
  - `/user/:id` UserPage(depth1)
  - `/messages` MessagesPage(depth1, requiresAuth)
  - `/messages/:peerId` ChatPage(depth2, requiresAuth)
  - `/feedback` FeedbackPage(depth1, requiresAuth)
  - `/login` LoginPage、`/register` RegisterPage、`/admin/login` AdminLoginPage
  - `/admin` AdminDashboard(depth1, requiresAdmin)
  - catch-all → `/`
  - 守卫：`requiresAdmin` 且无 `localStorage.forum_admin_token` → `/admin/login`；`requiresAuth` 且无 `localStorage.forum_auth_token` → `/login?redirect=...`。
- **`src/currentUser.js`**：
  - `authToken`(localStorage `forum_auth_token`)、`currentUser`、`currentUserId`(computed)、`isLoggedIn`、`currentUserName`。
  - `setAuthSession(token,user,privateKey)` 存 token 到 localStorage、私钥到 `sessionStorage.forum_sign_key`；`clearAuthSession` 清 token+私钥；`loadCurrentUser()` 调 `/auth/me`；`logout()` 调后端并清本地；`getSigningKey()`；`setPendingLoginKey/takePendingLoginKey`（`forum_pending_key`，注册成功后去登录自动带入私钥）。
  - 用户私钥只在当前标签页 `sessionStorage`；刷新保留，新开标签页无签名私钥仍能浏览/看消息，但发帖/评论/回复/点赞/投票会提示缺少签名私钥，需退出重登。
- **`src/messageState.js`**：未读角标；仅在 `authToken && currentUserId` 时请求 `/messages/unread`，退出时 `resetUnread`。
- **`src/App.vue`**：
  - 顶栏 fixed；`Computed isAdminRoute = route.path.startsWith('/admin')`，admin 路由隐藏普通顶栏并让 `<main class="page page-wide">`。
  - 品牌“链上社区”；导航 首页/发布帖子/消息（仅登录且未读>0 显示 badge）。
  - 未登录右侧**只有 `.login-entry` 登录按钮**（蓝色渐变胶囊 + 登录 SVG，无顶栏注册按钮）。
  - 已登录右侧 `.me-area`：账户胶囊 `.me-link`（浅蓝头像 + 姓名 + `.me-caret` 下箭头）→ hover/focus-within 弹出 `.account-menu > .account-menu-card`（透明 padding-top 作 hover 桥，opacity/visibility/translateY/scale 过渡）：**个人主页**（`/user/:id`）、**意见反馈**（`/feedback`）、分隔线、红色 **退出**（调 `doLogout`）。之前误删样式导致名字和退出按钮挤在一起的问题已修。
  - watch 路由做页面切换 transition（`page-forward/page-back/page-fade`）；`onMounted` 先 `loadCurrentUser()` 再 `refreshUnread()`，10 秒轮询未读。
- **`src/api/http.js`**：axios `/api`，20s 超时；请求拦截读 `forum_auth_token` 加 Bearer；响应拦截 `body.code===0` 返回 `body.data`，否则 reject Error(message)；网络错误文案“网络异常，请确认后端服务已启动”。
- **`src/api/admin.js`**：独立 axios 实例，读 `forum_admin_token` 加 Bearer；同解包逻辑；导出 `adminLogin/adminMe/adminLogoutApi/adminFetchUsers/adminUpdateUser/adminUpdateAllInviteCodes/adminAddWhitelist/adminDeleteWhitelist/adminPublishAnnouncement/adminSetPostPin/adminAddComment(postId,content,replyToId=0)/adminCreatePoll/adminFetchReports/adminUpdateReportStatus/adminFetchFeedback/adminReplyFeedback`。
- **`src/api/forum.js`**：`registerWallet/fetchNonce/loginWithSignature/fetchMe/logoutRequest/fetchUser/fetchUserByWallet` + 私信/通知接口 + `submitReport/submitFeedback/fetchMyFeedback`。
- **`src/utils/format.js`**：`formatDateTime/formatShortTime/formatDate`（支持字符串/秒级数字时间戳，输出本地时间）、`shortAddress`、`utf8Bytes`（TextEncoder 字节数）、**`hasAdminBadge(role)`**（`role==='甲方评审人员' || role==='管理员'`）。

### 8.2 `src/chain/forum.js`（前端链工具，重点）

- 常量：`RPC_URL`（`VITE_CHAIN_RPC_URL` 或 `http://127.0.0.1:8545`）、`CHAIN_ID=31337`、`CONTRACT_ADDRESS`（`VITE_FORUM_CONTRACT_ADDRESS` 或 `0x5FbDB...`）、`SIGN_KEY_STORAGE='forum_sign_key'`、`ADMIN_ADDRESS='0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266'`。
- `BOARDS`：**显示顺序** `[1 区块链技术, 2 项目开发, 3 学习交流, 4 校园生活, 6 闲聊灌水, 5 公告通知]`；`boardName(id)`。
- `resolveAuthor(address)`：缓存；**先调用 `fetchUserByWallet(address)`**（所以系统管理员地址会解析为真实用户 id=25/名称/角色；失败才回退：管理员地址→`{id:null,name:'系统管理员',role:'管理员'}`，其它→短地址匿名作者）。切勿恢复“管理员地址提前返回合成身份”的旧逻辑，否则系统管理员评论无法定位。
- `buildPost` 字段：`id, category, boardName, title, content, excerpt, createdAt(ISO), author{id,name,role,walletAddress}, commentCount, pinned, likeCount, dislikeCount, myReaction, isPoll, poll, txHash, blockNumber`。
- `fetchPostsFromChain({page=1,size=10,category=0})`：取该板块（或全部）全部帖子 → **置顶优先、其余按 id 倒序** → 前端分页 slice → 逐条 `resolveAuthor`、`commentCountByPost`、`postLikes/postDislikes`、`isPollPost`；返回 `{records,total}`。板块切换/分页动画依赖此返回。
- `fetchPostsByAuthor(address,limit=5)`、`fetchAdminPosts()`（全部帖，置顶优先再新到旧，用于后台帖子管理表；不读赞踩/poll 详情）。
- `fetchPostFromChain(id, viewerAddress='')`：`getPost` + `resolveAuthor` + `PostCreated/CommentAdded` 事件建 txHash/blockNumber 映射 + `getComments`（每条含 `replyToId, likeCount, dislikeCount, myReaction`）+ 帖子 `postLikes/postDislikes/postReaction(postId,viewer)` + `isPollPost` 时 `getPoll/getPollResults/getPollVoterChoice` 得 `poll{options,results,totalVotes,endTime,ended: now>endTime, myChoice:-1或索引}`。
- 写操作（都用 `sessionStorage.forum_sign_key` 构造 `new Wallet(pk, provider)` 连接合约并 `await tx.wait()`；缺失私钥抛“当前会话缺少签名私钥，请退出后重新登录”）：
  - `createPostOnChain(category,title,content)` → `{id,txHash,blockNumber}`
  - `addCommentOnChain(postId, content, replyToId=0)`：`replyToId>0` 调 `addCommentWithReply`，否则 `addComment`；解析 `CommentAdded` 事件取 id。
  - `reactPostOnChain(postId, reaction)`：reaction 1 调 `likePost`，2 调 `dislikePost`。
  - `reactCommentOnChain(commentId, reaction)`：1 `likeComment`，2 `dislikeComment`。
  - `voteOnChain(postId, optionIndex)`：`vote`。
  - `verifyPostOnChain(postId)`：重新 `getPost` 返回标题/正文/作者时间等供核验按钮比对。
- `chainErrorMessage(error, fallback)`：识别 user rejected→“已取消签名”；`not registered`→“当前钱包未加入链上白名单…”；`post too frequent`→“发帖太频繁了，请稍后再试（每 30 秒最多发 1 篇）”；`comment too frequent`→“评论太频繁了，请稍后再试（每 10 秒最多发 1 条）”；`invalid reply target`；`already voted`；`poll ended`；`poll not found`；`invalid option`；`comment not found`；`invalid category`；title/content/comment length；post not found；网络错误→“无法连接区块链节点，请先启动 Hardhat 节点并部署合约”。

### 8.3 页面/组件

- **`components/ReportDialog.vue`**：Element Plus `el-dialog`，props `modelValue`、`target={targetType,postId,commentId?,label?}`；emit `update:modelValue`；原因单选：垃圾广告/人身攻击/违法违规/虚假信息/其他；补充说明 300 字；调 `submitReport` 成功 toast“举报已提交，管理员会尽快处理”。注意关闭后 Element Plus 只是隐藏 DOM，自动化测试应以可见性或 toast 判断，不要用 `!document.querySelector('.report-target')`。
- **`views/PostList.vue`**：
  - 页头 首页 + 发布新帖；板块 pill 条（全部 + BOARDS 顺序，**公告通知最后**）；`selectedCategory`、`page(1)`、`size=10`、`loading`（首次）、`switching`、`viewTick`。
  - 数据用 `fetchPostsFromChain`；`<Transition name="board-swap" mode="out-in">` 包裹 key=`${selectedCategory}-${page}-${viewTick}` 的 `.board-stage`，切换时旧内容淡出上移/新内容淡入上浮（CSS 在 admin.css）。
  - 卡片：`.pin-corner` 置顶角标在右上角（`v-if post.pinned`）；meta 作者头像（有 id 才链接 `/user/id`）、作者名 + 管理员标识、时间、投票标签（`post.isPoll` 紫色“投票”）、板块标签（右对齐）；标题/摘要；底部“赞 N”（`post.likeCount`）+“N 条评论”；右侧“举报”按钮（`openReport(post)` 未登录提示并跳登录，已登录打开 ReportDialog）+“查看详情”。
  - 空状态文案区分“全部/某板块”；分页 `el-pagination`；`retry()` 重试。
- **`views/PostDetail.vue`**（最复杂）：
  - 返回链接：`from=messages`→`/messages?tab=replies`“返回消息”；`from=admin`→`/admin`“返回管理后台”；否则 `/`“返回首页”。（虽然后台“查看”已改弹窗，`from=admin` 逻辑保留给直接带参链接。）
  - `load()`：`fetchPostFromChain(route.params.id, currentUser.value?.walletAddress || '')`；watch 路由 id immediate；watch `currentUser.walletAddress` 非空变化时重载以显示我的赞踩/投票选择；会清 `replyTarget`。
  - 文章卡片：置顶角标 `.pin-corner` + 置顶时标题右 padding；标题、作者行（头像/姓名/管理员标识/时间/板块 tag）、正文、**投票块**（若 `post.poll`：徽章“社区投票”、已投 X 票、截止时间/已结束、每个选项按钮显示选项名、`X 票 · Y%`、进度条；点击调 `handleVote(idx)`；投过/已结束禁用；提示“你已投票：xxx”/“投票已结束”/每账号一次）、**链上存证 `.chain-box`**（交易哈希前14…后8、区块号、核验按钮→`verifyPostOnChain` 比对标题/正文/作者钱包、“核验通过：标题、正文、作者与链上记录一致”、合约地址）、**帖子操作栏 `.post-actions`**（赞 N / 踩 N 按钮，active 高亮，调 `handlePostReaction(1|2)`；右侧举报按钮，未登录跳登录）。
  - 评论区：每条评论头像（有 id 链接）、姓名、管理员标识、时间、引用块 `.reply-quote`（`replyParent(item)` 用 `replyToId` 在本帖评论中找父评论，显示“回复 @父作者 + 父内容摘要”）、内容、操作栏 `.comment-actions`：赞 N、踩 M（`.comment-action-btn` active 高亮）、回复（`startReply(item)`）、举报（打开 ReportDialog，target COMMENT）；`handleCommentReaction` 调 `reactCommentOnChain` 后 `load()`。
  - 评论表单（`isLoggedIn` 时）：`replyTarget` 时 top banner（`post-modal-reply-banner comment-reply-banner`）“回复 @某人：摘要 取消回复”；标签/占位/按钮动态 发表评论/发表回复、回复 @某人...、签名并发表/签名并回复；`overLimit` 1500 字节；`submitComment` 调 `addCommentOnChain(post.id, text, replyTarget?.id||0)`，成功清输入+replyTarget 并 `load()`，失败 `chainErrorMessage`。
  - 未登录评论区显示登录提示按钮；底部挂 `<ReportDialog v-model="reportVisible" :target="reportTarget" />`。
  - 注意：`replyPreview` 摘要截 52 字；`pollPercent(idx)` 四舍五入百分比。
- **`views/NewPost.vue`**：`category=ref(null)` + 六板块 `el-select`（显示顺序 BOARDS，公告通知最后）；`title` 150 字节、`content` 4500 字节限制；`canSubmit` 需 category 非空；提交 `createPostOnChain(category,title,content)` → toast“帖子已写入区块链”→ `/post/{id}`；错误显示 `chainErrorMessage`。
- **`views/UserPage.vue`**：`fetchUser(profile)`（profile 统计数来自链上）；若用户有 `walletAddress` 再 `fetchPostsByAuthor(wallet,5)`；`isSelf`；非本人显示“发消息”按钮（未登录先去登录再 `/messages/:id`）；reviewer/admin 角色名字后显示 `管理员` 标记（代替 role-text）；下方“最近发布”列表标题/时间/评论数。
- **`views/LoginPage.vue`**：输入钱包私钥（password 可切换显示）；`new Wallet(pk)` → `fetchNonce(address)` → `wallet.signMessage(message)` → `loginWithSignature` → `setAuthSession(token,user,pk)` → `loadCurrentUser/refreshUnread` → 跳 `route.query.redirect` 或 `/`；错误显示（格式/签名等）；已用 `takePendingLoginKey()` 自动带入刚注册的私钥；底部“还没有账号？去注册”`/register` 和“管理员登录入口”`/admin/login`；按钮类 `.auth-submit`，输入 `#login-key`。
- **`views/RegisterPage.vue`**：`#reg-name`、`#reg-code`（姓名 + 邀请码），提交 `registerWallet`；成功后切换凭证面板（`.credential-box` 中两个 `.credential-code` 依次为钱包地址、钱包私钥，可复制，警告私钥只显示一次），按钮“去登录”调用 `setPendingLoginKey(privateKey)` 并跳 `/login`；`auth-card-wide`。
- **`views/AdminLoginPage.vue`**：`#admin-username`（默认 admin）、`#admin-password`；`adminLogin` → 存 `forum_admin_token`/`forum_admin_name` → `/admin`；错误 `.auth-error`。
- **`views/AdminDashboard.vue`**（后台核心，区块顺序）：
  - 顶部头（品牌 + 管理后台 badge + 管理员名 + 返回论坛 + 退出管理）、`.admin-hero` 标题“用户与白名单管理”。
  - 统计卡：用户总数/已注册/未注册/已绑定钱包（当前显示 21/20/1/20，因 SYS-ADMIN 被排除）。
  - **统一修改邀请码** card：`bulkCode` 默认取用户列表首行 inviteCode（admin），`applyBulkCode` → `adminUpdateAllInviteCodes`。
  - **发布公告通知** card：`#notice-title`、`#notice-content`、`el-switch notice.pinned`（默认 true 发布后置顶）、发布公告按钮 → `adminPublishAnnouncement`；toast 公告已发布（帖子 #id，已置顶）。
  - **发布社区投票** card：`#poll-title`、`#poll-content`、动态 `pollForm.options`（默认 2 个空，最多 6 个，可删到最少 2）、`#poll-end` `el-input type="datetime-local"` `:min="minPollTime"`（当前+10min 的本地 `YYYY-MM-DDTHH:mm`）；`publishPoll` 校验后用 `Math.floor(new Date(value).getTime()/1000)` 转秒调 `adminCreatePoll`；成功 toast `投票帖已发布（帖子 #id）` 并 `loadPosts()`。
  - **帖子与置顶管理** card：`fetchAdminPosts` 表格（ID、板块 tag、标题、作者+管理员标识、评论数、置顶状态、操作：`置顶/取消置顶`调 `adminSetPostPin`、`查看`调 `openPost(row)`）；头部“共 N 篇，置顶帖会排在首页最前面”。
  - **帖子弹窗**：`<Transition name="post-pop">` + `.post-modal-overlay`（点击遮罩关闭）+ `.post-modal`（打开：遮罩淡入+模糊、弹窗 translateY(26px) scale(.93)→弹性回正，关闭反向；移动端底部弹出）；头部置顶 pin-pill、板块 tag、`帖子 #id`、关闭按钮（hover 旋转 90°）；body 加载/错误重试/内容：标题、作者头像+管理员标识+时间、完整正文、链上存证（txHash/区块号）、若 `viewDetail.poll` 显示投票结果（只读 `.poll-option-readonly` 票数条）、评论区（每条：头像、作者+管理员标识、时间、右侧“回复”按钮 `startReply`、引用块 `.reply-quote`、内容），底部评论表单：如有 `replyTarget` 显示蓝色 banner“回复 @某人：摘要 取消回复”，textarea `#admin-comment-input`（placeholder 回复 @某人... 或 写下你的评论...），按钮“发表回复/发表评论”调 `submitAdminComment` → `adminAddComment(postId, content, replyTarget?.id||0)`，toast `回复已上链（#id）`/`评论已上链（#id）`，清 replyTarget、刷新 `viewDetail`（`fetchPostFromChain`）和 `loadPosts()`；Esc 关闭、body overflow 锁定、关闭重置 replyTarget；`openPost` 也会被举报处理表的“帖子 #x”按钮调用。
  - **举报处理** card：`adminFetchReports` 表格（ID、类型 tag、对象 帖子#/评论#（帖子#按钮调 openPost）、举报人、原因、补充说明、时间、状态 PENDING待处理/RESOLVED已处理/IGNORED已忽略、操作：PENDING 时“已处理/忽略”调 `adminUpdateReportStatus`；非 PENDING 显示“已归档”）。
  - **用户反馈** card：`adminFetchFeedback` 列表 `.admin-feedback-item`（用户名、状态 tag、时间、联系方式、反馈内容、已有管理员回复块、textarea 绑定 `feedbackReplies[item.id]` + 按钮“发送回复/更新回复”调 `adminReplyFeedback`，成功 toast 回复已发送并 `loadFeedback()`）。
  - **全部用户与白名单** card：搜索框 keyword；“新增白名单”按钮打开 add dialog（姓名、客户编号留空自动生成、角色可选/可创建、邀请码默认当前 bulkCode 或 admin），`saveAdd` 调 `adminAddWhitelist`；表格（ID、姓名、客户编号、角色、状态、钱包地址（mono 换行）、邀请码、白名单状态、最近登录、操作：编辑/删除）；编辑 dialog 字段同前，`saveEdit` 调 `adminUpdateUser`；删除 `removeWhitelist(row)` 用 `ElMessageBox.confirm`（已绑定钱包给出额外警告），确认调 `adminDeleteWhitelist(row.id)`，成功后同时 `load()` + `loadPosts()`。
  - `onMounted`：`window.addEventListener('keydown', onKeydown)`、`load()`、`loadPosts()`、`loadReports()`、`loadFeedback()`；任意接口返回 /登录|失效|过期/ 时 `handleAuthExpired()` 清 admin token 并跳 `/admin/login`。
  - dialog 的 DOM 关闭后仍存在（Element Plus 默认），自动化测试需注意。
- **`views/FeedbackPage.vue`**：`/#/feedback`；表单 `#feedback-content`（textarea maxlength 1000 show-word-limit）、`#feedback-contact`（选填 maxlength 100）；提交 `submitFeedback` 成功 toast“反馈已提交，感谢你的建议”并 `load()`；下方“我的反馈”用 `fetchMyFeedback` 显示状态 tag（待处理/已回复）、内容、联系方式、管理员回复块（标签+时间+内容）；`loading`。
- **`views/MessagesPage.vue` / `ChatPage.vue`**：沿用旧实现（消息页“私信/回复我的”分段+角标，回复通知点击标已读并跳 `/post/:id?from=messages`，支持全部已读；聊天页 `/messages/:peerId`）；依赖 `currentUserId`（现为 computed，已登录才有值，路由守卫保护）。
- **样式**：`style.css` + `extra.css` 是原有苹果风基础；`auth.css` 含登录按钮 `.login-entry`、账户胶囊/悬停菜单 `.me-area/.me-link/.account-menu...`、auth 页面/凭证盒/链上核验盒/评论登录提示、`.auth-submit` 等；`admin.css` 含管理后台布局/表格/弹窗 `.post-modal-*` 动画、置顶角标 `.pin-corner`、管理员标识 `.admin-mark`、板块筛选 `.board-*` 动画、回复引用 `.reply-quote`/`.post-modal-reply-btn`/banner、点赞点踩 `.post-actions/.comment-actions/.reaction-btn/.comment-action-btn`、投票 `.poll-*`、举报 `.report-*`、反馈 `.feedback-*/.admin-feedback-*` 等。
  - **坑**：曾经用区间替换 `.login-entry` 到 `.auth-links` 时误删了 `.me-area/.logout-btn`，导致顶栏账户区崩坏；修改 CSS 不要大区间盲替换；`.me-area` 现在使用 `position:relative` + `.account-menu` 绝对定位。

---

## 9. 账号、密钥与演示数据

### 9.1 登录使用

- 注册页 `/#/register`：当前白名单中只有“李佳炜”（邀请码 `admin`）未注册，可用来体验注册领新钱包（会加入链上白名单并转 1 ETH）；20 位原始客户已注册不能再注册（提示“该客户已注册，请直接登录”）。新注册的“李佳炜”不会出现在密钥文本里（需要用户自己保存）。
- 用户登录 `/#/login`：私钥从 `20个用户钱包私钥.txt` 或 `docs/wallets_20_users.txt` 复制；推荐用张伟(#1)、李娜(#2)、王强(#3)、郑翰林(#16，评审人员显示管理员标识)演示。
- 管理员登录 `/#/admin/login`：`admin / admin123`。

### 9.2 链上种子（rebootstrap）

- 10 篇帖子：
  1. 区块链技术 张伟《智能合约存储帖子与评论的实践记录》
  2. 项目开发 李娜《轻量级去中心化论坛系统的迭代计划》
  3. 学习交流 王强《Solidity 初学者笔记：struct、mapping 与事件》
  4. 校园生活 刘洋《本周课程实验安排与自习室推荐》
  5. 公告通知 陈静《关于本周五项目中期检查的通知》
  6. 闲聊灌水 杨帆《大家第一台写代码的电脑是什么配置？》
  7. 区块链技术 赵敏《为什么钱包地址不能当密码用》
  8. 项目开发 黄磊《Vue 3 + ethers.js 调用合约踩坑记录》
  9. 学习交流 周婷《分享一份 Hardhat 本地链常用命令清单》
  10. 校园生活 吴昊《周末篮球友谊赛报名》
- 14 条评论：帖子1 李娜/王强/何思远（#1,#2,#14，何思远管理员标识）；帖子2 张伟；帖子3 周婷；帖子4 陈静；帖子5 赵敏、黄磊、郑翰林（#13，管理员标识）；帖子6 吴昊；帖子7 刘洋；帖子8 杨帆；帖子9 孙浩；帖子10 马倩。作者不重复（应对 10 秒评论冷却）。
- 不可在 rebootstrap 后重复造帖：脚本有 `if postCount>0 skip seed`。

---

## 10. 测试历史与验证方法

- **合约**：`cd chain && npx hardhat test` → 7 passing。
- **构建**：`cd forum-web && npm run build` 成功（仅 chunk >500k 警告）；后端 `mvn -o -q -DskipTests package` 成功。
- **API 测试**：用 Node `fetch`（`curl` 不可用）：
  - 管理员登录/错误密码/无 token 401；
  - 注册 20 用户、旧邀请码错误、重复注册、密钥匹配、签名登录错误私钥 400；
  - 报告/反馈/投票/管理员评论回复/白名单增删的接口流程全部实测通过。
- **浏览器 E2E**：用 Edge headless `--remote-debugging-port` + Node 22 内置 WebSocket CDP（`Runtime.evaluate`、`Page.captureScreenshot`、`Input.dispatchMouseEvent`）。历史已实测通过：
  - 注册（错误邀请码提示→张伟注册→凭证展示→去登录自动带入私钥→签名登录→顶栏显示张伟）；
  - 发帖上链→详情 txHash/区块→核验通过→评论；
  - 管理员登录/用户表/编辑弹窗/新增白名单（陈晨 CUST-2026-0021）→删除确认→恢复；置顶/取消置顶；
  - 管理后台查看看帖弹窗动画（enter/leave 类）、关闭按钮/Esc/遮罩、评论回复；
  - 头像悬停菜单（mouseMoved 到头像→menu visible opacity 1→移入菜单保持→个人主页跳转→退出）；
  - 最近一轮：李娜投票给“消息实时提醒”（1 票）；帖子 1 点赞→1、点踩切换→踩1赞0、再点赞→赞1；王强评论点赞→赞1；举报评论（写入 content_report id3）；评论 1 次成功、立刻第 2 次提示“评论太频繁了，请稍后再试（每 10 秒最多发 1 条）”；意见反馈提交→管理员后台回复→用户反馈页显示已回复内容；管理员后台 7 张卡片、举报已处理、反馈已回复、弹窗投票结果展示。
- **CDP 测试注意**：
  - Element Plus dialog 关闭后仍留在 DOM（隐藏），检查关闭要查可见性或 toast/列表刷新；
  - 给 Element Plus input/textarea 赋值要用原生 `HTMLInputElement.prototype.value` setter + `input` 事件；
  - Vue 页面过渡会影响元素挂载时机，操作前 `waitFor` 目标元素；
  - 在测试脚本里用浏览器配置目录隔离 localStorage；若测用户与管理员切换，它们 token 的 key 不同（`forum_auth_token` 与 `forum_admin_token`）可共存；
  - `Input.dispatchMouseEvent mouseMoved` 才能触发 CSS `:hover`；
  - 测试日志/临时脚本不要留到项目里（现有临时 e2e/seed 脚本已删除，`chain/scripts` 只有 `deploy.js`、`rebootstrap.cjs`）。

---

## 11. 已知限制与踩坑记录（接手必读）

1. **Hardhat 内存链**：节点重启/电脑关机后链上全空（帖子、评论、公告、投票、置顶、赞踩、链上白名单/gas）。DB 仍在。恢复 = `deploy.js` + `rebootstrap.cjs`，然后管理后台重新发公告/投票；`reply_notification` 中 comment_id>14 的旧链通知应清理。
2. **gasLimit**：`ChainService.sendAdminTransaction` 必须保持 ≥2.5M（投票发布 511k gas）；不要改回 500k。
3. **CORS**：`WebConfig` 允许方法必须含 PUT/DELETE/PATCH；否则浏览器管理员编辑/置顶/回复反馈返回 403 “Invalid CORS request”（Node fetch 不带 Origin 测不出来）。
4. **ethers NonceManager**：rebootstrap 逐个钱包连续发交易时已使用 `NonceManager`；如果自行写批量链上脚本注意 nonce 冲突（曾出现 "Nonce too low"）。
5. **web3j address 前缀**：`Credentials.getAddress()` 返回值前缀不统一，一律走 `normalizeHexAddress`；否则写 `char(42)` 报 Data too long。
6. **管理员身份**：`SYS-ADMIN` 行必须在 `customer_account` 且角色“管理员”、wallet 为 Hardhat #0；但**不能**出现在管理后台客户表（listUsers 过滤 `customer_no <> 'SYS-ADMIN'`），也不要删除；不在 `customer_whitelist`。管理员评论/公告/回复/投票均用后端 admin 私钥代签。
7. **`resolveAuthor` 顺序**：必须先查 `/users/by-wallet` 再回退管理员合成身份；之前提前返回合成身份导致管理员没有用户 id。
8. **回复通知**：只通知帖子作者；不通知被回复评论作者（`reply_notification.comment_id` 唯一约束 + 现有 listener 逻辑）；如需“回复我的评论”通知需改表唯一键、合约事件/查询 replyToId 和前端文案，属于未做扩展。
9. **冷却限制**：合约层 30s/10s，管理员地址 exempt；普通用户测试连续发帖/评论会被拦；“时间”用区块时间 `block.timestamp`。前端展示固定文案（没算剩余秒数）。重置链后 `lastCommentAt` 清零。
10. **投票**：每人一次不可改票；`endTime` 以链上时间判定，前端 `ended` 用浏览器本地时间和 `endTime` 判断（可能有极小偏差，最终以 contract revert `poll ended` 为准）；投票帖都归板块 5“公告通知”；`createPollPost` 仅管理员；无后台编辑/删除投票接口（链上不可改）。
11. **点赞点踩**：只允许白名单地址（已注册用户 + admin），未登录引导登录；点踩不展示点踩总数在卡片（详情/评论显示两数）；卡片只请求 postLikes/postDislikes/isPoll 每帖 3 次额外 RPC（本地链足够快）。
12. **举报/反馈**：`POST /api/reports`、`POST /api/feedback`、`GET /api/feedback/mine` 都通过 `Authorization: Bearer <user token>` 取当前用户 id（`AuthService.requireUserId`）；旧 messages/notifications 接口仍以 query/body 的 userId 为准（未加 token 校验，历史设计）。举报对象未在提交时验证链上是否存在（前端从有效列表发起）；管理员处理仅改状态，不删除链上内容（链上不可改）。
13. **白名单删除/编辑**：删除白名单会级联删除账户及其私信/通知/会话/随机数并 best-effort 禁用链上钱包，链上帖评论仍保留但作者可能解析为短地址（`author.id=null`，前端已兼容无链接展示）；编辑已注册用户钱包不会自动补 gas；改钱包链上同步失败只 log.warn，不回滚 DB。新增白名单姓名为“系统管理员”被拒绝；客户编号可留空自动生成（CUST-2026-0021 被李佳炜占用，下一个会是 0022）。
14. **注册**：目前 `李佳炜`（未注册）是唯一可注册白名单；20 位原客户均已绑定钱包，`bindWallet` 要求 `wallet_address IS NULL`。注册成功后私钥仅页面上出现一次，不存服务端；`registerWallet` 依赖链节点在线（`authorizeWallet` 失败会回滚 DB）。
15. **用户会话/私钥**：token 在 localStorage 7 天；签名私钥在 sessionStorage；刷新丢失需重登（当前标签页刷新保留）。管理员 token 在 localStorage 24h；管理后台与论坛用户登录互不干扰（可同时存在）。
16. **CSS 维护**：`auth.css`、`admin.css` 是叠加覆盖样式；不要盲删旧块（曾误删 `.me-area`）。`BOARDS` 顺序决定公告通知在最后，不要改成 5 在 6 前。
17. **数据安全/演示性质**：所有私钥/管理员密码都是本地 Hardhat/课程演示用，不可用于真实资产；`20个用户钱包私钥.txt` 等文件不应上传公开仓库。
18. **密码与账号**：用户端不再有传统密码（password_hash 为空）；只有 admin_account 用 PBKDF2 密码登录。
19. **Tests/工具**：`curl` 在 WorkBuddy Bash 不可用；Maven 用 `-o` 离线；前端构建大 chunk 警告可忽略；Edge 测试临时目录若清理要用 `rm -rf` 对应 workspace 内 profile 目录。
20. **数据库与链一致性**：链重启会让链上评论 id 重新从 1 开始，旧通知可能残留；给新评论（id 15+）的通知受 `uk_rn_comment` 去重影响，所以每次链重置后务必清 `DELETE FROM reply_notification WHERE comment_id > 14`（同时会清掉之前的用户评论通知，如李娜/王强的评论；若想保留演示通知可让用户重新评论或重跑 `rebootstrap` 后不清理但注意 id 冲突）。当前最终状态已清理并重建过。
21. **rebootstrap 依赖 `docs/wallets_20_users.txt`**，不是桌面文件；若只改桌面密钥文本会不同步。`wallets` 文本包含 20 人；李佳炜/SYS-ADMIN 不包含。
22. **`postCount`/页面**：当前 12 帖，`PostList` 每页 10，分两页；置顶优先+分页由前端完成（合约 `getPosts` 仍按最新分页，但前端 `fetchPostsFromChain` 拉全部后重排）。
23. **管理后台长页面**：目前所有模块在一个长页面（统计、邀请码、公告、投票、帖子、举报、反馈、用户），没有侧边导航；有移动端样式适配但不保证全响应式完美。
24. **用户页面 `UserPage`**：查看未注册者（钱包 NULL）能显示“尚未绑定钱包地址”和“注册并绑定钱包后即可发帖”；查看已删除用户 404。
25. **`AdminRepository.updateCustomerAccount`**：每次编辑都会把 `login_name` 改为 `wallet_<customerNo>`，不会破坏登录（钱包登录不依赖 login_name）。

---

## 12. 其他重要文件与快速检查命令

- 构建/检查：
  ```bash
  cd <项目>/chain && npx hardhat compile && npx hardhat test
  cd <项目>/forum-web && npm run build
  cd <项目>/forum-server && mvn -o -q -DskipTests package
  ```
- 检查端口（PowerShell）：
  ```powershell
  Get-NetTCPConnection -State Listen | Where-Object LocalPort -in 5173,8080,8545
  ```
- 查链数据（在 chain 目录）：
  ```js
  const { ethers } = require('ethers'); const fs = require('fs');
  const p = new ethers.JsonRpcProvider('http://127.0.0.1:8545');
  const a = JSON.parse(fs.readFileSync('deployment.json'));
  const c = new ethers.Contract(a.address, JSON.parse(fs.readFileSync('artifacts/contracts/Forum.sol/Forum.json')).abi, p);
  await c.postCount(); await c.getPost(1); await c.isPollPost(12); await c.getPoll(12);
  ```
- 管理员 API 登录示例（Node）：
  ```js
  const r = await fetch('http://127.0.0.1:8080/api/admin/login', {method:'POST', headers:{'Content-Type':'application/json'}, body: JSON.stringify({username:'admin', password:'admin123'})});
  const token = (await r.json()).data.token;
  ```
- 数据库：`mysql -uroot -proot forum_demo`；当前快照见 `docs/sql/forum_demo_full.sql`。
- 若要继续开发新功能，优先：
  1. 改 `contracts/Forum.sol` → `npx hardhat compile/test` → 复制 ABI 到 `forum-web/src/chain/Forum.abi.json` → 重启链并 `deploy.js` + `rebootstrap.cjs`（或链已有状态需先想好数据迁移）→ 更新 `ChainService` 和前端；
  2. 后端接口/DB 表用显式事务与参数化 SQL；
  3. 前端按现有 `chain/forum.js` + `ReportDialog`/弹窗/`ElMessage` 风格实现；
  4. 用 Node fetch + Edge CDP 做端到端验证，再同步 Desktop 和 D 盘、更新 README / SQL dump / memory 日志。

---

## 13. 当前尚未做/可继续扩展（供接手参考）

- ~~被回复评论作者通知（“有人回复了我的评论”）~~ 已实现：`ChainEventListener` 在 `CommentAdded` 时除通知帖作者（`POST_COMMENT`）外，还会调用 `getCommentReplyInfo(replyToId)` 查父评论作者并写 `COMMENT_REPLY` 通知，跳过评论者本人与已通知的帖作者；前端消息页按 `kind` 显示「回复了你的评论 / 评论了你的帖子」。
- 评论点踩总数在帖子卡片/列表不展示，仅详情和评论操作栏显示；
- ~~管理员后台无独立侧边栏/分页~~ 已实现：暗色侧栏三分区（内容与发布 / 举报与反馈 / 用户与白名单）；举报、反馈支持状态筛选 + 关键词搜索 + 分页，用户支持关键词 + 角色/注册状态/账号状态筛选 + 分页（每页 10 人）；首页列表已去除举报按钮与「查看详情」链接（举报保留在详情页）。
- 投票不可修改/提前结束/删除（链上不可改；可另加管理接口但需管理员签名合约方法）；
- 管理员修改用户钱包不自动补 gas，不自动更新该用户已发布链上帖子的作者地址（链上不可改）；
- 无全文搜索；登录密码仅管理员有；安全上为本地课程演示（管理员私钥明文配置、测试私钥文件）。
