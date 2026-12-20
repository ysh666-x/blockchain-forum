// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

/// @title 链上社区论坛
/// @notice 帖子与评论都保存在合约存储中，不提供修改或删除接口；只有管理员加入白名单的钱包可以写入。
contract Forum {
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
        uint256 replyToId;
    }

    uint256 public postCount;
    uint256 public commentCount;

    mapping(uint256 => Post) private posts;
    mapping(uint256 => Comment) private comments;
    mapping(uint256 => uint256[]) private commentIdsByPost;
    mapping(uint256 => uint256[]) private postIdsByCategory;
    mapping(uint256 => uint256) public commentCountByPost;
    mapping(uint256 => uint256) public categoryPostCount;
    mapping(address => uint256) public authorPostCount;
    mapping(address => uint256) public authorCommentCount;

    mapping(address => bool) public allowed;
    address public admin;

    uint256 public constant POST_COOLDOWN = 30;
    uint256 public constant COMMENT_COOLDOWN = 10;
    mapping(address => uint256) public lastPostAt;
    mapping(address => uint256) public lastCommentAt;

    mapping(uint256 => uint256) public postLikes;
    mapping(uint256 => uint256) public postDislikes;
    mapping(uint256 => mapping(address => uint256)) public postReaction;
    mapping(uint256 => uint256) public commentLikes;
    mapping(uint256 => uint256) public commentDislikes;
    mapping(uint256 => mapping(address => uint256)) public commentReaction;

    struct Poll {
        string[] options;
        uint256 endTime;
        uint256 totalVotes;
    }
    mapping(uint256 => Poll) private polls;
    mapping(uint256 => mapping(uint256 => uint256)) private pollOptionVotes;
    mapping(uint256 => mapping(address => uint256)) private pollVoterChoice;
    mapping(uint256 => bool) public isPollPost;

    event PostCreated(uint256 indexed id, address indexed author, string title, uint256 createdAt);
    event CommentAdded(uint256 indexed id, uint256 indexed postId, address indexed author, string content, uint256 createdAt);
    event AllowedChanged(address indexed account, bool allowed);
    event PostPinned(uint256 indexed id, bool pinned);
    event PostReactionUpdated(uint256 indexed postId, address indexed user, uint256 reaction);
    event CommentReactionUpdated(uint256 indexed commentId, address indexed user, uint256 reaction);
    event PollCreated(uint256 indexed postId, uint256 endTime);
    event PollVoted(uint256 indexed postId, address indexed voter, uint256 optionIndex);

    modifier onlyAdmin() {
        require(msg.sender == admin, "only admin");
        _;
    }

    modifier onlyAllowed() {
        require(allowed[msg.sender], "not registered");
        _;
    }

    constructor() {
        admin = msg.sender;
        allowed[msg.sender] = true;
    }

    function setAllowed(address account, bool ok) external onlyAdmin {
        allowed[account] = ok;
        emit AllowedChanged(account, ok);
    }

    function createPost(uint256 category, string calldata title, string calldata content) external onlyAllowed returns (uint256 id) {
        require(category >= 1 && category <= 6, "invalid category");
        require(bytes(title).length > 0 && bytes(title).length <= 150, "title length");
        require(bytes(content).length > 0 && bytes(content).length <= 4500, "content length");
        if (msg.sender != admin) {
            require(lastPostAt[msg.sender] == 0 || block.timestamp >= lastPostAt[msg.sender] + POST_COOLDOWN, "post too frequent");
            lastPostAt[msg.sender] = block.timestamp;
        }
        id = ++postCount;
        posts[id] = Post(id, msg.sender, block.timestamp, category, title, content, false);
        postIdsByCategory[category].push(id);
        categoryPostCount[category] += 1;
        authorPostCount[msg.sender] += 1;
        emit PostCreated(id, msg.sender, title, block.timestamp);
    }

    function addComment(uint256 postId, string calldata content) external onlyAllowed returns (uint256 id) {
        return _addComment(postId, content, 0);
    }

    /// @notice 回复某条评论（replyToId 为被回复评论 id；0 表示普通评论）
    function addCommentWithReply(uint256 postId, string calldata content, uint256 replyToId) external onlyAllowed returns (uint256 id) {
        return _addComment(postId, content, replyToId);
    }

    function _addComment(uint256 postId, string calldata content, uint256 replyToId) internal returns (uint256 id) {
        require(posts[postId].id != 0, "post not found");
        require(bytes(content).length > 0 && bytes(content).length <= 1500, "comment length");
        if (replyToId != 0) {
            require(comments[replyToId].id != 0 && comments[replyToId].postId == postId, "invalid reply target");
        }
        if (msg.sender != admin) {
            require(lastCommentAt[msg.sender] == 0 || block.timestamp >= lastCommentAt[msg.sender] + COMMENT_COOLDOWN, "comment too frequent");
            lastCommentAt[msg.sender] = block.timestamp;
        }
        id = ++commentCount;
        comments[id] = Comment(id, postId, msg.sender, block.timestamp, content, replyToId);
        commentIdsByPost[postId].push(id);
        commentCountByPost[postId] += 1;
        authorCommentCount[msg.sender] += 1;
        emit CommentAdded(id, postId, msg.sender, content, block.timestamp);
    }

    function likePost(uint256 postId) external {
        _reactPost(postId, 1);
    }

    function dislikePost(uint256 postId) external {
        _reactPost(postId, 2);
    }

    function _reactPost(uint256 postId, uint256 reaction) internal {
        require(posts[postId].id != 0, "post not found");
        require(allowed[msg.sender], "not registered");
        uint256 prev = postReaction[postId][msg.sender];
        if (prev == reaction) {
            postReaction[postId][msg.sender] = 0;
            if (reaction == 1) {
                postLikes[postId] -= 1;
            } else {
                postDislikes[postId] -= 1;
            }
            emit PostReactionUpdated(postId, msg.sender, 0);
            return;
        }
        if (prev == 1) {
            postLikes[postId] -= 1;
        } else if (prev == 2) {
            postDislikes[postId] -= 1;
        }
        if (reaction == 1) {
            postLikes[postId] += 1;
        } else {
            postDislikes[postId] += 1;
        }
        postReaction[postId][msg.sender] = reaction;
        emit PostReactionUpdated(postId, msg.sender, reaction);
    }

    function likeComment(uint256 commentId) external {
        _reactComment(commentId, 1);
    }

    function dislikeComment(uint256 commentId) external {
        _reactComment(commentId, 2);
    }

    function _reactComment(uint256 commentId, uint256 reaction) internal {
        require(comments[commentId].id != 0, "comment not found");
        require(allowed[msg.sender], "not registered");
        uint256 prev = commentReaction[commentId][msg.sender];
        if (prev == reaction) {
            commentReaction[commentId][msg.sender] = 0;
            if (reaction == 1) {
                commentLikes[commentId] -= 1;
            } else {
                commentDislikes[commentId] -= 1;
            }
            emit CommentReactionUpdated(commentId, msg.sender, 0);
            return;
        }
        if (prev == 1) {
            commentLikes[commentId] -= 1;
        } else if (prev == 2) {
            commentDislikes[commentId] -= 1;
        }
        if (reaction == 1) {
            commentLikes[commentId] += 1;
        } else {
            commentDislikes[commentId] += 1;
        }
        commentReaction[commentId][msg.sender] = reaction;
        emit CommentReactionUpdated(commentId, msg.sender, reaction);
    }

    /// @notice 管理员发布社区投票帖（归入公告通知板块 5），endTime 为 Unix 秒时间戳
    function createPollPost(string calldata title, string calldata content, string[] calldata options, uint256 endTime)
        external
        onlyAdmin
        returns (uint256 id)
    {
        require(bytes(title).length > 0 && bytes(title).length <= 150, "title length");
        require(bytes(content).length > 0 && bytes(content).length <= 4500, "content length");
        require(options.length >= 2 && options.length <= 6, "options count");
        require(endTime > block.timestamp, "end time invalid");
        for (uint256 i = 0; i < options.length; i++) {
            require(bytes(options[i]).length > 0 && bytes(options[i]).length <= 100, "option length");
        }
        id = ++postCount;
        posts[id] = Post(id, msg.sender, block.timestamp, 5, title, content, false);
        postIdsByCategory[5].push(id);
        categoryPostCount[5] += 1;
        authorPostCount[msg.sender] += 1;
        polls[id] = Poll(options, endTime, 0);
        isPollPost[id] = true;
        emit PostCreated(id, msg.sender, title, block.timestamp);
        emit PollCreated(id, endTime);
    }

    function vote(uint256 postId, uint256 optionIndex) external {
        require(isPollPost[postId], "poll not found");
        require(polls[postId].endTime >= block.timestamp, "poll ended");
        require(optionIndex < polls[postId].options.length, "invalid option");
        require(allowed[msg.sender], "not registered");
        require(pollVoterChoice[postId][msg.sender] == 0, "already voted");
        pollVoterChoice[postId][msg.sender] = optionIndex + 1;
        pollOptionVotes[postId][optionIndex] += 1;
        polls[postId].totalVotes += 1;
        emit PollVoted(postId, msg.sender, optionIndex);
    }

    function getPoll(uint256 postId)
        external
        view
        returns (string[] memory options, uint256 endTime, uint256 totalVotes)
    {
        require(isPollPost[postId], "poll not found");
        Poll storage p = polls[postId];
        return (p.options, p.endTime, p.totalVotes);
    }

    function getPollResults(uint256 postId) external view returns (uint256[] memory counts) {
        require(isPollPost[postId], "poll not found");
        Poll storage p = polls[postId];
        counts = new uint256[](p.options.length);
        for (uint256 i = 0; i < p.options.length; i++) {
            counts[i] = pollOptionVotes[postId][i];
        }
    }

    function getPollVoterChoice(uint256 postId, address voter) external view returns (uint256) {
        return pollVoterChoice[postId][voter];
    }

    /// @notice 仅管理员可置顶或取消置顶某个帖子
    function setPinned(uint256 postId, bool pinned) external onlyAdmin {
        require(posts[postId].id != 0, "post not found");
        posts[postId].pinned = pinned;
        emit PostPinned(postId, pinned);
    }

    function getPost(uint256 id) external view returns (Post memory) {
        require(posts[id].id != 0, "post not found");
        return posts[id];
    }

    function getPostAuthor(uint256 id) external view returns (address) {
        require(posts[id].id != 0, "post not found");
        return posts[id].author;
    }

    function getPostTitle(uint256 id) external view returns (string memory) {
        require(posts[id].id != 0, "post not found");
        return posts[id].title;
    }

    function getCommentCount(uint256 postId) external view returns (uint256) {
        return commentIdsByPost[postId].length;
    }

    function getComments(uint256 postId) external view returns (Comment[] memory list) {
        uint256[] storage ids = commentIdsByPost[postId];
        list = new Comment[](ids.length);
        for (uint256 i = 0; i < ids.length; i++) {
            list[i] = comments[ids[i]];
        }
    }

    /// @notice 查询某条评论的作者与它回复的评论 id（replyToId 为 0 表示普通评论），供链下回复通知使用
    function getCommentReplyInfo(uint256 commentId) external view returns (address author, uint256 replyToId) {
        Comment storage c = comments[commentId];
        require(c.id != 0, "comment not found");
        return (c.author, c.replyToId);
    }

    /// @notice 按最新优先分页返回帖子，offset 从 0 开始
    function getPosts(uint256 offset, uint256 limit) external view returns (Post[] memory list) {
        if (offset >= postCount || limit == 0) {
            return new Post[](0);
        }
        uint256 end = offset + limit;
        if (end > postCount) {
            end = postCount;
        }
        uint256 n = end - offset;
        list = new Post[](n);
        for (uint256 i = 0; i < n; i++) {
            list[i] = posts[postCount - offset - i];
        }
    }

    /// @notice 按板块分页返回帖子，最新优先；category 1..6
    function getPostsByCategory(uint256 category, uint256 offset, uint256 limit) external view returns (Post[] memory list) {
        uint256[] storage ids = postIdsByCategory[category];
        uint256 total = ids.length;
        if (offset >= total || limit == 0) {
            return new Post[](0);
        }
        uint256 end = offset + limit;
        if (end > total) {
            end = total;
        }
        uint256 n = end - offset;
        list = new Post[](n);
        for (uint256 i = 0; i < n; i++) {
            list[i] = posts[ids[total - offset - 1 - i]];
        }
    }

    /// @notice 按作者返回最新优先的帖子列表
    function getPostsByAuthor(address author) external view returns (Post[] memory list) {
        uint256 total = postCount;
        uint256 count = 0;
        for (uint256 i = 1; i <= total; i++) {
            if (posts[i].author == author) {
                count++;
            }
        }
        list = new Post[](count);
        uint256 idx = 0;
        for (uint256 i = total; i >= 1; i--) {
            if (posts[i].author == author) {
                list[idx] = posts[i];
                idx++;
            }
        }
    }
}
