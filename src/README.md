# 轻量级去中心化论坛系统（智能合约存储 + 白名单邀请注册 + 钱包签名登录 + 管理后台）

> 接手开发请先读最新权威分析 [`PROJECT_ANALYSIS.md`](./PROJECT_ANALYSIS.md)（2026-12-17 核对）；`GEMINI.md` 为精简索引，`HANDOFF.md` 为历史交接（部分过时）。本文档侧重功能说明与使用方式。

## 已完成能力

- **帖子与评论全部上链**：正文、板块、作者钱包地址、时间保存在 `Forum.sol` 智能合约中，前端通过 ethers.js 直接读写 Hardhat 本地链；MySQL 中没有 `post`、`comment` 表，不保存帖子/评论正文。
- **板块分类**：论坛分为 6 个板块，发帖时必选板块，首页可按板块筛选。
- **白名单邀请注册**：`customer_whitelist` 预先登记 20 位客户姓名，统一邀请码 `admin`；姓名 + 邀请码匹配且未注册才能注册。
- **分发钱包**：注册成功后后端生成钱包地址与私钥，地址写入 `customer_account.wallet_address` 并加入合约白名单，转入 1 ETH 本地测试币作为 gas；私钥只显示一次，不存数据库。
- **钱包签名登录**：登录页输入私钥，浏览器本地用 ethers 构造钱包并对随机消息签名；后端 web3j 验签后发 token，私钥不上传服务器。
- **管理后台**：独立管理员登录入口 `/admin/login`（初始账号 `admin`，密码 `admin123`），可查看全部 20 位用户、批量修改邀请码、逐条编辑白名单姓名、注册状态、角色、状态、客户编号和钱包地址；修改钱包地址会同步合约白名单。
- **管理员评论与回复**：在管理后台帖子详情弹窗底部可直接发表评论；每条评论右侧有「回复」按钮，点击后出现回复目标提示（回复 @某人：原评论摘要），可取消回复；提交时后端使用管理员私钥调用合约 `addCommentWithReply` 上链，链上记录 `replyToId` 指明被回复的评论。作者解析为内部系统管理员账户 `系统管理员`（角色：管理员，显示管理员标识）；管理后台弹窗和普通帖子详情页都会显示“回复 @某人”的引用块，并通知帖作者与被回复评论作者。普通用户也可在帖子详情评论区用同样方式回复任意评论（钱包签名上链）。
- **用户评论区回复**：帖子详情页每条评论右侧有「回复」按钮，登录用户点击后输入框上方显示“回复 @某人：原评论摘要”，按钮变为「签名并回复」，提交时前端用用户自己的钱包私钥签名调用合约 `addCommentWithReply`，把 `replyToId` 写进链上评论；回复展示时带引用块，管理后台弹窗同步可见；回复会通知帖作者（POST_COMMENT）和被回复评论作者（COMMENT_REPLY），同一接收人不重复通知。
- **点赞/点踩与统计**：帖子和评论都支持点赞、点踩，同一账号再次点击同一按钮可取消，点赞与点踩互斥；帖子卡片、详情页操作栏和评论操作区都会显示点赞总数与点踩数（如“赞 12”“踩 0”），当前用户的选择高亮显示。
- **发帖/评论防刷屏**：合约内置频率限制，普通用户 30 秒内最多发 1 篇帖子、10 秒内最多发 1 条评论（管理员不受限）；超限时前端给出“发帖/评论太频繁”提示。
- **举报功能**：帖子详情和每条评论都有「举报」按钮，登录用户选择原因并填写补充说明后提交，记录保存到 `content_report` 表；管理员后台「举报处理」可查看全部举报并标记“已处理 / 忽略”。
- **社区投票**：管理员后台「发布社区投票」填写标题、说明、2–6 个选项和结束时间，发布后作为「公告通知」板块的投票帖（带“投票”标签）；注册用户在详情页点击选项投票，每人仅一票，实时显示各选项票数、占比和总票数，到达结束时间后由链上区块时间判定自动截止。
- **意见反馈**：登录用户可从右上角头像悬停菜单进入「意见反馈」，填写建议和选填联系方式；管理员后台「用户反馈」列表可逐条回复，用户反馈页可查看“待处理/已回复”状态及管理员回复内容。
- **链上核验**：帖子详情展示交易哈希、区块号、合约地址，「核验」按钮重新调用 `getPost` 比对标题、正文、作者。
- **管理员公告与置顶**：管理后台可发布「公告通知」板块帖子（作者显示为系统管理员），可选择发布后置顶；也可在帖子列表中对任意帖子置顶/取消置顶，置顶帖排在首页最前并在卡片右上角显示「置顶」角标。
- **管理员标识**：角色为「甲方评审人员」的账户（郑翰林、何思远、林晓雯）在评论和主页的名字后面显示「管理员」标识。
- **社区功能**：20 个演示账户已全部注册，钱包密钥保存在 `docs/wallets_20_users.txt`（桌面同步一份 `20个用户钱包私钥.txt`）；链上现有 10 篇演示帖子与 14 条评论；回复通知由后端监听 `CommentAdded` 事件生成（帖子作者 `POST_COMMENT`、被回复评论作者 `COMMENT_REPLY`）；私信、用户主页、消息页未读角标、页面切换动画保持可用。

