package com.example.forum.service;

import com.example.forum.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.web3j.abi.FunctionEncoder;
import org.web3j.abi.FunctionReturnDecoder;
import org.web3j.abi.TypeReference;
import org.web3j.abi.datatypes.Address;
import org.web3j.abi.datatypes.Bool;
import org.web3j.abi.datatypes.DynamicArray;
import org.web3j.abi.datatypes.Function;
import org.web3j.abi.datatypes.Type;
import org.web3j.abi.datatypes.Utf8String;
import org.web3j.abi.datatypes.generated.Uint256;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.Hash;
import org.web3j.crypto.Keys;
import org.web3j.crypto.RawTransaction;
import org.web3j.crypto.Sign;
import org.web3j.crypto.TransactionEncoder;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameter;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.EthFilter;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthCall;
import org.web3j.protocol.core.methods.response.EthGetTransactionCount;
import org.web3j.protocol.core.methods.response.EthGetTransactionReceipt;
import org.web3j.protocol.core.methods.response.EthLog;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.protocol.http.HttpService;
import org.web3j.utils.Convert;
import org.web3j.utils.Numeric;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/// 负责与本地 Hardhat 链以及 Forum.sol 合约交互
@Service
public class ChainService {

    private static final Logger log = LoggerFactory.getLogger(ChainService.class);

    private static final String COMMENT_ADDED_TOPIC = Numeric.toHexString(
            Hash.sha3("CommentAdded(uint256,uint256,address,string,uint256)".getBytes(StandardCharsets.UTF_8)));

    private final Web3j web3j;
    private final String contractAddress;
    private final long chainId;
    private final BigDecimal faucetEth;
    private final Credentials adminCredentials;
    private final SecureRandom secureRandom = new SecureRandom();

    public ChainService(@Value("${forum.chain.rpc-url}") String rpcUrl,
                        @Value("${forum.chain.contract-address}") String contractAddress,
                        @Value("${forum.chain.admin-private-key}") String adminPrivateKey,
                        @Value("${forum.chain.chain-id:31337}") long chainId,
                        @Value("${forum.chain.faucet-eth:1}") BigDecimal faucetEth) {
        this.web3j = Web3j.build(new HttpService(rpcUrl));
        this.contractAddress = contractAddress;
        this.adminCredentials = Credentials.create(adminPrivateKey);
        this.chainId = chainId;
        this.faucetEth = faucetEth;
    }

    /** 生成全新的钱包地址与私钥（私钥只在注册时返回一次） */
    public GeneratedWallet createWallet() {
        try {
            Credentials credentials = Credentials.create(Keys.createEcKeyPair());
            String address = normalizeHexAddress(credentials.getAddress());
            String privateKey = Numeric.toHexStringNoPrefixZeroPadded(
                    credentials.getEcKeyPair().getPrivateKey(), 64);
            return new GeneratedWallet(address, "0x" + privateKey);
        } catch (Exception e) {
            throw new BizException(500, "生成钱包密钥失败");
        }
    }

    /** 管理员在后台发布公告通知（板块 5），可选择发布后立即置顶 */
    public PublishedPost publishAnnouncement(String title, String content, boolean pinned) {
        try {
            Function fn = new Function(
                    "createPost",
                    List.of(new Uint256(5), new Utf8String(title), new Utf8String(content)),
                    Collections.emptyList());
            String txHash = sendAdminTransaction(contractAddress, FunctionEncoder.encode(fn), BigInteger.ZERO);
            long postId = callUint("postCount", List.of());
            if (pinned) {
                txHash = sendAdminTransaction(contractAddress, encodeSetPinned(postId, true), BigInteger.ZERO);
            }
            return new PublishedPost(postId, txHash, pinned);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.badRequest("发布公告失败，请确认 Hardhat 节点在线");
        }
    }

