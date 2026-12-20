# 基于区块链的校园技术社区

> 西南科技大学《软件项目开发与实践》课程设计  
> 姓名：羊瀚　学号：5120244007　班级：信安2402  
> 设计报告：[羊瀚_5120244007_软件开发实践报告.pdf](./羊瀚_5120244007_软件开发实践报告.pdf)

一个“内容上链存证 + 账户与协作链下处理”的校园技术社区论坛。帖子、评论、板块、置顶、点赞点踩、社区投票全部保存在 Solidity 智能合约中，由前端通过 ethers.js 直读直写；账户、白名单、登录会话、私信、回复通知、举报、意见反馈由 Spring Boot + MySQL 提供。读者可以核对交易哈希、区块高度与合约地址，验证帖子内容是否被改动。

---

## 一、提交内容

```text
.
├─ src/                                   完整可运行源代码
│  ├─ chain/                              Hardhat 本地链 + Forum.sol 智能合约
│  ├─ forum-server/                       Spring Boot 后端
│  ├─ forum-web/                          Vue 3 前端
│  └─ docs/
│     ├─ sql/forum_demo_full.sql          数据库结构与演示数据（10 表 + 1 视图）
│     └─ wallets_20_users.txt             20 个演示用户的钱包地址与私钥
├─ README.md                              本文件
└─ 羊瀚_5120244007_软件开发实践报告.pdf   课程设计报告
```

`src/` 中另保留了项目的详细功能说明 `README.md` 与接手分析 `PROJECT_ANALYSIS.md`，可作为设计和二次开发的补充材料。

## 二、功能概览

- **游客**：浏览帖子、按板块筛选、查看帖子详情、投票结果、用户主页、链上存证核验、注册、登录。
- **白名单注册**：姓名 + 邀请码匹配 `customer_whitelist` 且未注册后，后端生成钱包、写入 `customer_account.wallet_address`、调用合约 `setAllowed` 并转入 1 ETH 测试币；私钥只在注册成功时显示一次，不写入数据库。
- **钱包签名登录**：后端生成一次性 nonce 消息，浏览器用私钥签名，后端验签通过后签发 7 天用户 token；私钥只保存在浏览器 `sessionStorage`。
- **发帖与评论**：标题 ≤150 字节、正文 ≤4500 字节，发帖冷却 30 秒；评论 ≤1500 字节，评论冷却 10 秒；支持评论的二级回复；这些限制由合约强制执行。
- **点赞 / 点踩**：帖子和评论都支持，同一用户可取消或切换态度，赞踩互斥。
- **社区投票**：管理员在后台发起，2–6 个选项，帖子归入“公告通知”板块；白名单用户每人一票，不可改票，截止时间按链上区块时间判定。
- **链上存证**：详情页展示交易哈希、区块高度、合约地址，点击“核验”会重新读取合约并比对标题、正文与作者。
- **私信与回复通知**：私信会话与未读数；评论和回复会由后端事件监听生成 `POST_COMMENT` / `COMMENT_REPLY` 两类通知，可逐条或全部标记已读。
- **举报与反馈**：用户可举报帖子/评论、提交意见反馈；管理员在后台处理举报状态、回复反馈。
- **管理后台**：账号密码登录；用户与白名单管理、统一改邀请码、发布公告、发起投票、置顶/取消置顶、管理员评论与回复、举报处理、反馈回复。
- **链上内容不可修改、不可删除**：合约不提供更新/删除帖子或评论的方法；举报只记录与更新状态，不删除链上内容。

## 三、系统架构

```text
浏览器 · Vue 3 (Vite dev server: 5173)
 ├─ ethers.js 直接 JSON-RPC ──▶ Hardhat 节点 (8545) · Forum.sol
 │     读：帖子 / 评论 / 投票 / 赞踩 / 置顶 / 作者地址
 │     写：用户私钥（sessionStorage）在浏览器本地签名后发交易
 │
 └─ /api（Vite 代理）──────────▶ Spring Boot (8080) ──▶ MySQL forum_demo (3306)
        ├─ 账户、白名单、登录 nonce 与会话、私信、通知、举报、反馈
        ├─ 管理员私钥代签：公告、投票、置顶、管理员评论、白名单授权
        └─ 每 2 秒轮询 CommentAdded 事件 → 写入 reply_notification
```

### 数据职责

| 数据 | 存放位置 | 说明 |
|---|---|---|
| 帖子、评论、板块计数、置顶、赞踩、投票、链上白名单 | `Forum.sol` 合约 | 内容唯一事实源；无修改/删除接口 |
| 账户、白名单、邀请码、管理员账号 | MySQL | `customer_account`、`customer_whitelist`、`admin_account` |
| 用户 nonce 与登录会话、管理员会话 | MySQL | `login_nonce`、`user_session`、`admin_session` |
| 私信、回复通知、举报、反馈 | MySQL | `direct_message`、`reply_notification`、`content_report`、`feedback` |
| 作者姓名、角色等展示信息 | 前端读链后再查后端 `/api/users/by-wallet` | 查不到时降级为短钱包地址或“系统管理员” |