## 目录

```
blockchain-forum/
├─ chain/                              Hardhat 本地链 + Forum.sol
│  ├─ contracts/Forum.sol
│  ├─ scripts/deploy.js                部署合约
│  ├─ scripts/rebootstrap.cjs          Hardhat 重启后恢复 20 个钱包白名单/gas 并重建演示帖
│  ├─ test/Forum.test.js
│  ├─ hardhat.config.js
│  └─ deployment.json
├─ forum-server/                       Spring Boot 4.1.3 + JDK 25 + JdbcClient + web3j
├─ forum-web/                          Vue 3 + Vite + Element Plus + ethers v6
└─ docs/
   ├─ wallets_20_users.txt             20 个用户的钱包地址与私钥（仅本地演示）
   ├─ wallets_20_users.txt 副本说明    桌面 `软件设计基础\20个用户钱包私钥.txt` 可直接查看
   └─ sql/forum_demo_full.sql          当前数据库完整导出（含管理员、白名单、已注册用户、私信、通知）
```

> 重要：`wallets_20_users.txt` / `20个用户钱包私钥.txt` 里是本地 Hardhat 测试链私钥，仅用于课程演示，不要用于任何真实资产，也不要公开上传到代码仓库。

## 环境

- JDK 25（`D:\Devlop`）、Maven 3.9.16
- MySQL 5.7.36，库 `forum_demo`，`localhost:3306`，root / root
- Node.js 22+（`D:\Devlop\nodejs` 也可以用）

## 启动顺序

**1. 数据库**
当前数据库已经处于演示状态：20 个白名单客户全部注册并绑定钱包，`admin_account` 有管理员账号，`customer_whitelist.invite_code = 'admin'`，`reply_notification` 有 14 条回复通知（含 `kind` 字段区分帖子评论与被回复评论）。需要还原时导入 `docs/sql/forum_demo_full.sql`。

**2. 启动本地链（保持终端运行）**

```bash
cd chain
npm install
npx hardhat node
```

**3. 部署合约（新开终端）**

```bash
cd chain
npx hardhat run scripts/deploy.js --network localhost
# Forum deployed to: 0x5FbDB2315678afecb367f032d93F642f64180aa3
```

**4. 启动后端**

IDEA 打开 `forum-server` 运行 `ForumServerApplication`，或命令行：

```bash
cd forum-server
mvn -o -DskipTests package
java -jar target/forum-server-0.0.1-SNAPSHOT.jar
```