    /** 管理员发布社区投票帖（归入公告通知板块，链上存选项与截止时间） */
    public PublishedPost publishPoll(String title, String content, List<String> options, long endTime) {
        try {
            java.util.List<Utf8String> optionTypes = new ArrayList<>();
            for (String option : options) {
                optionTypes.add(new Utf8String(option));
            }
            List<Type> params = new ArrayList<>();
            params.add(new Utf8String(title));
            params.add(new Utf8String(content));
            params.add(new DynamicArray<>(Utf8String.class, optionTypes));
            params.add(new Uint256(BigInteger.valueOf(endTime)));
            Function fn = new Function("createPollPost", params, Collections.emptyList());
            String txHash = sendAdminTransaction(contractAddress, FunctionEncoder.encode(fn), BigInteger.ZERO);
            long postId = callUint("postCount", List.of());
            return new PublishedPost(postId, txHash, false);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.badRequest("发布投票失败，请确认 Hardhat 节点在线");
        }
    }

    /** 管理员在后台以系统管理员身份发表评论（后端用管理员私钥签名上链） */
    public AdminComment publishAdminComment(long postId, String content, long replyToId) {
        try {
            Function fn = new Function(
                    "addCommentWithReply",
                    List.of(new Uint256(postId), new Utf8String(content), new Uint256(replyToId)),
                    Collections.emptyList());
            String txHash = sendAdminTransaction(contractAddress, FunctionEncoder.encode(fn), BigInteger.ZERO);
            long commentId = callUint("commentCount", List.of());
            return new AdminComment(commentId, txHash);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.badRequest("评论上链失败，请确认帖子存在且 Hardhat 节点在线");
        }
    }

    /** 管理员置顶/取消置顶帖子 */
    public String setPinned(long postId, boolean pinned) {
        try {
            return sendAdminTransaction(contractAddress, encodeSetPinned(postId, pinned), BigInteger.ZERO);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.badRequest("置顶操作失败，请确认帖子存在且 Hardhat 节点在线");
        }
    }

    private String encodeSetPinned(long postId, boolean pinned) {
        Function fn = new Function(
                "setPinned",
                List.of(new Uint256(postId), new Bool(pinned)),
                Collections.emptyList());
        return FunctionEncoder.encode(fn);
    }

    /** 修改合约白名单（管理员接口使用） */
    public void setAllowed(String walletAddress, boolean ok) {
        try {
            Function fn = new Function(
                    "setAllowed",
                    List.of(new Address(walletAddress), new Bool(ok)),
                    Collections.emptyList());
            sendAdminTransaction(contractAddress, FunctionEncoder.encode(fn), BigInteger.ZERO);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.badRequest("区块链节点不可用，请先启动 Hardhat 节点并部署合约");
        }
    }

    /** 把新注册钱包加入合约白名单，并发一点测试币作为 gas */
    public void authorizeWallet(String walletAddress) {
        setAllowed(walletAddress, true);
        try {
            BigInteger value = Convert.toWei(faucetEth.toPlainString(), Convert.Unit.ETHER).toBigInteger();
            sendAdminTransaction(walletAddress, "0x", value);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.badRequest("区块链节点不可用，请先启动 Hardhat 节点并部署合约");
        }
    }

    public boolean verifyPersonalSignature(String message, String signatureHex, String expectedAddress) {
        try {
            byte[] signature = Numeric.hexStringToByteArray(signatureHex);
            if (signature.length != 65) {
                return false;
            }
            byte v = signature[64];
            byte header = (byte) (v < 27 ? v + 27 : v);
            byte[] r = Arrays.copyOfRange(signature, 0, 32);
            byte[] s = Arrays.copyOfRange(signature, 32, 64);
            Sign.SignatureData data = new Sign.SignatureData(header, r, s);
            BigInteger publicKey = Sign.signedPrefixedMessageToKey(
                    message.getBytes(StandardCharsets.UTF_8), data);
            String recovered = normalizeHexAddress(Keys.getAddress(publicKey));
            return recovered.equalsIgnoreCase(expectedAddress);
        } catch (Exception e) {
            return false;
        }
    }

    public long getAuthorPostCount(String walletAddress) {
        return callUint("authorPostCount", List.of(new Address(walletAddress)));
    }

    public long getAuthorCommentCount(String walletAddress) {
        return callUint("authorCommentCount", List.of(new Address(walletAddress)));
    }

    public String getPostAuthor(long postId) {
        return callAddress("getPostAuthor", List.of(new Uint256(postId)));
    }