MySQL 中没有 `post`、`comment` 表，也没有 `POST /api/posts` 之类发帖接口；发帖和评论必须由用户钱包签名后直接调用合约。管理员在后台的公告、投票、置顶与评论由后端用管理员私钥代签。

### 技术栈

| 层次 | 技术 | 版本 |
|---|---|---|
| 智能合约 | Solidity + Hardhat | 0.8.24 / Hardhat 2.x（实际测试 2.30.0） |
| 后端 | Spring Boot + JDK + JdbcClient + web3j | 4.1.3 / Java 25.0.2 / Spring 内置 / 4.12.3 |
| 前端 | Vue + Vite + Vue Router + Element Plus + ethers + Axios | 3.5 / 8.4.3 / 4.6（hash）/ 2.14 / 6.17 / 1.x |
| 数据库 | MySQL | 5.7.36（演示环境，utf8mb4） |
| 链 | Hardhat 内存链 | chainId 31337，RPC `http://127.0.0.1:8545` |

合约固定部署地址：`0x5FbDB2315678afecb367f032d93F642f64180aa3`（Hardhat 默认账户 #0 部署时确定性地址）。

## 四、工程目录

```text
src/
├─ chain/
│  ├─ contracts/Forum.sol              唯一业务合约（帖子、评论、投票、赞踩、白名单）
│  ├─ scripts/deploy.js                部署合约并写入 deployment.json
│  ├─ scripts/rebootstrap.cjs          Hardhat 重启后恢复白名单/gas，并在空链时重建 10 帖 14 评
│  ├─ test/Forum.test.js               7 个合约测试
│  ├─ hardhat.config.js                Solidity 0.8.24，optimizer 200，chainId 31337
│  ├─ deployment.json                  最近一次部署的地址、chainId、网络、时间
│  ├─ package.json / package-lock.json
│  └─ node_modules/                    （不随仓库提交，首次运行需 npm install）
├─ forum-server/
│  ├─ pom.xml                          Spring Boot 4.1.3 / Java 25 / web3j 4.12.3
│  └─ src/main/
│     ├─ resources/application.yml     数据源、链 RPC、合约地址、管理员私钥默认值
│     └─ java/com/example/forum/
│        ├─ common/                    统一响应、异常处理、分页、密码工具
│        ├─ config/                    CORS 配置
│        ├─ dto/                       请求/响应对象
│        ├─ model/                     实体
│        ├─ repository/                JdbcClient 手写 SQL（8 个仓储）
│        ├─ service/                   9 个服务（含链交互、事件监听、代签）
│        └─ web/                       7 个 REST 控制器（33 个接口）
├─ forum-web/
│  ├─ package.json / package-lock.json
│  ├─ vite.config.js                   127.0.0.1:5173，/api 代理到 8080
│  ├─ index.html / public/
│  └─ src/
│     ├─ main.js / App.vue / 四个 CSS 文件
│     ├─ currentUser.js / messageState.js
│     ├─ api/                          http.js、forum.js、admin.js
│     ├─ chain/                        Forum.abi.json、forum.js（ethers 读写封装）
│     ├─ components/                   AppIcon、ReportDialog
│     ├─ router/                       11 条业务路由与守卫
│     ├─ utils/format.js
│     └─ views/                        11 个页面（PostList、PostDetail、…、AdminDashboard）
└─ docs/
   ├─ sql/forum_demo_full.sql          完整库结构与演示数据
   └─ wallets_20_users.txt             20 个演示用户的钱包地址/私钥（仅本地演示）
```

## 五、环境要求

| 软件 | 要求 | 本机验证版本 |
|---|---|---|
| 操作系统 | Windows 10/11；Linux/macOS 使用等价工具即可 | Windows 11 |
| JDK | **25**（`pom.xml` 指定 `java.version=25`） | 25.0.2 |
| Maven | 3.9+ | 3.9.16 |
| Node.js | ≥ 20.19 或 ≥ 22.12（Vite 8 要求） | 24.22.3 |
| MySQL | 5.7+（utf8mb4） | 5.7.36 |
| 浏览器 | Chrome / Edge 等现代浏览器 | Edge |

> 说明：首次执行 Hardhat 编译需要下载 Solidity 0.8.24 编译器，`npm install` 也需要访问 npm 源；如果处于离线环境，请确保依赖与编译器缓存已经准备好（本项目开发机可用 `mvn -o` 离线构建后端）。