配置在 `application.yml`：`forum.chain.rpc-url`、`contract-address`、`admin-private-key`（Hardhat 0 号测试账户私钥，仅本地演示）、`chain-id=31337`、`faucet-eth=1`。

**5. 启动前端**

```bash
cd forum-web
npm install
npm run dev
# 打开 http://127.0.0.1:5173/#/
```

### Hardhat 节点重启后如何恢复
Hardhat 是内存链，重启后链上帖子会清空；数据库里 20 个用户和钱包地址仍然保留。执行：

```bash
cd chain
npx hardhat run scripts/deploy.js --network localhost
node scripts/rebootstrap.cjs
```

`rebootstrap.cjs` 会读取 `docs/wallets_20_users.txt`，用 Hardhat 0 号管理员账户把 20 个钱包重新加入合约白名单并补 1 ETH gas，然后重新写入 10 篇演示帖子与 14 条评论（含评审人员评论）。之后后端监听事件会重新生成回复通知（重复通知按 comment_id 去重）。数据库无需重置。

如果要彻底重来（重新生成一批新钱包和密钥）：
```sql
USE forum_demo;
UPDATE customer_account SET wallet_address = NULL, password_hash = '', last_login_at = NULL WHERE id <= 20;
UPDATE customer_whitelist SET registered = 0, registered_at = NULL, invite_code = 'admin';
TRUNCATE TABLE login_nonce;
TRUNCATE TABLE user_session;
TRUNCATE TABLE reply_notification;
TRUNCATE TABLE admin_session;
```
再重启 Hardhat 节点、部署合约，然后通过注册页或重新调用注册接口生成新密钥。

## 板块设计

| 板块按钮顺序 | ID | 板块 | 说明 |
|---|---|---|---|
| 1 | 1 | 区块链技术 | 智能合约、钱包与链上存储 |
| 2 | 2 | 项目开发 | 需求、设计、接口与联调 |
| 3 | 3 | 学习交流 | 课程笔记、技术分享与问答 |
| 4 | 4 | 校园生活 | 校园活动与日常交流 |
| 5 | 6 | 闲聊灌水 | 轻松话题自由讨论 |
| 6（最后） | 5 | 公告通知 | 课程与小组公告 |

- 首页板块条可切换：全部 / 区块链技术 / 项目开发 / 学习交流 / 校园生活 / 闲聊灌水 / 公告通知（公告通知固定在最后）；板块切换与分页切换带淡入淡出和位移动画；置顶帖优先排序。
- 发帖页必须选择板块，调用 `createPost(category, title, content)` 写入链上；帖子卡片和详情页显示板块标签。

## 用户注册与登录

- 20 位白名单客户：张伟、李娜、王强、刘洋、陈静、杨帆、赵敏、黄磊、周婷、吴昊、徐丽、孙浩、马倩、朱鹏、胡雪、郑翰林、何思远、林晓雯、罗天宇、秦子昂。
- 统一邀请码：`admin`（不区分大小写，姓名需匹配白名单）。初始 20 个账户均已注册，私钥见 `docs/wallets_20_users.txt`；白名单可在管理后台继续新增/删除（当前另有管理员手工新增的未注册客户）。
- 注册页 `/#/register`：姓名 + 邀请码 → 校验白名单 → 生成钱包地址/私钥、写入 `customer_account.wallet_address`、加入合约白名单并转入 1 ETH → 页面一次性展示地址与私钥。
- 登录页 `/#/login`：输入私钥 → 本地 `new Wallet(privateKey)` 推导地址 → `/api/auth/nonce` 获取 5 分钟一次性消息 → 本地签名 → `/api/auth/login` 验签 → 发 token。私钥不上传后端、不存数据库。

## 管理员后台