    public String getPostTitle(long postId) {
        Function fn = new Function(
                "getPostTitle",
                List.of(new Uint256(postId)),
                List.of(new TypeReference<Utf8String>() {
                }));
        List<Type> result = call(fn);
        if (result.isEmpty()) {
            return "";
        }
        return String.valueOf(result.get(0).getValue());
    }

    /** 读取某条评论的作者地址与 replyToId（用于给被回复评论的作者发通知） */
    public CommentReplyInfo getCommentReplyInfo(long commentId) {
        try {
            Function fn = new Function(
                    "getCommentReplyInfo",
                    List.of(new Uint256(commentId)),
                    List.of(new TypeReference<Address>() {
                    }, new TypeReference<Uint256>() {
                    }));
            List<Type> result = call(fn);
            if (result.size() < 2) {
                return new CommentReplyInfo("", 0L);
            }
            String author = String.valueOf(result.get(0).getValue());
            long replyToId = ((BigInteger) result.get(1).getValue()).longValue();
            return new CommentReplyInfo(author, replyToId);
        } catch (Exception e) {
            log.warn("getCommentReplyInfo({}) failed: {}", commentId, e.toString());
            return new CommentReplyInfo("", 0L);
        }
    }

    /** 读取链上 CommentAdded 事件（用于生成回复通知） */
    public List<ChainCommentEvent> listCommentEvents() {
        try {
            EthFilter filter = new EthFilter(
                    DefaultBlockParameter.valueOf(BigInteger.ZERO),
                    DefaultBlockParameterName.LATEST,
                    contractAddress);
            EthLog response = web3j.ethGetLogs(filter).send();
            if (response.hasError()) {
                return List.of();
            }
            List<ChainCommentEvent> events = new ArrayList<>();
            for (EthLog.LogResult<?> result : response.getLogs()) {
                if (!(result instanceof EthLog.LogObject log)) {
                    continue;
                }
                List<String> topics = log.getTopics();
                if (topics == null || topics.size() < 4) {
                    continue;
                }
                if (!COMMENT_ADDED_TOPIC.equalsIgnoreCase(topics.get(0))) {
                    continue;
                }
                long commentId = Numeric.toBigInt(topics.get(1)).longValue();
                long postId = Numeric.toBigInt(topics.get(2)).longValue();
                String author = topicToAddress(topics.get(3));
                String data = log.getData();
                DecodedLog decoded = decodeCommentData(data);
                events.add(new ChainCommentEvent(commentId, postId, author, decoded.content(), decoded.createdAt()));
            }
            return events;
        } catch (Exception e) {
            return List.of();
        }
    }

