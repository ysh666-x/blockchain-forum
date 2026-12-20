const hre = require("hardhat")
const fs = require("fs")
const path = require("path")

async function main() {
  const Forum = await hre.ethers.getContractFactory("Forum")
  const forum = await Forum.deploy()
  await forum.waitForDeployment()
  const address = await forum.getAddress()
  const network = await hre.ethers.provider.getNetwork()

  const out = {
    address,
    chainId: Number(network.chainId),
    network: hre.network.name,
    deployedAt: new Date().toISOString(),
  }
  fs.writeFileSync(path.join(__dirname, "..", "deployment.json"), JSON.stringify(out, null, 2))
  console.log("Forum deployed to:", address)
  console.log("chainId:", out.chainId)
}

main().catch((error) => {
  console.error(error)
  process.exitCode = 1
})