- 入口：`http://127.0.0.1:5173/#/admin/login`（用户登录页底部也有「管理员登录入口」链接）。
- 初始账号：`admin`，密码：`admin123`（数据库 `admin_account` 中存 PBKDF2-SHA256 哈希，格式 `pbkdf2_sha256$120000$盐$哈希`）。
- 登录后进入 `/#/admin`（暗色侧栏分区：内容与发布 / 举报与反馈 / 用户与白名单）：
  - 统计卡片：用户总数、已注册、未注册、已绑定钱包（当前 20 / 20 / 0 / 20）。
  - **发布公告通知**：填写标题和正文、选择是否「发布后置顶」，后端用管理员账户调用合约 `createPost(5, ...)` 写入公告通知板块，作者显示为「系统管理员」并带管理员标识。
  - **帖子与置顶管理**：列出链上全部帖子（板块、标题、作者、评论数、是否置顶），可一键「置顶 / 取消置顶」，调用合约 `setPinned(postId, bool)`；置顶帖在首页卡片右上角显示「置顶」角标。点击「查看」会在当前页弹出带动画的帖子详情弹窗，显示板块、标题、作者、正文、链上交易信息与全部评论（评审人员带管理员标识），底部有评论输入框和「发表评论 / 发表回复」按钮，可按评论回复并以系统管理员身份上链；支持点击遮罩、右上角关闭按钮或 Esc 关闭，不会离开管理后台。
  - **统一修改邀请码**：输入新值应用到 `customer_whitelist` 全部记录。
  - **全部用户表格**：ID、姓名、客户编号、角色、启用状态、钱包地址、邀请码、白名单注册状态、最近登录、编辑按钮，支持关键词搜索、角色/注册状态/账号状态筛选与分页（每页 10 人）。
  - **新增白名单**：点击「新增白名单」，填写姓名、客户编号（可留空，系统自动生成如 CUST-2026-0021）、角色和邀请码，保存后同时创建未绑定钱包的 `customer_account` 记录和 `customer_whitelist` 白名单记录，新客户即可用姓名 + 邀请码注册并领取钱包。
  - **删除白名单**：每行操作列有「删除」按钮，二次确认后删除白名单及对应客户账户、钱包绑定、登录会话/随机数和相关私信、回复通知，并把已绑定钱包地址从合约白名单禁用；链上已发布的帖子和评论不会被删除（不可篡改）。
  - **编辑用户**：可修改姓名、客户编号、角色、启用状态、钱包地址（0x+40 位十六进制或留空）、邀请码、白名单是否已注册；保存时同时更新 `customer_account` 与 `customer_whitelist`；钱包地址变化时同步合约 `setAllowed(旧地址,false)` / `setAllowed(新地址,true)`。
  - **发布社区投票**：填写投票标题、说明、2–6 个选项与结束时间 → 后端用管理员私钥调用合约 `createPollPost` 上链，归入公告通知板块。
  - **举报处理**：列表展示举报 ID、类型、帖子/评论 ID、举报人、原因、补充说明、时间与状态；支持状态筛选、关键词搜索与分页；可点「已处理」或「忽略」，也可点对象查看帖子弹窗。
  - **用户反馈**：列表展示反馈人、联系方式、内容与状态，支持状态筛选、关键词搜索与分页；管理员可在每条反馈下方输入回复并「发送回复 / 更新回复」；回复后用户反馈页变为「已回复」并显示回复内容。
- 管理员会话存 `admin_session`，token 有效期 24 小时，放 `localStorage.forum_admin_token`。

## 数据库分工