## 六、编译与运行

建议按 **MySQL → Hardhat 节点 → 部署与种子脚本 → 后端 → 前端** 的顺序启动。以下命令均从提交仓库根目录开始。

### 6.1 准备数据库

项目默认连接 `jdbc:mysql://localhost:3306/forum_demo`，账号 `root/root`。

`src/docs/sql/forum_demo_full.sql` 是可完整恢复演示环境的 dump（包含表结构、数据、视图，以及 20 个已注册客户、管理员、种子通知）。导入：

```bat
:: Windows CMD
mysql -uroot -proot --default-character-set=utf8mb4 < src\docs\sql\forum_demo_full.sql
```

PowerShell 不支持 `<` 重定向，可用：

```powershell
cmd /c "mysql -uroot -proot --default-character-set=utf8mb4 < src\docs\sql\forum_demo_full.sql"
```

注意：dump 开头有 `DROP DATABASE IF EXISTS forum_demo`，会**清空并重建** `forum_demo`，请确认没有要保留的数据再执行。  
如果本机 MySQL 账号/端口不同，请修改 `src/forum-server/src/main/resources/application.yml` 中的 `spring.datasource`。

### 6.2 启动本地链并部署合约

**终端 A（保持运行）：**

```bash
cd src/chain
npm install
npx hardhat node
```

**终端 B：**

```bash
cd src/chain
npx hardhat run scripts/deploy.js --network localhost
# 预期输出：Forum deployed to: 0x5FbDB2315678afecb367f032d93F642f64180aa3

node scripts/rebootstrap.cjs
```

`rebootstrap.cjs` 会读取 `src/docs/wallets_20_users.txt`，对 20 个演示钱包执行：

1. 若未加入白名单，调用 `setAllowed(address, true)`；
2. 若余额低于 0.2 ETH，补 1 ETH 作为 gas；
3. 如果 `postCount == 0`，写入 10 篇演示帖子和 14 条评论（作者交错以避开冷却）。

链上出现 **10 篇帖子、14 条评论** 即初始化成功。链上已存在帖子时，脚本只恢复白名单与 gas，不会重复造帖。

### 6.3 启动后端

**终端 C：**

```bash
cd src/forum-server
mvn -DskipTests package
java -jar target/forum-server-0.0.1-SNAPSHOT.jar
```

- 若本机依赖已经缓存且无法联网，可用离线构建：`mvn -o -DskipTests package`。
- Windows 下如果后端已经在运行，打包前需先停掉占用 jar 的 Java 进程。
- 也可以在 IntelliJ IDEA 中打开 `forum-server`，运行 `com.example.forum.ForumServerApplication`。
- 看到 `Started ForumServerApplication` 后，访问 `http://127.0.0.1:8080/api/users/1` 应返回用户数据。

### 6.4 启动前端

**终端 D：**

```bash
cd src/forum-web
npm install
npm run dev
```

打开：

- 论坛前台：<http://127.0.0.1:5173/#/>
- 管理后台：<http://127.0.0.1:5173/#/admin/login>

Vite 会把 `/api` 请求代理到 `http://127.0.0.1:8080`。`npm run build` 可生成 `dist/`，但生产部署时需由 Nginx 等 Web 服务器托管静态文件并把 `/api` 反向代理到 8080（Vite 自带代理仅用于开发）。

### 6.5 演示账号

| 角色 | 入口 | 凭据 |
|---|---|---|
| 管理员 | `#/admin/login` | `admin` / `admin123` |
| 普通用户 | `#/login` | 使用 `src/docs/wallets_20_users.txt` 中任一用户的钱包私钥进行签名登录（登录页输入私钥，不输入密码） |
| 可注册体验账号 | `#/register` | 姓名 `李佳炜`，邀请码 `admin`（当前唯一未注册的白名单用户） |

`wallets_20_users.txt` 中的私钥仅用于本地 Hardhat 测试链；不要用于任何真实资产。仓库如公开，请先移除该文件或改为私有仓库。

### 6.6 Hardhat 节点重启后的恢复

Hardhat 节点是**内存链**，重启后帖子、评论、公告、投票、置顶、赞踩都会清空，而 MySQL 账户数据保留。因此每次重启链后要执行：

```bash
cd src/chain
npx hardhat run scripts/deploy.js --network localhost
node scripts/rebootstrap.cjs
```

如果链上曾产生 `comment_id > 14` 的评论，链重建后新评论编号会与旧链下通知冲突；保留原数据库时先执行：

```sql
USE forum_demo;
DELETE FROM reply_notification WHERE comment_id > 14;
```

也可以重新导入 `src/docs/sql/forum_demo_full.sql` 彻底恢复初始演示数据。链重启后建议同时重启后端（或至少刷新页面），管理员公告/投票/置顶/赞踩需要重新在后台发布或操作。

