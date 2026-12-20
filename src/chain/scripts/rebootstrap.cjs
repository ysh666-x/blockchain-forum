/**
 * Hardhat 链重启并重新部署合约后，用本脚本按 docs/wallets_20_users.txt 中的 20 个钱包恢复：
 * 1) 重新加入合约白名单并补充测试币（gas）；
 * 2) 若链上还没有帖子，则重新写入演示帖子与评论。
 * 用法：先启动 npx hardhat node 并部署，再执行 node scripts/rebootstrap.cjs
 */
const fs = require('fs')
const path = require('path')
const { ethers } = require('ethers')

const RPC = 'http://127.0.0.1:8545'
const ADMIN_KEY = '0xac0974bec39a17e36ba4a6b4d238ff944bacb478cbed5efcae784d7bf4f2ff80'
const chainDir = path.join(__dirname, '..')
const deployment = JSON.parse(fs.readFileSync(path.join(chainDir, 'deployment.json'), 'utf8'))
const artifact = JSON.parse(fs.readFileSync(path.join(chainDir, 'artifacts/contracts/Forum.sol/Forum.json'), 'utf8'))
const keysPath = path.join(chainDir, '..', 'docs', 'wallets_20_users.txt')
const keysText = fs.readFileSync(keysPath, 'utf8')

const POSTS = [
  { by: '张伟', category: 1, title: '智能合约存储帖子与评论的实践记录', content: '我们把论坛的帖子和评论都放进了 Forum 智能合约里：Post 和 Comment 结构体保存正文、作者地址和区块时间，createPost/addComment 只允许白名单地址调用，前端用 ethers.js 发交易并展示交易哈希。MySQL 里已经不再保存帖子正文，合约才是唯一数据源。' },
  { by: '李娜', category: 2, title: '轻量级去中心化论坛系统的迭代计划', content: '本周完成注册白名单（姓名和邀请码校验）、钱包分发、私钥签名登录，以及管理员后台。下一步计划把板块筛选做完整，并补充更多链上核验演示用例，确保甲方现场抽查任意一条帖子都能验证通过。' },
  { by: '王强', category: 3, title: 'Solidity 初学者笔记：struct、mapping 与事件', content: '今天整理了几个基础点：struct 可以把一条帖子的字段打包在一起；mapping 用来按 id 查帖子和评论；事件 PostCreated、CommentAdded 会记录在交易日志里，后端可以监听事件生成回复通知。最重要的是 msg.sender 不能由前端伪造。' },
  { by: '刘洋', category: 4, title: '本周课程实验安排与自习室推荐', content: '周三下午三点在实验楼 302 进行课程答疑，大家记得带上电脑和项目文档。图书馆四楼靠窗的位置比较安静，适合做链上核验测试，晚上人会多一点，建议提前去占座。' },
  { by: '陈静', category: 5, title: '关于本周五项目中期检查的通知', content: '请各组在本周五前准备好演示环境：本地链接入、合约部署、白名单注册、登录、发帖评论和核验流程都要能现场演示。演示时请用检测工具抽查一条帖子，确认链上内容与页面显示一致。' },
  { by: '杨帆', category: 6, title: '大家第一台写代码的电脑是什么配置？', content: '突然好奇，大家第一次写代码用的是什么电脑？我先来：一台旧笔记本，内存只有 8G，打开 IDEA 都要等半天，但当时写个 Hello World 还是特别开心。现在跑本地链和前端终于不卡了。' },
  { by: '赵敏', category: 1, title: '为什么钱包地址不能当密码用', content: '钱包地址是公开的，就像银行卡号，谁都能看到；真正用来签名的是私钥。登录时钱包对随机消息签名，后端验签通过才会发 token，所以光知道地址既登录不了，也发不了帖。' },
  { by: '黄磊', category: 2, title: 'Vue 3 + ethers.js 调用合约踩坑记录', content: '记录几个坑：ethers v6 的合约返回是 Result 对象，struct 字段按名字取值；发交易后要 await tx.wait() 再刷新；解析事件时用 contract.interface.parseLog；查询交易哈希要用 queryFilter 把事件按 id 建映射，详情页才能展示每篇帖子的 txHash。' },
  { by: '周婷', category: 3, title: '分享一份 Hardhat 本地链常用命令清单', content: '常用命令：npx hardhat node 启动本地链；npx hardhat compile 编译合约；npx hardhat test 运行测试；npx hardhat run scripts/deploy.js --network localhost 部署合约；npx hardhat console --network localhost 可以直接查 postCount 和 getPost。' },
  { by: '吴昊', category: 4, title: '周末篮球友谊赛报名', content: '周六下午四点在东操场组织一场篮球友谊赛，欢迎各年级同学报名。就当做完项目后的放松，现场提供饮用水，想参加的在下面评论报名就行。' },
]