    private DecodedLog decodeCommentData(String data) {
        try {
            byte[] raw = Numeric.hexStringToByteArray(data);
            if (raw.length < 128) {
                return new DecodedLog("", LocalDateTime.now());
            }
            int offset = new BigInteger(1, Arrays.copyOfRange(raw, 0, 32)).intValue();
            long createdAt = new BigInteger(1, Arrays.copyOfRange(raw, 32, 64)).longValue();
            if (offset < 0 || offset + 32 > raw.length) {
                return new DecodedLog("", LocalDateTime.now());
            }
            int length = new BigInteger(1, Arrays.copyOfRange(raw, offset, offset + 32)).intValue();
            int start = offset + 32;
            int end = Math.min(start + length, raw.length);
            String content = new String(Arrays.copyOfRange(raw, start, end), StandardCharsets.UTF_8);
            LocalDateTime time = LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochSecond(createdAt), ZoneId.systemDefault());
            return new DecodedLog(content, time);
        } catch (Exception e) {
            return new DecodedLog("", LocalDateTime.now());
        }
    }

    private String topicToAddress(String topic) {
        String clean = Numeric.cleanHexPrefix(topic);
        return "0x" + clean.substring(clean.length() - 40);
    }

    private long callUint(String functionName, List<Type> inputs) {
        try {
            Function fn = new Function(
                    functionName,
                    inputs,
                    List.of(new TypeReference<Uint256>() {
                    }));
            List<Type> result = call(fn);
            if (result.isEmpty()) {
                return 0L;
            }
            return ((BigInteger) result.get(0).getValue()).longValue();
        } catch (Exception e) {
            return 0L;
        }
    }

    private String callAddress(String functionName, List<Type> inputs) {
        Function fn = new Function(
                functionName,
                inputs,
                List.of(new TypeReference<Address>() {
                }));
        List<Type> result = call(fn);
        if (result.isEmpty()) {
            return "";
        }
        return String.valueOf(result.get(0).getValue());
    }

    private List<Type> call(Function fn) {
        try {
            String data = FunctionEncoder.encode(fn);
            Transaction tx = Transaction.createEthCallTransaction(normalizeHexAddress(adminCredentials.getAddress()), contractAddress, data);
            EthCall response = web3j.ethCall(tx, DefaultBlockParameterName.LATEST).send();
            if (response.hasError() || response.isReverted()) {
                throw new BizException(500, "链上查询失败");
            }
            return FunctionReturnDecoder.decode(response.getValue(), fn.getOutputParameters());
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("chain call {} failed: {}", fn.getName(), e.toString());
            throw BizException.badRequest("区块链节点不可用，请先启动 Hardhat 节点");
        }
    }

    private String sendAdminTransaction(String to, String data, BigInteger value) throws Exception {
        String adminAddress = normalizeHexAddress(adminCredentials.getAddress());
        EthGetTransactionCount nonceResp = web3j.ethGetTransactionCount(
                adminAddress, DefaultBlockParameterName.PENDING).send();
        if (nonceResp.hasError()) {
            throw new IllegalStateException(nonceResp.getError().getMessage());
        }
        BigInteger nonce = nonceResp.getTransactionCount();
        BigInteger gasPrice = web3j.ethGasPrice().send().getGasPrice();
        if (gasPrice == null || gasPrice.signum() <= 0) {
            gasPrice = BigInteger.valueOf(1_000_000_000L);
        }
        BigInteger gasLimit = BigInteger.valueOf(2_500_000L);
        RawTransaction raw = RawTransaction.createTransaction(
                nonce, gasPrice, gasLimit, to, value, data);
        byte[] signedMessage = TransactionEncoder.signMessage(raw, chainId, adminCredentials);
        String hex = Numeric.toHexString(signedMessage);
        EthSendTransaction sendResp = web3j.ethSendRawTransaction(hex).send();
        if (sendResp.hasError()) {
            throw new IllegalStateException(sendResp.getError().getMessage());
        }
        String txHash = sendResp.getTransactionHash();
        waitForReceipt(txHash);
        return txHash;
    }

    private void waitForReceipt(String txHash) throws Exception {
        for (int i = 0; i < 60; i++) {
            EthGetTransactionReceipt receiptResp = web3j.ethGetTransactionReceipt(txHash).send();
            Optional<TransactionReceipt> receipt = receiptResp.getTransactionReceipt();
            if (receipt.isPresent()) {
                String status = receipt.get().getStatus();
                if (status != null && !status.equalsIgnoreCase("0x1")) {
                    throw new IllegalStateException("链上交易执行失败");
                }
                return;
            }
            Thread.sleep(100L);
        }
        throw new IllegalStateException("等待链上交易确认超时");
    }

    private String normalizeHexAddress(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.startsWith("0x") || value.startsWith("0X")) {
            return "0x" + value.substring(2).toLowerCase();
        }
        return "0x" + value.toLowerCase();
    }

    public String randomHex(int bytes) {
        byte[] buf = new byte[bytes];
        secureRandom.nextBytes(buf);
        return Numeric.toHexStringNoPrefix(buf);
    }

    public record GeneratedWallet(String address, String privateKey) {
    }

    public record PublishedPost(long postId, String txHash, boolean pinned) {
    }

    public record AdminComment(long commentId, String txHash) {
    }

    public record ChainCommentEvent(long commentId, long postId, String authorAddress,
                                    String content, LocalDateTime createdAt) {
    }

    public record CommentReplyInfo(String authorAddress, long replyToId) {
    }

    private record DecodedLog(String content, LocalDateTime createdAt) {
    }
}