## 七、配置说明

### 后端（`src/forum-server/src/main/resources/application.yml`）

| 配置 | 默认值 | 可覆盖环境变量 |
|---|---|---|
| `server.port` | `8080` | — |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/forum_demo?...` | — |
| `spring.datasource.username` | `root` | — |
| `spring.datasource.password` | `root` | `DB_PASSWORD` |
| `forum.chain.rpc-url` | `http://127.0.0.1:8545` | `FORUM_RPC_URL` |
| `forum.chain.contract-address` | `0x5FbDB2315678afecb367f032d93F642f64180aa3` | `FORUM_CONTRACT_ADDRESS` |
| `forum.chain.admin-private-key` | Hardhat #0 默认私钥 | `FORUM_ADMIN_PRIVATE_KEY` |
| `forum.chain.chain-id` | `31337` | — |
| `forum.chain.faucet-eth` | `1` | — |

### 前端

| 变量 | 默认值 | 说明 |
|---|---|---|
| `VITE_CHAIN_RPC_URL` | `http://127.0.0.1:8545` | 浏览器直连的链 RPC |
| `VITE_FORUM_CONTRACT_ADDRESS` | `0x5FbDB2315678afecb367f032d93F642f64180aa3` | Forum 合约地址 |

修改合约（`Forum.sol`）后需：`npx hardhat compile && npx hardhat test` → 复制新 ABI 到 `src/forum-web/src/chain/Forum.abi.json`（保留 `{ "abi": [...] }` 包装）→ 重新部署并 `rebootstrap` → 重启后端。若改了管理员私钥，需同步 `FORUM_ADMIN_PRIVATE_KEY`（以及 `rebootstrap.cjs` 中的 Hardhat #0 私钥）。

## 八、测试与验证

```bash
# 合约测试（预期 7 passing）
cd src/chain
npx hardhat test

# 前端生产构建（只有 chunk 体积警告，无错误）
cd src/forum-web
npm run build

# 后端打包（需先停止运行中的后端）
cd src/forum-server
mvn -DskipTests package
```

合约测试覆盖：白名单发帖、帖子/评论上链与分页、评论回复、管理员置顶、赞踩切换与冷却、投票与截止、确认不存在修改/删除接口。演示环境已手工验证注册、钱包登录、发帖评论、回复通知、点赞点踩、投票、举报反馈、后台治理与链上核验。

## 九、已知限制与注意事项

1. **Hardhat 是内存链**，不持久化，重启即清空；恢复见 6.6 节。演示前不要关闭链节点。
2. **消息与通知接口的鉴权缺口**：`/api/messages/**` 与 `/api/notifications/**` 目前仍以请求参数 `userId` 判断用户，未校验 Bearer token；仅适合本地演示，公网部署前应改为从 token 解析当前用户并补越权测试。
3. **默认凭据**：`admin/admin123`、邀请码 `admin`、数据库 `root/root`、Hardhat #0 管理员私钥均为演示配置，不可用于真实环境。
4. **链上内容不可编辑或删除**是设计目标；举报处理只记录状态，不删除链上原文。
5. 前端全量引入 Element Plus，构建产物 JS 约 1.5 MB、CSS 约 435 kB，演示环境可接受。
6. 后端事件监听每 2 秒从区块 0 扫描 `CommentAdded` 日志；当前 10 帖 14 评规模足够，数据量增大后应增加区块游标或链下索引。
7. 用户私钥保存在浏览器 `sessionStorage`，关闭标签页后需重新输入私钥登录；私钥不会上传服务器。

## 十、答辩演示建议

1. 打开首页，展示 6 个板块 Tab、计数和 10 篇种子帖；按板块筛选并翻页。
2. 进入任意帖子，指出右侧“链上存证”铭牌中的交易哈希、区块高度、合约地址，点击“核验”查看通过提示。
3. 使用 `src/docs/wallets_20_users.txt` 中“张伟”的私钥登录；发表评论或回复、点赞，演示 10 秒/30 秒冷却提示。
4. 切换到另一账号查看消息页的“回复我的”通知（`POST_COMMENT` / `COMMENT_REPLY`），演示未读角标。
5. 使用 `admin/admin123` 进入管理后台，依次展示“内容与发布”“举报与反馈”“用户与白名单”三个工作区；发布一条公告或投票并置顶。
6. 以普通用户提交举报或反馈，回到后台处理并回复。
7. 如被问及链上数据恢复，展示 6.6 节的 `deploy.js` + `rebootstrap.cjs` 流程，并说明内存链与持久化链的差异。

更多功能说明见 `src/README.md`，设计与实现细节见设计报告及 `src/PROJECT_ANALYSIS.md`。