const COMMENTS = [
  { post: 0, by: '李娜', content: '上链后每条记录都带交易哈希，核验起来确实直观。' },
  { post: 0, by: '王强', content: '合约没有改删接口这一点设计得很好，符合不可篡改要求。' },
  { post: 1, by: '张伟', content: '管理员后台可以统一改邀请码，演示的时候方便很多。' },
  { post: 2, by: '周婷', content: '补充一下，mapping 不能直接遍历，需要额外维护 id 数组。' },
  { post: 3, by: '陈静', content: '收到，周三下午实验楼 302 见。' },
  { post: 4, by: '赵敏', content: '好，我们组会提前把链节点和合约部署好。' },
  { post: 4, by: '黄磊', content: '演示时也可以直接打开详情页点核验按钮。' },
  { post: 5, by: '吴昊', content: '我第一台是台式机，开机风扇像拖拉机。' },
  { post: 6, by: '刘洋', content: '讲得很清楚，地址公开、私钥签名这两个概念不能混。' },
  { post: 7, by: '杨帆', content: 'Result 对象这个坑我也踩了，按字段名取值就正常。' },
  { post: 8, by: '孙浩', content: '收藏了，hardhat console 确实比翻文档快。' },
  { post: 9, by: '马倩', content: '报名，算我一个。' },
  { post: 4, by: '郑翰林', content: '评审视角：公告通知和置顶功能很实用，演示时也能快速找到重点内容。' },
  { post: 0, by: '何思远', content: '从验收角度看，交易哈希和核验入口都能现场抽查，符合项目要求。' },
]

function parseKeys(text) {
  const users = []
  const re = /\d+\.\s*(.+?)（(CUST-\d+-\d+)）\s*\r?\n\s*钱包地址：(0x[0-9a-fA-F]{40})\s*\r?\n\s*钱包私钥：(0x[0-9a-fA-F]{64})/g
  let m
  while ((m = re.exec(text)) !== null) {
    users.push({ name: m[1].trim(), customerNo: m[2], address: m[3], privateKey: m[4] })
  }
  return users
}

async function main() {
  const provider = new ethers.JsonRpcProvider(RPC, 31337)
  const admin = new ethers.NonceManager(new ethers.Wallet(ADMIN_KEY, provider))
  const contract = new ethers.Contract(deployment.address, artifact.abi, admin)
  const users = parseKeys(keysText)
  if (users.length !== 20) throw new Error(`密钥文件解析到 ${users.length} 个账户，应为 20 个`)
  console.log('parsed wallets:', users.length)

  for (const user of users) {
    if (!(await contract.allowed(user.address))) {
      const tx = await contract.setAllowed(user.address, true)
      await tx.wait()
      console.log('allowed:', user.name, user.address)
    }
    const balance = await provider.getBalance(user.address)
    if (balance < ethers.parseEther('0.2')) {
      const tx = await admin.sendTransaction({ to: user.address, value: ethers.parseEther('1') })
      await tx.wait()
      console.log('funded:', user.name)
    }
  }

  const existing = Number(await contract.postCount())
  if (existing > 0) {
    console.log('chain already has', existing, 'posts; skip demo seeding')
    return
  }
  const byName = new Map(users.map((u) => [u.name, u]))
  const signers = new Map()
  const signerOf = (name) => {
    if (!signers.has(name)) {
      signers.set(name, new ethers.NonceManager(new ethers.Wallet(byName.get(name).privateKey, provider)))
    }
    return signers.get(name)
  }
  for (const post of POSTS) {
    const tx = await contract.connect(signerOf(post.by)).createPost(post.category, post.title, post.content)
    await tx.wait()
  }
  for (const c of COMMENTS) {
    const tx = await contract.connect(signerOf(c.by)).addComment(c.post + 1, c.content)
    await tx.wait()
  }
  console.log('seeded posts:', await contract.postCount(), 'comments:', await contract.commentCount())
}

main().catch((e) => { console.error('REBOOTSTRAP FAILED', e); process.exitCode = 1 })