| 对象 | 类型 | 内容 |
|---|---|---|
| `Forum.sol`（链上） | 合约 | 帖子、评论、板块、作者地址、时间、链上计数；无修改/删除接口 |
| `customer_account` | 表 | 客户与系统管理员资料、角色、状态、绑定钱包地址（不存私钥/明文密码）；`SYS-ADMIN` 行是系统管理员（绑定 Hardhat 0 号账户），不显示在管理后台客户列表中，仅用于承接管理员公告/评论作者 |
| `customer_whitelist` | 表 | 白名单姓名、邀请码（统一 `admin`）、是否已注册 |
| `admin_account` / `admin_session` | 表 | 管理员账号（PBKDF2 密码哈希）与管理员会话 |
| `login_nonce` / `user_session` | 表 | 钱包登录随机消息与用户会话 |
| `direct_message` | 表 | 私信历史与已读时间 |
| `reply_notification` | 表 | 监听链上 `CommentAdded` 生成的回复通知 |
| `v_message_detail` | 视图 | 私信 + 收发双方姓名 |

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 白名单注册 `{name, inviteCode}` → `{walletAddress, privateKey, name}` |
| POST | `/api/auth/nonce` | 获取登录随机消息 `{walletAddress}` |
| POST | `/api/auth/login` | 钱包签名登录 `{walletAddress, signature}` → `{token, user}` |
| GET | `/api/auth/me` | 当前用户资料（Bearer token） |
| POST | `/api/auth/logout` | 注销用户会话 |
| GET | `/api/users/{id}` | 用户资料 + 链上发帖/评论数 |
| GET | `/api/users/by-wallet?address=` | 按钱包地址查用户 |
| POST | `/api/admin/login` | 管理员登录 `{username, password}` → `{token, username}` |
| GET | `/api/admin/me` | 管理员信息（Bearer admin token） |
| POST | `/api/admin/logout` | 管理员注销 |
| GET | `/api/admin/users` | 全部用户 + 白名单信息 |
| PUT | `/api/admin/users/{id}` | 编辑用户/白名单/钱包地址 `{name, customerNo, role, status, walletAddress, inviteCode, registered}` |
| POST | `/api/admin/invite-code` | 批量修改全部白名单邀请码 `{inviteCode}` |
| POST | `/api/admin/whitelist` | 新增白名单 `{name, customerNo?, role?, inviteCode}` → `AdminUserView` |
| DELETE | `/api/admin/whitelist/{customerId}` | 删除白名单及关联客户记录（已绑定钱包会禁用合约白名单） |
| POST | `/api/admin/announcements` | 管理员发布公告通知 `{title, content, pinned}` → `{postId, txHash, pinned}` |
| PUT | `/api/admin/posts/{postId}/pin` | 管理员置顶/取消置顶 `{pinned}` → `{postId, pinned, txHash}` |
| POST | `/api/admin/posts/{postId}/comments` | 管理员在后台发表评论或回复评论 `{content, replyToId?}`（replyToId=0 为普通评论）→ `{postId, commentId, replyToId, txHash}` |
| POST | `/api/admin/polls` | 管理员发布社区投票 `{title, content, options[2-6], endTime(Unix 秒)}` → `{postId, txHash, endTime}` |
| GET | `/api/admin/reports` | 管理员查看全部举报 |
| PUT | `/api/admin/reports/{id}` | 管理员处理举报 `{status: RESOLVED 或 IGNORED}` |
| GET | `/api/admin/feedback` | 管理员查看全部用户反馈 |
| PUT | `/api/admin/feedback/{id}/reply` | 管理员回复反馈 `{reply}` |
| POST | `/api/reports` | 登录用户提交举报 `{targetType: POST/COMMENT, postId, commentId?, reason, detail?}` |
| POST | `/api/feedback` | 登录用户提交反馈 `{content, contact?}` |
| GET | `/api/feedback/mine` | 登录用户查看自己的反馈及管理员回复 |
| GET | `/api/messages/conversations?userId=` | 私信会话列表 |
| GET | `/api/messages/unread?userId=` | 未读汇总 |
| GET | `/api/messages/{peerId}?userId=` | 打开对话并标对方消息已读 |
| POST | `/api/messages/{peerId}` | 发私信 `{senderId, content}` |
| GET | `/api/notifications?userId=` | 回复我的通知列表 |
| POST | `/api/notifications/{id}/read` | 单条通知已读 |
| POST | `/api/notifications/read-all` | 全部通知已读 |

## 智能合约接口（`chain/contracts/Forum.sol`）

- `createPost(uint256 category, string title, string content)`：仅白名单可调用；category 1..6；标题 ≤150 字节、正文 ≤4500 字节；触发 `PostCreated`
- `addComment(uint256 postId, string content)`：仅白名单可调用；评论 ≤1500 字节；触发 `CommentAdded`
- `addCommentWithReply(uint256 postId, string content, uint256 replyToId)`：回复某条评论（普通用户与管理员共用），链上校验 replyToId 必须属于同一帖子并记录在 Comment 结构体中
- `addCommentWithReply(uint256 postId, string content, uint256 replyToId)`：回复某条评论（普通用户与管理员共用），链上校验 replyToId 必须属于同一帖子并记录在 Comment 结构体中
- `getPost(id)`、`getPostAuthor(id)`、`getPostTitle(id)`
- `getPosts(offset, limit)`（全部，最新优先）、`getPostsByCategory(category, offset, limit)`（按板块，最新优先）
- `getComments(postId)`、`getCommentCount(postId)`、`commentCountByPost(postId)`、`categoryPostCount(category)`
- `getPostsByAuthor(address)`、`authorPostCount(address)`、`authorCommentCount(address)`
- `likePost(postId)` / `dislikePost(postId)`、`likeComment(commentId)` / `dislikeComment(commentId)`：白名单地址可调用，同一账号重复点击同一态度会取消，赞与踩互斥；计数保存在 `postLikes/postDislikes/commentLikes/commentDislikes`
- `createPollPost(title, content, options[2-6], endTime)`：仅管理员可调用，创建投票帖并记录选项与截止时间；`vote(postId, optionIndex)` 注册用户每人一票；`getPoll` / `getPollResults` / `getPollVoterChoice` / `isPollPost` 查询投票
- 频率限制常量：`POST_COOLDOWN = 30` 秒、`COMMENT_COOLDOWN = 10` 秒（管理员地址不受限）
- `setPinned(uint256 postId, bool pinned)`：仅管理员（部署者）可调用，修改帖子的置顶状态并触发 `PostPinned`
- `setAllowed(address, bool)`：仅管理员（部署者）可调用
- **没有** 修改或删除帖子/评论的函数

## 验证方式

1. 首页切换板块，确认只显示对应板块帖子；进入详情页看到交易哈希、区块号、板块标签、合约地址，点「核验」重新读合约比对标题、正文、作者，显示核验通过。 管理员回复评论后，详情页对应评论下方显示「回复 @某人」引用块。 点赞/点踩后计数与高亮即时更新；连续发两条评论会触发“评论太频繁”提示；管理员可在后台发布投票并由用户投票。
2. 独立查合约（不经过后端和 MySQL）：
   ```bash
   cd chain
   npx hardhat console --network localhost
   const f = await ethers.getContractAt("Forum", "0x5FbDB2315678afecb367f032d93F642f64180aa3")
   await f.postCount()
   await f.categoryPostCount(1)
   await f.getPost(1)
   await f.getComments(1)
   ```
3. 用 20 个用户中任意一个的私钥在 `/#/login` 登录（如张伟：密钥文件第 1 条），可在消息页看到演示评论产生的回复通知，可发帖/评论。
4. 管理员后台修改邀请码、编辑某位用户的白名单信息或钱包地址后，刷新论坛/数据库可看到对应变化。

## 说明

- Hardhat 节点重启后链上数据清空，按「Hardhat 节点重启后如何恢复」执行 `deploy.js` + `rebootstrap.cjs` 即可保留当前 20 个用户及其密钥；管理员公告、社区投票、点赞与举报/反馈对应的链上数据需在后台重新发布，MySQL 中的举报/反馈记录会保留。
- 修改钱包地址会同步合约白名单，但新地址若没有测试币需要自行充值；管理员后台只改绑定关系，不掌握用户私钥。
- 前端苹果风格、顶栏固定、页面切换动画、消息页未读角标和「回复我的」返回逻辑保持。
